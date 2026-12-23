/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.listener

import com.intellij.codeInsight.lookup.Lookup
import com.intellij.codeInsight.lookup.LookupManager
import com.intellij.codeInsight.lookup.LookupManagerListener
import com.intellij.codeInsight.lookup.impl.LookupImpl
import com.intellij.codeInsight.lookup.impl.actions.ChooseItemAction
import com.intellij.codeInsight.template.Template
import com.intellij.codeInsight.template.TemplateEditingAdapter
import com.intellij.codeInsight.template.TemplateManagerListener
import com.intellij.codeInsight.template.impl.TemplateImpl
import com.intellij.codeInsight.template.impl.TemplateManagerImpl
import com.intellij.codeInsight.template.impl.TemplateState
import com.intellij.find.FindModelListener
import com.intellij.ide.actions.ApplyIntentionAction
import com.intellij.openapi.Disposable
import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.AnActionResult
import com.intellij.openapi.actionSystem.AnActionWrapper
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.IdeActions
import com.intellij.openapi.actionSystem.ex.AnActionListener
import com.intellij.openapi.actionSystem.impl.ProxyShortcutSet
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.RangeMarker
import com.intellij.openapi.editor.actions.EnterAction
import com.intellij.openapi.editor.event.CaretEvent
import com.intellij.openapi.editor.event.CaretListener
import com.intellij.openapi.editor.ex.util.EditorUtil
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.keymap.KeymapManager
import com.intellij.openapi.project.DumbAwareToggleAction
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.util.TextRange
import com.intellij.util.PlatformUtils
import com.maddyhome.idea.vim.KeyHandler
import com.maddyhome.idea.vim.VimPlugin
import com.maddyhome.idea.vim.action.VimShortcutKeyAction
import com.maddyhome.idea.vim.action.change.VimRedoBuffer
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.api.VimKeyGroupBase
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.api.normalizeOffset
import com.maddyhome.idea.vim.api.options
import com.maddyhome.idea.vim.group.NotificationService
import com.maddyhome.idea.vim.group.visual.IdeaSelectionControl
import com.maddyhome.idea.vim.helper.allowsCaretAtLineEnd
import com.maddyhome.idea.vim.helper.exitSelectMode
import com.maddyhome.idea.vim.helper.exitVisualMode
import com.maddyhome.idea.vim.helper.hasVisualSelection
import com.maddyhome.idea.vim.helper.isIdeaVimDisabledHere
import com.maddyhome.idea.vim.helper.isPossiblyDelegatingToBackend
import com.maddyhome.idea.vim.helper.vimInitialised
import com.maddyhome.idea.vim.ide.isClionNova
import com.maddyhome.idea.vim.ide.isRider
import com.maddyhome.idea.vim.key.ShortcutOwner
import com.maddyhome.idea.vim.newapi.globalIjOptions
import com.maddyhome.idea.vim.newapi.initInjector
import com.maddyhome.idea.vim.newapi.vim
import com.maddyhome.idea.vim.state.mode.Mode
import com.maddyhome.idea.vim.tag.TagStackPlace
import com.maddyhome.idea.vim.undo.VimTimestampBasedUndoService
import com.maddyhome.idea.vim.vimscript.model.options.helpers.IdeaRefactorModeHelper
import com.maddyhome.idea.vim.vimscript.model.options.helpers.isIdeaRefactorModeKeep
import com.maddyhome.idea.vim.vimscript.model.options.helpers.isIdeaRefactorModeSelect
import org.jetbrains.annotations.NonNls
import java.awt.AWTEvent
import java.awt.event.KeyEvent
import javax.swing.KeyStroke

/**
 * @author Alex Plate
 */
internal object IdeaSpecifics {

  /**
   * The Vim mode captured in [VimActionListener.beforeActionPerformed], before the action runs and (potentially) churns
   * the editor selection. [VimTemplateManagerListener] restores it in `currentVariableChanged` while navigating a
   * "keep" template, so the mode survives IntelliJ's selecting/deselecting. Cleared once the action is done.
   */
  private var modeBeforeAction: Mode? = null

  class VimActionListener : AnActionListener {
    @NonNls
    private val surrounderItems = listOf("if", "if / else", "for")
    private val surrounderAction =
      "com.intellij.codeInsight.generation.surroundWith.SurroundWithHandler\$InvokeSurrounderAction"
    private var editor: Editor? = null
    private var completionData: CompletionData? = null
    private var editorStateBeforeAction: EditorState? = null
    private val caretNormalizer = CaretNormalizer()

