/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.helper

import com.intellij.execution.actions.StopAction
import com.intellij.ide.DataManager
import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.ActionPlaces
import com.intellij.openapi.actionSystem.ActionUiKind
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.AnActionResult
import com.intellij.openapi.actionSystem.EmptyAction
import com.intellij.openapi.actionSystem.IdeActions
import com.intellij.openapi.actionSystem.PlatformDataKeys
import com.intellij.openapi.actionSystem.ex.ActionUtil
import com.intellij.openapi.actionSystem.impl.ProxyShortcutSet
import com.intellij.openapi.application.ex.ApplicationManagerEx
import com.intellij.openapi.command.CommandProcessor
import com.intellij.openapi.command.UndoConfirmationPolicy
import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.editor.actionSystem.DocCommandGroupId
import com.intellij.openapi.progress.util.ProgressIndicatorUtils
import com.intellij.openapi.util.NlsContexts
import com.intellij.openapi.wm.IdeFocusManager
import com.maddyhome.idea.vim.RegisterActions
import com.maddyhome.idea.vim.api.ExecutionContext
import com.maddyhome.idea.vim.api.NativeAction
import com.maddyhome.idea.vim.api.VimActionExecutor
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.command.OperatorArguments
import com.maddyhome.idea.vim.group.closeBackendUndoStep
import com.maddyhome.idea.vim.handler.EditorActionHandlerBase
import com.maddyhome.idea.vim.ide.isRider
import com.maddyhome.idea.vim.listener.renamePairedTagsAfter
import com.maddyhome.idea.vim.newapi.IjNativeAction
import com.maddyhome.idea.vim.newapi.IjVimDocument
import com.maddyhome.idea.vim.newapi.ij
import org.jetbrains.annotations.NonNls
import java.awt.Component
import javax.swing.JComponent

class IjActionExecutor : VimActionExecutor {
  override val ACTION_EDITOR_NEXT_TEMPLATE_VARIABLE: String
    get() = IdeActions.ACTION_EDITOR_NEXT_TEMPLATE_VARIABLE
  override val ACTION_COLLAPSE_ALL_REGIONS: String
    get() = IdeActions.ACTION_COLLAPSE_ALL_REGIONS
  override val ACTION_COLLAPSE_REGION: String
    get() = IdeActions.ACTION_COLLAPSE_REGION
  override val ACTION_COLLAPSE_REGION_RECURSIVELY: String
    get() = IdeActions.ACTION_COLLAPSE_REGION_RECURSIVELY
  override val ACTION_EXPAND_ALL_REGIONS: String
    get() = IdeActions.ACTION_EXPAND_ALL_REGIONS
  override val ACTION_EXPAND_REGION: String
    get() = IdeActions.ACTION_EXPAND_REGION
  override val ACTION_EXPAND_REGION_RECURSIVELY: String
    get() = IdeActions.ACTION_EXPAND_REGION_RECURSIVELY
  override val ACTION_EXPAND_COLLAPSE_TOGGLE: String
    get() = IdeActions.ACTION_EXPAND_COLLAPSE_TOGGLE_REGION
  override val ACTION_UNDO: String
    get() = IdeActions.ACTION_UNDO
  override val ACTION_REDO: String
    get() = IdeActions.ACTION_REDO

  private val actionIdsDisabledByInputEventOnMac = setOf(IdeActions.ACTION_SHOW_SETTINGS, "About", "Exit")

  var isRunningActionFromVim: Boolean = false

  override fun executeAction(editor: VimEditor?, action: NativeAction): Boolean {
    return executeNativeAction(editor, action, place = null) == null
  }

  private fun executeNativeAction(editor: VimEditor?, action: NativeAction, place: String?): String? {
    val applicationEx = ApplicationManagerEx.getApplicationEx()
    if (ProgressIndicatorUtils.isWriteActionRunningOrPending(applicationEx)) {
      // This is needed for VIM-3376
      thisLogger().error("Actions cannot be updated when write-action is running or pending")
    }

    return executeAction((action as IjNativeAction).action, editor?.ij?.contentComponent, place)
  }

  /**
   * @param place Where the action reports being invoked from, see [com.intellij.openapi.actionSystem.AnActionEvent.getPlace]. `null` picks the usual one
   * @return `null` if the action was performed, otherwise the reason given by the platform
   */
  private fun executeAction(ijAction: AnAction, contextComponent: Component?, place: String?): String? {
    try {
      isRunningActionFromVim = true
      val place = place ?: ijAction.choosePlace()
      if (isRider() && ijAction.isBackendAction()) {
        // The synchronous update can't get the action's state from the backend: Rider asks the backend only for a real
        //   hotkey, so the action stays disabled (VIM-3968). The asynchronous update asks the backend without blocking
        //   the EDT. The action is performed later, as are the backend's changes anyway.
        ActionManager.getInstance().tryToExecute(ijAction, null, contextComponent, place, false)
        return null
      }
      if (ijAction.isDisabledByInputEventOnMac()) {
        // On macOS these actions live in the application menu and disable themselves if the event has an input event.
        //   The synchronous tryToExecute always creates one, so they would never run (VIM-4153).
        return updateAndPerformWithoutInputEvent(ijAction, contextComponent, place)
      }
      val res = ActionManager.getInstance().tryToExecute(ijAction, null, contextComponent, place, true)
      res.waitFor(5_000)
      return if (res.isDone) null else res.error ?: "unknown error"
    } finally {
      isRunningActionFromVim = false
    }
  }

  override fun executeAction(editor: VimEditor?, action: NativeAction, context: ExecutionContext): Boolean {
    return executeAction(editor, action, context, place = null) == null
  }