    override fun beforeActionPerformed(action: AnAction, event: AnActionEvent) {
      if (VimPlugin.isNotEnabled()) return

      val hostEditor = event.dataContext.getData(CommonDataKeys.HOST_EDITOR)
      if (hostEditor != null) {
        editor = hostEditor
      }
      editorStateBeforeAction = editor?.let { EditorState(it) }

      // Remember the mode before the action runs, while it is still correct. For 'idearefactormode' = "keep" the mode
      // must be preserved across the template's selection churn; VimTemplateManagerListener restores this value in
      // currentVariableChanged (which runs synchronously during the action, so the mode is not yet corrupted here).
      if (hostEditor != null && hostEditor.vimInitialised && hostEditor.vim.isIdeaRefactorModeKeep) {
        modeBeforeAction = hostEditor.vim.mode
      }

      val actionId = ActionManager.getInstance().getId(action)
      if (isGotoAction(actionId)) {
        saveJumpBeforeGoto(event, editor)
      }

      // `:tag` runs Go to Declaration again to redo a jump that is already on the stack, see TagStackPlace
      if (event.place != TagStackPlace.TAG_STACK_PLACE && isTagJump(action, actionId, event)) {
        editor?.let {
          if (RiderTagJumps.isNavigatedByBackend(action)) {
            RiderTagJumps.expectJump(it)
          } else {
            pushTagLocation(it)
          }
        }
      }

      val isVimAction = isVimAction(action)
      if (!isVimAction && injector.vimState.mode is Mode.INSERT && action !is EnterAction) {
        val undoService = injector.undo as VimTimestampBasedUndoService
        val nanoTime = System.nanoTime()
        editor?.vim?.nativeCarets()?.forEach { undoService.endInsertSequence(it, it.offset, nanoTime) }
      }
      if (!isVimAction && injector.globalIjOptions().ideatrackactionids) {
        if (action !is NotificationService.ActionIdNotifier.CopyActionId && action !is NotificationService.ActionIdNotifier.StopTracking) {
          val id: String? =
            ActionManager.getInstance().getId(action) ?: (action.shortcutSet as? ProxyShortcutSet)?.actionId
          val candidates = if (id == null) {
            // Some actions are specific to the component they're registered for, and are copies of a global action,
            // reusing the action ID and shortcuts (e.g. `NextTab` is different for editor tabs and tool window tabs).
            // Unfortunately, ActionManager doesn't know about these "local" actions, so can't return the action ID.
            // However, the new "local" action does copy the shortcuts of the global template action, so we can look up
            // all actions with matching shortcuts. We might return more action IDs than expected, so this is a list of
            // candidates, not a definite match of the action being executed, but the list should include our target
            // action. Note that we might return duplicate IDs because the keymap might have multiple shortcuts mapped
            // to the same action. The notifier will handle de-duplication and sorting as a presentation detail.
            action.shortcutSet.shortcuts.flatMap { KeymapManager.getInstance().activeKeymap.getActionIdList(it) }
          } else {
            emptyList()
          }
          val intentionName = if (action is ApplyIntentionAction) {
            action.name
          } else null

          // We can still get empty ID and empty candidates. Notably, for the tool window toggle buttons on the new UI.
          // We could filter out action events with `place == ActionPlaces.TOOLWINDOW_TOOLBAR_BAR`
          VimPlugin.getNotifications(event.dataContext.getData(CommonDataKeys.PROJECT))
            .notifyActionId(id, candidates, intentionName)
        }
      }

      if (hostEditor != null && action is ChooseItemAction) {
        val lookup = LookupManager.getActiveLookup(hostEditor)
        val lookupItem = lookup?.currentItem
        if (lookup is LookupImpl && lookupItem != null) {
          val caretOffset = hostEditor.caretModel.primaryCaret.offset
          val completionPrefixLength = lookup.itemMatcher(lookupItem).prefix.length + lookup.additionalPrefix.length
          val completionStartOffset = caretOffset - completionPrefixLength
          val documentLength = hostEditor.document.textLength
          val charsToRemove = caretOffset - completionStartOffset

          if (charsToRemove > 0) {
            val backSpaceKey = KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, 0)
            recordSynthesizedKeys(List(charsToRemove) { backSpaceKey })
          }

          val completionStartMarker = hostEditor.document.createRangeMarker(
            completionStartOffset,
            completionStartOffset
          ).apply {
            isGreedyToLeft = true
          }

          // Follows the end of the inserted text, so the identifier tail deleted by `<Tab>` is not mistaken for it
          val completionEndMarker = hostEditor.document.createRangeMarker(caretOffset, caretOffset).apply {
            isGreedyToRight = true
          }

          completionData = CompletionData(
            completionStartMarker,
            completionEndMarker,
            completionStartOffset,
            documentLength - charsToRemove
          )
        }
      }
    }

    override fun afterActionPerformed(action: AnAction, event: AnActionEvent, result: AnActionResult) {
      // Release the selection listener suppression acquired in beforeActionPerformed (if any). Done before any early
      // return so the lock can never leak - a leaked lock would silently disable selection handling everywhere.
      modeBeforeAction = null

      // Take the state of this action and clear it first, so that a disposed editor is not kept until the next action
      // with an editor, even if something below throws. The action might have disposed the editor, e.g. closed its tab.
      val editor = this.editor?.takeUnless { it.isDisposed }
      val completionData = this.completionData
      val editorStateBeforeAction = this.editorStateBeforeAction
      this.editor = null
      this.completionData = null
      this.editorStateBeforeAction = null

      try {
        if (VimPlugin.isNotEnabled()) return
        afterActionPerformed(action, event, editor, completionData, editorStateBeforeAction)
      } finally {
        completionData?.dispose()
      }
    }

    private fun afterActionPerformed(
      action: AnAction,
      event: AnActionEvent,
      editor: Editor?,
      completionData: CompletionData?,
      editorStateBeforeAction: EditorState?,
    ) {
      if (editor != null && action is ChooseItemAction) {
        completionData?.recordCompletion(editor)
      }

      //region Enter insert mode after surround with if
      if (surrounderAction == action.javaClass.name && surrounderItems.any {
          action.templatePresentation.text.endsWith(
            it,
          )
        }
      ) {
        editor?.let {
          it.vim.mode = Mode.NORMAL()
          VimPlugin.getChange().insertBeforeCaret(it.vim, event.dataContext.vim)
          KeyHandler.getInstance().reset(it.vim)
        }
      }
      //endregion

      // Do not normalize carets after native undo/redo. The platform undo (UndoRedo.execute) treats caret movement as a
      // separate undo step by default ('ide.undo.transparent.caret.movement' = false): before reverting the document it
      // checks whether the caret matches the state recorded with the edit, and if not, it only restores that caret and
      // consumes the keypress. Moving the caret here, in afterActionPerformed of the undo action itself, keeps the caret
      // perpetually mismatched, so every subsequent Ctrl+Z is spent restoring the caret and the text is never reverted
      // (VIM-4287). Vim's own `u` is unaffected because it calls UndoManager directly with that registry flag forced on.
      if (!isVimAction(action) && !isUndoRedoAction(ActionManager.getInstance().getId(action))) {
        if (editor != null && isAwaitingBackend(action, editor, editorStateBeforeAction)) {
          caretNormalizer.normalizeAfterNextCaretMove(editor)
        } else {
          caretNormalizer.normalize(editor)
        }
      }
    }

    private fun isVimAction(action: AnAction): Boolean = (action as? AnActionWrapper)?.delegate is VimShortcutKeyAction

    /**
     * Rider and remote development frontends (JetBrains Client) replace some actions (e.g. `CommentByLineComment` for
     * C#) with ones that just send a request to the backend, whose changes arrive later. Such an action might still run
     * on the frontend instead, in which case it has already changed the editor.
     */
    private fun isAwaitingBackend(action: AnAction, editor: Editor, editorStateBeforeAction: EditorState?): Boolean =
      action.isPossiblyDelegatingToBackend() && editorStateBeforeAction?.isUnchangedIn(editor) == true

    private fun isGotoAction(actionId: String?): Boolean =
      actionId == IdeActions.ACTION_GOTO_BACK || actionId == IdeActions.ACTION_GOTO_FORWARD

    private fun isUndoRedoAction(actionId: String?): Boolean =
      actionId == IdeActions.ACTION_UNDO || actionId == IdeActions.ACTION_REDO