  override fun executeActionOrGetError(editor: VimEditor?, action: NativeAction, context: ExecutionContext): String? {
    return executeAction(editor, action, context, place = null)
  }

  override fun executeActionOrGetError(editor: VimEditor, name: @NonNls String, context: ExecutionContext): String? {
    val action = getAction(name, context) ?: return "no such action in this context"
    return executeAction(editor, IjNativeAction(action), context, place = null)
  }

  private fun executeAction(
    editor: VimEditor?,
    action: NativeAction,
    context: ExecutionContext,
    place: String?,
  ): String? {
    if (editor != null && editor === injector.fallbackWindow) {
      val contextComponent = context.ij.getData(PlatformDataKeys.CONTEXT_COMPONENT)
      return executeAction((action as IjNativeAction).action, contextComponent, place)
    }
    return executeNativeAction(editor, action, place)
  }

  private fun AnAction.isDisabledByInputEventOnMac(): Boolean =
    ActionManager.getInstance().getId(this) in actionIdsDisabledByInputEventOnMac

  private fun updateAndPerformWithoutInputEvent(action: AnAction, contextComponent: Component?, place: String): String? {
    val component = contextComponent ?: IdeFocusManager.getGlobalInstance().focusOwner
    val dataContext = DataManager.getInstance().getDataContext(component)
    val event = AnActionEvent.createEvent(action, dataContext, null, place, ActionUiKind.NONE, null)
    ActionUtil.updateAction(action, event)
    val result = ActionUtil.performAction(action, event)
    if (result.isPerformed) return null
    return (result as? AnActionResult.Ignored)?.reason ?: "unknown error"
  }

  // Note: We should find a proper place for the IdeaVim actions
  // Currently, we use "IdeaVim" except a few actions
  private fun AnAction.choosePlace(): String {
    // StopAction works fine if `StopAction.isPlaceGlobal` returns true
    // Or if there is a specific data stored in the context. This data, however, is stored
    //   only if the run window is in focus.
    if (this is StopAction) return ActionPlaces.ACTION_SEARCH
    // NewScratchFile (ScratchFileActions.NewFileAction) only enables itself when invoked from a
    //   main-menu / action-search place, so it stays disabled under our default "IdeaVim" place.
    if (ActionManager.getInstance().getId(this) == "NewScratchFile") return ActionPlaces.ACTION_SEARCH
    return "IdeaVim"
  }

  /**
   * Execute an action by name
   *
   * @param name    The name of the action to execute
   * @param context The context to run it in
   */
  override fun executeAction(editor: VimEditor, name: @NonNls String, context: ExecutionContext): Boolean {
    return executeAction(editor, name, context, place = null)
  }

  override fun executeAction(
    editor: VimEditor,
    name: @NonNls String,
    context: ExecutionContext,
    place: String?,
  ): Boolean {
    val action = getAction(name, context)
    return action != null && executeAction(editor, IjNativeAction(action), context, place) == null
  }

  private fun getAction(name: String, context: ExecutionContext): AnAction? {
    val actionManager = ActionManager.getInstance()
    val action = actionManager.getAction(name)
    if (action !is EmptyAction) return action

    // But if the action is an instance of EmptyAction, the fun begins
    var component: Component? = context.ij.getData(PlatformDataKeys.CONTEXT_COMPONENT) ?: return null
    while (component != null) {
      if (component !is JComponent) {
        component = component.parent
        continue
      }

      val listOfActions = ActionUtil.getActions(component)
      if (listOfActions.isEmpty()) {
        component = component.getParent()
        continue
      }

      fun AnAction.getId(): String? {
        return actionManager.getId(this) ?: (shortcutSet as? ProxyShortcutSet)?.actionId
      }

      for (action in listOfActions) {
        if (action.getId() == name) {
          return action
        }
      }
      component = component.getParent()
    }
    return null
  }

  override fun executeCommand(
    editor: VimEditor?,
    runnable: Runnable,
    name: @NlsContexts.Command String?,
    groupId: Any?,
  ) {
    CommandProcessor.getInstance()
      .executeCommand(editor?.ij?.project, runnable, name, groupId, (editor?.document as IjVimDocument).document)
  }

  override fun executeEsc(editor: VimEditor, context: ExecutionContext): Boolean {
    return executeAction(editor, IdeActions.ACTION_EDITOR_ESCAPE, context)
  }

  override fun executeVimAction(
    editor: VimEditor,
    cmd: EditorActionHandlerBase,
    context: ExecutionContext,
    operatorArguments: OperatorArguments,
  ) {
    closeBackendUndoStep(editor)
    if (cmd.executesNestedCommands) {
      // Macro-like actions replay keystrokes that must each form their own undoable command, so they must not run
      // inside an outer command. See [EditorActionHandlerBase.executesNestedCommands].
      cmd.execute(editor, context, operatorArguments)
      return
    }
    CommandProcessor.getInstance().executeCommand(
        editor.ij.project,
        { renamePairedTagsAfter(editor) { cmd.execute(editor, context, operatorArguments) } },
        cmd.id,
        DocCommandGroupId.noneGroupId(editor.ij.document),
        UndoConfirmationPolicy.DEFAULT,
        editor.ij.document,
      )
  }

  override fun findVimAction(id: String): EditorActionHandlerBase? {
    return RegisterActions.findAction(id)
  }

  override fun findVimActionOrDie(id: String): EditorActionHandlerBase {
    return RegisterActions.findActionOrDie(id)
  }

  override fun getAction(actionId: String): NativeAction? {
    return ActionManager.getInstance().getAction(actionId)?.let { IjNativeAction(it) }
  }

  override fun getActionIdList(idPrefix: String): List<String> {
    return ActionManager.getInstance().getActionIdList(idPrefix)
  }
}