    private fun saveJumpBeforeGoto(event: AnActionEvent, editor: Editor?) {
      val project = event.dataContext.getData(CommonDataKeys.PROJECT)
      val currentEditor = editor
        ?: event.dataContext.getData(CommonDataKeys.EDITOR)
        ?: project?.let { VimListenerManager.VimLastSelectedEditorTracker.getLastSelectedEditor(it) }
        ?: project?.let { FileEditorManager.getInstance(it).selectedTextEditor }
      if (currentEditor != null && !currentEditor.isIdeaVimDisabledHere) {
        injector.jumpService.saveJumpLocation(currentEditor.vim)
      }
    }

    private class EditorState(editor: Editor) {
      private val documentStamp = editor.document.modificationStamp
      private val caretOffset = editor.caretModel.offset

      fun isUnchangedIn(editor: Editor): Boolean =
        editor.document.modificationStamp == documentStamp && editor.caretModel.offset == caretOffset
    }

    /**
     * IDE actions might leave the caret on the line break, which is not a valid position in Normal mode (VIM-4245).
     */
    private class CaretNormalizer {
      private var pendingNormalization: Disposable? = null

      fun normalize(editor: Editor?) {
        // IdeaVim deinitializes an editor later than the platform disposes it, so vimInitialised is not enough
        if (editor == null || editor.isDisposed || !editor.vimInitialised) return
        val vimEditor = editor.vim
        if (vimEditor.allowsCaretAtLineEnd()) return

        for (caret in editor.caretModel.allCarets) {
          val normalized = vimEditor.normalizeOffset(caret.offset, false)
          if (normalized != caret.offset) {
            caret.moveToOffset(normalized)
          }
        }
      }

      /**
       * Waits for the caret move made by the backend before normalizing (VIM-4336).
       *
       * Moving the caret while the backend request is pending would undo the backend's caret move. The frontend treats
       * our move as a user change made in the meantime, and replays it on top of the backend's changes once they
       * arrive. E.g. repeated `CommentByLineComment` would keep the caret on the just commented line.
       */
      fun normalizeAfterNextCaretMove(editor: Editor) {
        cancelPendingNormalization()
        if (editor.isDisposed) return
        val disposable = Disposer.newDisposable("IdeaVim caret normalization after backend action")
        EditorUtil.disposeWithEditor(editor, disposable)
        pendingNormalization = disposable
        editor.caretModel.addCaretListener(object : CaretListener {
          override fun caretPositionChanged(event: CaretEvent) {
            cancelPendingNormalization()
            // The backend's changes are applied together, and a caret move made while they're being applied might not
            // be sent to the backend
            ApplicationManager.getApplication().invokeLater({
              if (VimPlugin.isEnabled()) normalize(editor)
            }, { editor.isDisposed })
          }
        }, disposable)
      }

      private fun cancelPendingNormalization() {
        pendingNormalization?.let { Disposer.dispose(it) }
        pendingNormalization = null
      }
    }

    private data class CompletionData(
      val completionStartMarker: RangeMarker,
      val completionEndMarker: RangeMarker,
      val originalStartOffset: Int,
      val originalDocumentLength: Int,
    ) {
      fun recordCompletion(editor: Editor) {
        if (!completionStartMarker.isValid || !completionEndMarker.isValid) {
          return
        }

        val completionStartOffset = completionStartMarker.startOffset
        val completionEndOffset = completionEndMarker.endOffset
        if (completionEndOffset < completionStartOffset) {
          return
        }
        val caretOffset = editor.caretModel.primaryCaret.offset
        val completedCharCount = completionEndOffset - completionStartOffset
        val deletedTailLength = originalDocumentLength + (completionStartOffset - originalStartOffset) +
          completedCharCount - editor.document.textLength

        if (deletedTailLength > 0) {
          val deleteKey = KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0)
          recordSynthesizedKeys(List(deletedTailLength) { deleteKey })
        }

        val completedText = editor.document.getText(TextRange(completionStartOffset, completionEndOffset))
        recordSynthesizedKeys(injector.parser.stringToKeys(completedText))

        val caretShift = completedCharCount - (caretOffset - completionStartOffset)
        if (caretShift > 0) {
          val leftArrowKey = KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, 0)
          recordSynthesizedKeys(List(caretShift) { leftArrowKey })
        }
      }

      fun dispose() {
        completionStartMarker.dispose()
        completionEndMarker.dispose()
      }
    }
  }

  //region Handle mode and selection for Live Templates and refactorings
  /**
   * Listen to template notifications to provide additional handling of templates, selection and Vim mode
   *
   * Most of the handling of templates is done by [IdeaSelectionControl]. When moving between editable segments of a
   * template, the editor will remove the current selection and add a selection for the text of the new segment, if any.
   * [IdeaSelectionControl] will be notified and handle Vim mode based on the `'idearefactormode'` option. This will
   * switch to Select mode for each variable by default (or Insert if there's no text) or Visual/Normal mode when the
   * option is set to "visual".
   *
   * Select mode makes IdeaVim behaviour a little more like a traditional editor. Inserting a Live Template is typically
   * done in Insert mode, so moving to the next editable segment always switches to Select mode, ready to continue
   * typing. At the end of the template, the caret is still in Insert mode, still ready to continue typing.
   *
   * The exception is for an "inline" template. This is an editable segment placed on top of existing text and is
   * typically used to rename a symbol. This is usually a refactoring started with an explicit action, and switching to
   * Select mode means the user is ready to start typing. However, accepting the change should switch back to Normal, as
   * the editing/refactoring is complete. This also helps when the refactoring shows a progress dialog, since Escape to
   * switch back to Normal can cancel the refactoring.
   *
   * Again, this is like a traditional editor, and still only changes Vim mode based on an explicit action.
   *
   * This class handles the following edge cases that [IdeaSelectionControl] cannot:
   * * When `'idearefactormode'` is "keep" it will maintain the current Vim mode, by removing the current selection
   *   (so [IdeaSelectionControl] does nothing). It also ensures that the current Vim selection mode matches the actual
   *   selection (i.e., character wise vs line wise).
   * * When the editor is moving to the next segment but there is no current selection and the next segment is empty,
   *   there will be no change in selection and [IdeaSelectionControl] will not be notified. This class will switch to
   *   Insert mode when `'idearefactormode'` is set to "select" and Normal when it's "visual".
   * * A special case of the above scenario is moving to the end of the template, which always has no selection. If
   *   there is no current selection [IdeaSelectionControl] is not called and the mode is not updated, so we stay in
   *   whatever mode the user had last - Insert, Normal, whatever. When there is a selection, [IdeaSelectionControl]
   *   will be called, but since there is no template active anymore, it would set the mode to Normal. This class will
   *   switch to Insert when `'idearefactormode'` is "select" and Normal for "visual". It does nothing for "keep".
   * * If the template is an "inline" template, it is typically a rename refactoring on existing text.
   *   When ending the template and `'idearefactormode'` is "select", the above would leave is in Insert mode. This
   *   class will switch to Normal for inline templates, for both "select" and "visual". It does nothing for "keep".
   */
  class VimTemplateManagerListener : TemplateManagerListener {
    override fun templateStarted(state: TemplateState) {
      if (VimPlugin.isNotEnabled()) return
      val editor = state.editor ?: return

      state.addTemplateStateListener(object : TemplateEditingAdapter() {
        override fun currentVariableChanged(
          templateState: TemplateState,
          template: Template?,
          oldIndex: Int,
          newIndex: Int,
        ) {
          fun VimEditor.exitMode() = when (this.mode) {
            is Mode.SELECT -> this.exitSelectMode(adjustCaretPosition = false)
            is Mode.VISUAL -> this.exitVisualMode()
            is Mode.INSERT -> this.exitInsertMode(injector.executionContextManager.getEditorExecutionContext(this))
            else -> Unit
          }

          fun Template?.myIsInline() = this is TemplateImpl && this.isInline

          val vimEditor = editor.vim

          // This function is called when moving between variables. It is called with oldIndex == -1 when moving to the
          // first variable, and newIndex == -1 just before ending, when moving to the end of the template text, or to
          // $END$ (which is treated as a segment, but not a variable). If there are no variables, it is called with
          // oldIndex == newIndex == -1.
          if (vimEditor.isIdeaRefactorModeKeep) {
            // Restore the mode captured before the current action (see IdeaSpecifics.modeBeforeAction) in case the
            // template's selection churn drifted it. Must run before correctEditorSelection, which syncs the editor
            // selection to whatever the current Vim mode is.
            modeBeforeAction?.let { savedMode ->
              if (vimEditor.mode != savedMode) vimEditor.mode = savedMode
            }
            IdeaRefactorModeHelper.correctEditorSelection(templateState.editor)
            adjustCaretIntoTemplateRange(vimEditor)
          } else {
            if (newIndex >= 0 && !template.myIsInline() && vimEditor.isIdeaRefactorModeSelect &&
              vimEditor.mode is Mode.INSERT && editor.selectionModel.hasSelection()
            ) {
              vimEditor.exitMode()
              selectTemplateVariable(templateState)
            }

            // The editor places the caret at the exclusive end of the variable. For Visual, unless we've enabled
            // exclusive selection, move it to the inclusive end.
            // Note that "keep" does this as part of IdeaRefactorModeHelper
            if (editor.selectionModel.hasSelection()
              && !editor.vim.isIdeaRefactorModeSelect
              && templateState.currentVariableRange?.endOffset == editor.caretModel.offset
              && !injector.options(vimEditor).selection.contains("exclusive")
            ) {
              vimEditor.primaryCaret()
                .moveToInlayAwareOffset((editor.selectionModel.selectionEnd - 1).coerceAtLeast(editor.selectionModel.selectionStart))
            }

            if (newIndex == -1 && template.myIsInline() && vimEditor.isIdeaRefactorModeSelect) {
              // Rename refactoring has just completed with 'idearefactormode' in "select". Return to Normal instead of
              // our default behaviour of switching to Insert
              if (vimEditor.mode !is Mode.NORMAL) {
                vimEditor.exitMode()
                vimEditor.mode = Mode.NORMAL()
              }
            } else {
              // IdeaSelectionControl will not be called if we're moving to a new variable with no change in selection.
              // And if we're moving to the end of the template, the change in selection will reset us to Normal because
              // IdeaSelectionControl will be called when the template is no longer active.
              if ((!editor.selectionModel.hasSelection() && !vimEditor.mode.hasVisualSelection) || newIndex == -1) {
                if (vimEditor.isIdeaRefactorModeSelect) {
                  if (vimEditor.mode !is Mode.INSERT) {
                    vimEditor.exitMode()
                    injector.application.runReadAction {
                      val context = injector.executionContextManager.getEditorExecutionContext(editor.vim)
                      VimPlugin.getChange().insertBeforeCaret(editor.vim, context)
                    }
                  }
                } else {
                  vimEditor.mode = Mode.NORMAL()
                }
              }
            }
          }
        }

        private fun selectTemplateVariable(state: TemplateState) {
          // Leaving Insert moves the caret and can replay a counted insertion. Restore the updated field.
          val range = state.currentVariableRange ?: return
          editor.caretModel.moveToOffset(range.endOffset)
          editor.selectionModel.setSelection(range.startOffset, range.endOffset)
          val visualMotion = VimPlugin.getVisualMotion()
          visualMotion.enterSelectMode(editor.vim, visualMotion.detectSelectionType(editor.vim))
          KeyHandler.getInstance().reset(editor.vim)
        }

        private fun adjustCaretIntoTemplateRange(vimEditor: VimEditor) {
          ApplicationManager.getApplication().invokeLater {
            if (editor.isDisposed) return@invokeLater
            if (vimEditor.mode !is Mode.NORMAL) return@invokeLater
            val range = TemplateManagerImpl.getTemplateState(editor)?.currentVariableRange ?: return@invokeLater
            if (!range.isEmpty && editor.caretModel.offset >= range.endOffset) {
              editor.caretModel.moveToOffset(range.endOffset - 1)
            }
          }
        }
      })
    }
  }
  //endregion

  //region Register shortcuts for lookup and perform partial reset
  class LookupTopicListener : LookupManagerListener {
    override fun activeLookupChanged(oldLookup: Lookup?, newLookup: Lookup?) {
      if (VimPlugin.isNotEnabled()) return

      // Lookup opened
      if (oldLookup == null && newLookup is LookupImpl) {
        if (newLookup.editor.isIdeaVimDisabledHere) return

        (VimPlugin.getKey() as VimKeyGroupBase).registerShortcutsForLookup(newLookup)

        // In Rider/CLion Nova, the popup manager (due to LookupSummaryInfo parameter info popup)
        // consumes Escape before the action system runs, so IdeaVim never sees it.
        // Listen for the lookup cancellation by Escape to exit insert mode.
        if (escapeMayBeConsumedByLookupPopup()) {
          newLookup.addLookupListener(RiderEscLookupListener(newLookup.editor))
        }
      }

      // Lookup closed
      if (oldLookup != null && newLookup == null) {
        val editor = oldLookup.editor
        if (editor.isIdeaVimDisabledHere) return
        // VIM-1858
        KeyHandler.getInstance().partialReset(editor.vim)
      }
    }
  }

  /**
   * Whether the LookupSummaryInfo popup next to the lookup can consume Escape.
   *
   * VIM-4369: the JetBrains Client of Rider/CLion Nova (split mode) shows this popup too, and there it always consumes
   * Escape: it lets Escape through only for an autopopup completion, but the completion runs on the backend, so the
   * client never knows that it is one. [isRider] and [isClionNova] are false in the client.
   */
  internal fun escapeMayBeConsumedByLookupPopup(): Boolean =
    isRider() || isClionNova() || PlatformUtils.isJetBrainsClient()

  /**
   * Tracks whether the last KEY_PRESSED was Escape. Needed because [LookupEvent.isCanceledExplicitly]
   * is also true for non-Esc keys in Rider/CLion Nova (e.g. space), so it can't be used on its own
   * to decide whether to exit insert mode. Wired up as an IdeEventQueue preprocessor in
   * [VimListenerManager.GlobalListeners.enable].
   */
  internal object RiderEscAwtKeyTracker {
    private val LOG = com.intellij.openapi.diagnostic.Logger.getInstance(RiderEscAwtKeyTracker::class.java)

    @Volatile
    var lastKeyPressedWasEscape: Boolean = false
      private set

    fun onAwtEvent(event: AWTEvent) {
      if (event is KeyEvent && event.id == KeyEvent.KEY_PRESSED) {
        val isEsc = event.keyCode == KeyEvent.VK_ESCAPE
        lastKeyPressedWasEscape = isEsc
        if (LOG.isTraceEnabled) {
          LOG.trace("RiderEscAwtKeyTracker KEY_PRESSED keyCode=${event.keyCode} isEsc=$isEsc")
        }
      }
    }
  }

  /**
   * In Rider/CLion Nova, the popup manager (due to LookupSummaryInfo parameter info popup)
   * consumes Escape before the action system runs, so IdeaVim never sees it.
   * This listener exits insert mode when the lookup is explicitly cancelled (Escape).
   */
  private class RiderEscLookupListener(private val editor: Editor) : com.intellij.codeInsight.lookup.LookupListener {
    override fun lookupCanceled(event: com.intellij.codeInsight.lookup.LookupEvent) {
      if (RiderEscAwtKeyTracker.lastKeyPressedWasEscape && editor.vim.mode is Mode.INSERT && !isEscapeOwnedByIde()) {
        editor.vim.exitInsertMode(injector.executionContextManager.getEditorExecutionContext(editor.vim))
        KeyHandler.getInstance().reset(editor.vim)
      }
    }

    /** With `sethandler <Esc> i:ide`, Escape only closes the lookup and the editor stays in Insert mode */
    private fun isEscapeOwnedByIde(): Boolean {
      val escape = KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0)
      return VimPlugin.getKey().savedShortcutConflicts[escape]?.forEditor(editor.vim) == ShortcutOwner.IDE
    }
  }
  //endregion

  //region Hide Vim search highlights when showing IntelliJ search results
  class VimFindModelListener : FindModelListener {
    override fun findNextModelChanged() {
      if (VimPlugin.isNotEnabled()) return
      VimPlugin.getSearch().clearSearchHighlight()
    }
  }
  //endregion
}

//region Find action ID
internal class FindActionIdAction : DumbAwareToggleAction() {
  override fun isSelected(e: AnActionEvent): Boolean {
    initInjector()
    return injector.globalIjOptions().ideatrackactionids
  }

  override fun setSelected(e: AnActionEvent, state: Boolean) {
    initInjector()
    injector.globalIjOptions().ideatrackactionids = !injector.globalIjOptions().ideatrackactionids
  }

  override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT
}
//endregion

/**
 * Records keys that stand in for something the IDE did rather than something the user typed.
 *
 * Accepting a completion item is an IDE action, not a Vim command, so both a macro and `.` would otherwise replay
 * only the typed prefix. Both are given the keys that would have produced the same text instead.
 */
private fun recordSynthesizedKeys(keys: List<KeyStroke>) {
  val register = injector.registerGroup
  if (register.isRecording) keys.forEach { register.recordKeyStroke(it) }
  VimRedoBuffer.recordSynthesizedKeys(keys)
}
