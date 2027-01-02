/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.listener

import com.intellij.codeWithMe.ClientId
import com.intellij.codeWithMe.ClientId.Companion.isLocal
import com.intellij.ide.AppLifecycleListener
import com.intellij.ide.ui.UISettings
import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.diagnostic.trace
import com.intellij.openapi.editor.Caret
import com.intellij.openapi.editor.ClientEditorManager
import com.intellij.openapi.editor.Document
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.EditorFactory
import com.intellij.openapi.editor.EditorKind
import com.intellij.openapi.editor.actionSystem.TypedAction
import com.intellij.openapi.editor.event.CaretEvent
import com.intellij.openapi.editor.event.CaretListener
import com.intellij.openapi.editor.event.DocumentEvent
import com.intellij.openapi.editor.event.DocumentListener
import com.intellij.openapi.editor.event.EditorFactoryEvent
import com.intellij.openapi.editor.event.EditorFactoryListener
import com.intellij.openapi.editor.event.EditorMouseEvent
import com.intellij.openapi.editor.event.EditorMouseEventArea
import com.intellij.openapi.editor.event.EditorMouseListener
import com.intellij.openapi.editor.event.EditorMouseMotionListener
import com.intellij.openapi.editor.event.SelectionEvent
import com.intellij.openapi.editor.event.SelectionListener
import com.intellij.openapi.editor.event.VisibleAreaEvent
import com.intellij.openapi.editor.event.VisibleAreaListener
import com.intellij.openapi.editor.ex.EditorEx
import com.intellij.openapi.editor.ex.FocusChangeListener
import com.intellij.openapi.editor.ex.FoldingListener
import com.intellij.openapi.editor.impl.EditorComponentImpl
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.fileEditor.FileDocumentManagerListener
import com.intellij.openapi.fileEditor.FileEditor
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.FileEditorManagerEvent
import com.intellij.openapi.fileEditor.FileEditorManagerListener
import com.intellij.openapi.fileEditor.FileOpenedSyncListener
import com.intellij.openapi.fileEditor.TextEditor
import com.intellij.openapi.fileEditor.ex.FileEditorManagerEx
import com.intellij.openapi.fileEditor.ex.FileEditorWithProvider
import com.intellij.openapi.fileEditor.impl.EditorComposite
import com.intellij.openapi.fileEditor.impl.EditorWindow
import com.intellij.openapi.observable.util.addKeyListener
import com.intellij.openapi.project.Project
import com.intellij.openapi.project.ProjectManager
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.util.Key
import com.intellij.openapi.util.TextRange
import com.intellij.openapi.util.removeUserData
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.vfs.VirtualFileManager
import com.intellij.openapi.vfs.newvfs.BulkFileListener
import com.intellij.openapi.vfs.newvfs.events.VFileCreateEvent
import com.intellij.openapi.vfs.newvfs.events.VFileEvent
import com.intellij.testFramework.LightVirtualFile
import com.intellij.util.Alarm
import com.intellij.util.ExceptionUtil
import com.intellij.util.SlowOperations
import com.maddyhome.idea.vim.EventFacade
import com.maddyhome.idea.vim.KeyHandler
import com.maddyhome.idea.vim.VimKeyListener
import com.maddyhome.idea.vim.VimPlugin
import com.maddyhome.idea.vim.VimTypedActionHandler
import com.maddyhome.idea.vim.action.OutsideEditorKeyDispatcher
import com.maddyhome.idea.vim.api.LocalOptionInitialisationScenario
import com.maddyhome.idea.vim.api.Options
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.api.VimEditorGroup
import com.maddyhome.idea.vim.api.VirtualBufferKind
import com.maddyhome.idea.vim.api.coerceOffset
import com.maddyhome.idea.vim.api.getLineEndForOffset
import com.maddyhome.idea.vim.api.getLineStartForOffset
import com.maddyhome.idea.vim.api.globalOptions
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.autocmd.AutoCmdEvent
import com.maddyhome.idea.vim.autocmd.IjFileTypeMapping
import com.maddyhome.idea.vim.common.ModeChangeListener
import com.maddyhome.idea.vim.common.ModeWillChangeListener
import com.maddyhome.idea.vim.group.CommentsOptionInitializer
import com.maddyhome.idea.vim.group.ConsoleOptionChangeListener
import com.maddyhome.idea.vim.group.ControlCharsEditorHighlighter
import com.maddyhome.idea.vim.group.FileGroupHelper
import com.maddyhome.idea.vim.group.IjOptions
import com.maddyhome.idea.vim.group.IjVimRedrawService
import com.maddyhome.idea.vim.group.KeymapChangeListener
import com.maddyhome.idea.vim.group.MarkUpdater
import com.maddyhome.idea.vim.group.MotionGroup
import com.maddyhome.idea.vim.group.NumberChangeListener
import com.maddyhome.idea.vim.group.OptionGroup
import com.maddyhome.idea.vim.group.ScrollOptionsChangeListener
import com.maddyhome.idea.vim.group.WindowJumpsChangeListener
import com.maddyhome.idea.vim.group.startBackendUndoSteps
import com.maddyhome.idea.vim.group.visual.IdeaSelectionControl
import com.maddyhome.idea.vim.group.visual.VimVisualTimer
import com.maddyhome.idea.vim.group.visual.moveCaretOneCharLeftFromSelectionEnd
import com.maddyhome.idea.vim.helper.CaretVisualAttributesListener
import com.maddyhome.idea.vim.helper.CmdwinKeys
import com.maddyhome.idea.vim.helper.EditorHelper
import com.maddyhome.idea.vim.helper.GuicursorChangeListener
import com.maddyhome.idea.vim.helper.StrictMode
import com.maddyhome.idea.vim.helper.VirtualSpaceUpdater
import com.maddyhome.idea.vim.helper.allowsCaretAtLineEnd
import com.maddyhome.idea.vim.helper.clearCurrentSearchMatchHighlight
import com.maddyhome.idea.vim.helper.exitSelectMode
import com.maddyhome.idea.vim.helper.exitVisualMode
import com.maddyhome.idea.vim.helper.forceBarCursor
import com.maddyhome.idea.vim.helper.inVisualMode
import com.maddyhome.idea.vim.helper.isIdeaVimDisabledHere
import com.maddyhome.idea.vim.helper.moveToInlayAwareOffset
import com.maddyhome.idea.vim.helper.resetVimLastColumn
import com.maddyhome.idea.vim.helper.updateCaretsVisualAttributes
import com.maddyhome.idea.vim.helper.vimDisabled
import com.maddyhome.idea.vim.helper.vimInitialised
import com.maddyhome.idea.vim.helper.vimSearchHighlights
import com.maddyhome.idea.vim.key.noteCaretMoveInInsertSession
import com.maddyhome.idea.vim.key.resetAbbreviationSession
import com.maddyhome.idea.vim.listener.VimListenerManager.VimEditorFactoryListener.scheduleDeferredInitialisation
import com.maddyhome.idea.vim.newapi.ClipboardAutoselectChangeListener
import com.maddyhome.idea.vim.newapi.IjVimEditor
import com.maddyhome.idea.vim.newapi.IjVimSearchGroup
import com.maddyhome.idea.vim.newapi.InsertTimeRecorder
import com.maddyhome.idea.vim.newapi.globalIjOptions
import com.maddyhome.idea.vim.newapi.ij
import com.maddyhome.idea.vim.newapi.vim
import com.maddyhome.idea.vim.options.helpers.LangNoRemapChangeListener
import com.maddyhome.idea.vim.options.helpers.LangRemapChangeListener
import com.maddyhome.idea.vim.state.mode.CtrlXCompletionMode
import com.maddyhome.idea.vim.state.mode.Mode
import com.maddyhome.idea.vim.state.mode.inSelectMode
import com.maddyhome.idea.vim.state.mode.selectionType
import com.maddyhome.idea.vim.ui.ShowCmdOptionChangeListener
import com.maddyhome.idea.vim.ui.ShowCmdWidgetUpdater
import com.maddyhome.idea.vim.ui.widgets.macro.MacroWidgetListener
import com.maddyhome.idea.vim.ui.widgets.macro.macroWidgetOptionListener
import com.maddyhome.idea.vim.ui.widgets.mode.listeners.ModeWidgetListener
import com.maddyhome.idea.vim.ui.widgets.mode.modeWidgetOptionListener
import org.jetbrains.annotations.TestOnly
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.awt.event.MouseWheelEvent
import java.awt.event.MouseWheelListener
import java.lang.ref.WeakReference
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import javax.swing.SwingUtilities

/**
 * @author Alex Plate
 */


/**
 * Get the editor that was in use when the new editor was opened
 *
 * We need this to copy its window local options. This will be the editor that hosted the command line for
 * `:edit {file}` or was the source of a ctrl+click navigation.
 *
 * Unfortunately, we're not given enough context to know what caused the new editor to open (and we might be
 * initialising already open editors after disabling/enabling the plugin). So we'll use the currently selected editor.
 * This will be the last focused editor, so will work for Vim command line commands, ctrl+click, etc. It also works for
 * opening a file from Search Everywhere or a tool window such as the Project view or Find Usages results.
 *
 * Make sure the selected editor isn't the new editor, which can happen if there are no other editors open.
 */
private fun getOpeningEditor(newEditor: Editor) = newEditor.project?.let { project ->
  // We can't rely on FileEditorManager.selectedTextEditor because we're trying to retrieve the selected text editor
  // while creating a text editor that is about to become the selected text editor.
  // This worked fine for 2024.2, but internal changes for 2024.3 broke things. It appears that the currently selected
  // text editor is reset to null while the soon-to-be-selected text editor is being created. We therefore track the
  // last selected editor manually.
  // Note that if we ever switch back to FileEditorManager.selectedTextEditor, be careful of recursion, because the
  // actual editor might be created on-demand, which would notify our initialisation method, which would call us...
  VimListenerManager.VimLastSelectedEditorTracker.getLastSelectedEditor(project)?.takeUnless { it == newEditor }
}

object VimListenerManager {

  private val logger = Logger.getInstance(VimListenerManager::class.java)
  private val editorListenersDisposableKey = Key.create<Disposable>("IdeaVim listeners disposable")
  private var firstEditorInitialised = false

  fun turnOn() {
    GlobalListeners.enable()
    SlowOperations.knownIssue("VIM-3648, VIM-3649").use {
      EditorListeners.addAll()
    }

    val caretVisualAttributesListener = CaretVisualAttributesListener()
    injector.listenersNotifier.myEditorListeners.add(caretVisualAttributesListener)
    injector.listenersNotifier.modeChangeListeners.add(caretVisualAttributesListener)
    injector.listenersNotifier.isReplaceCharListeners.add(caretVisualAttributesListener)
    ApplicationManager.getApplication().invokeAndWait {
      caretVisualAttributesListener.updateAllEditorsCaretsVisual()
    }

    // Before InsertTimeRecorder, so that one undo reverts the insert together with the renamed tag
    injector.listenersNotifier.modeChangeListeners.add(PairedTagSyncModeListener)
    val insertTimeRecorder = InsertTimeRecorder()
    injector.listenersNotifier.modeChangeListeners.add(insertTimeRecorder)

    injector.listenersNotifier.modeChangeListeners.add(AbbreviationSessionResetListener())

    injector.listenersNotifier.modeWillChangeListeners.add(AutoCmdInsertEnterListener())
    injector.listenersNotifier.modeChangeListeners.add(AutoCmdInsertLeaveListener())

    val modeWidgetListener = ModeWidgetListener()
    injector.listenersNotifier.modeChangeListeners.add(modeWidgetListener)
    injector.listenersNotifier.myEditorListeners.add(modeWidgetListener)
    injector.listenersNotifier.vimPluginListeners.add(modeWidgetListener)

    val macroWidgetListener = MacroWidgetListener()
    injector.listenersNotifier.macroRecordingListeners.add(macroWidgetListener)
    injector.listenersNotifier.vimPluginListeners.add(macroWidgetListener)

    injector.listenersNotifier.myEditorListeners.add(IJEditorFocusListener())
    injector.listenersNotifier.myEditorListeners.add(ShowCmdWidgetUpdater())

    injector.listenersNotifier.modeChangeListeners.add(IjVimRedrawService.RedrawListener)
    injector.listenersNotifier.modeChangeListeners.add(VirtualSpaceUpdater)
  }

  fun turnOff() {
    GlobalListeners.disable()
    EditorListeners.removeAll()
    injector.listenersNotifier.reset()
  }

  object GlobalListeners {
    fun enable() {
      val typedAction = TypedAction.getInstance()
      if (typedAction.rawHandler !is VimTypedActionHandler) {
        // Actually this if should always be true, but just as protection
        EventFacade.getInstance().setupTypedActionHandler(VimTypedActionHandler(typedAction.rawHandler))
      } else {
        StrictMode.fail("typeAction expected to be non-vim.")
      }

      val optionGroup = VimPlugin.getOptionGroup()
      optionGroup.addEffectiveOptionValueChangeListener(Options.guicursor, GuicursorChangeListener)
      optionGroup.addGlobalOptionChangeListener(Options.langremap, LangRemapChangeListener)
      optionGroup.addGlobalOptionChangeListener(Options.langnoremap, LangNoRemapChangeListener)
      optionGroup.addEffectiveOptionValueChangeListener(Options.number, NumberChangeListener)
      optionGroup.addEffectiveOptionValueChangeListener(
        IjOptions.relativenumber,
        NumberChangeListener
      )
      optionGroup.addEffectiveOptionValueChangeListener(Options.scrolloff, ScrollOptionsChangeListener)
      optionGroup.addEffectiveOptionValueChangeListener(Options.virtualedit, VirtualSpaceUpdater)
      optionGroup.addGlobalOptionChangeListener(Options.showcmd, ShowCmdOptionChangeListener)
      optionGroup.addGlobalOptionChangeListener(Options.showmode, modeWidgetOptionListener)
      optionGroup.addGlobalOptionChangeListener(Options.showmode, macroWidgetOptionListener)
      optionGroup.addEffectiveOptionValueChangeListener(Options.keymap, KeymapChangeListener)
      optionGroup.addGlobalOptionChangeListener(Options.ideawindowjumps, WindowJumpsChangeListener)
      optionGroup.addGlobalOptionChangeListener(IjOptions.ideaeditor, ConsoleOptionChangeListener)
      optionGroup.addGlobalOptionChangeListener(Options.clipboard, ClipboardAutoselectChangeListener)

      // The listeners are registered _after_ ideavimrc has been evaluated, so trigger these listeners to ensure we're
      // up to date
      // TODO: Why do we register listeners after evaluating ideavimrc?
      modeWidgetOptionListener.onGlobalOptionChanged()
      macroWidgetOptionListener.onGlobalOptionChanged()
      ClipboardAutoselectChangeListener.onGlobalOptionChanged()

      // Listen for and initialise new editors
      EventFacade.getInstance()
        .addEditorFactoryListener(VimEditorFactoryListener, VimPlugin.getInstance().onOffDisposable)
      val busConnection =
        ApplicationManager.getApplication().messageBus.connect(VimPlugin.getInstance().onOffDisposable)
      busConnection.subscribe(FileOpenedSyncListener.TOPIC, VimEditorFactoryListener)
      busConnection.subscribe(VirtualFileManager.VFS_CHANGES, BufNewFileTracker)
      busConnection.subscribe(FileDocumentManagerListener.TOPIC, BufWriteListener)
      // The IDE saves its settings before it disposes plugins, so the registry override has to go before that
      busConnection.subscribe(AppLifecycleListener.TOPIC, object : AppLifecycleListener {
        override fun beforeAppWillBeClosed(isRestart: Boolean) = ClipboardAutoselectChangeListener.restore()
      })

      OutsideEditorKeyDispatcher.getInstance().installListeners()

      com.intellij.ide.IdeEventQueue.getInstance()
        .addDispatcher(ComposedTextDispatcher, VimPlugin.getInstance().onOffDisposable)
      com.intellij.ide.IdeEventQueue.getInstance()
        .addDispatcher(NonAsciiKeyWithModifiersDispatcher, VimPlugin.getInstance().onOffDisposable)

      // VIM-4205: feed Esc presses to RiderEscAwtKeyTracker. Must be a preprocessor (not a dispatcher)
      // so it fires before Rider's popup manager consumes the event.
      if (IdeaSpecifics.escapeMayBeConsumedByLookupPopup()) {
        com.intellij.ide.IdeEventQueue.getInstance().addPreprocessor(
          { event ->
            IdeaSpecifics.RiderEscAwtKeyTracker.onAwtEvent(event)
            false
          },
          VimPlugin.getInstance().onOffDisposable,
        )
      }
    }

    fun disable() {
      EventFacade.getInstance().restoreTypedActionHandler()
      OutsideEditorKeyDispatcher.getInstance().removeListeners()

      val optionGroup = VimPlugin.getOptionGroup()
      optionGroup.removeEffectiveOptionValueChangeListener(Options.guicursor, GuicursorChangeListener)
      optionGroup.removeGlobalOptionChangeListener(Options.langremap, LangRemapChangeListener)
      optionGroup.removeGlobalOptionChangeListener(Options.langnoremap, LangNoRemapChangeListener)
      optionGroup.removeEffectiveOptionValueChangeListener(Options.number, NumberChangeListener)
      optionGroup.removeEffectiveOptionValueChangeListener(
        IjOptions.relativenumber,
        NumberChangeListener
      )
      optionGroup.removeEffectiveOptionValueChangeListener(Options.scrolloff, ScrollOptionsChangeListener)
      optionGroup.removeEffectiveOptionValueChangeListener(Options.virtualedit, VirtualSpaceUpdater)
      optionGroup.removeGlobalOptionChangeListener(Options.showcmd, ShowCmdOptionChangeListener)
      optionGroup.removeGlobalOptionChangeListener(Options.showmode, modeWidgetOptionListener)
      optionGroup.removeGlobalOptionChangeListener(Options.showmode, macroWidgetOptionListener)
      optionGroup.removeGlobalOptionChangeListener(Options.ideawindowjumps, WindowJumpsChangeListener)
      optionGroup.removeGlobalOptionChangeListener(IjOptions.ideaeditor, ConsoleOptionChangeListener)
      optionGroup.removeGlobalOptionChangeListener(Options.clipboard, ClipboardAutoselectChangeListener)
      ClipboardAutoselectChangeListener.restore()

      BufNewFileTracker.clear()
    }
  }

  object EditorListeners {
    fun addAll() {
      val initialisedEditors = mutableSetOf<Editor>()

      // We are initialising all currently open editors. We treat the currently selected editor (per-project) as the
      // opening editor for all other editors. Make sure it's initialised first, and with FALLBACK to get the settings
      // from `~/.ideavimrc`. All other editors will be initialised as NEW from the project's selected editor
      ProjectManager.getInstanceIfCreated()?.let { projectManager ->
        projectManager.openProjects.forEach { project ->
          FileEditorManager.getInstance(project).selectedTextEditor?.let { editor ->
            val scenario = if (!firstEditorInitialised) {
              LocalOptionInitialisationScenario.FALLBACK
            } else {
              LocalOptionInitialisationScenario.EDIT
            }
            add(editor, injector.fallbackWindow, scenario)
            initialisedEditors.add(editor)
            firstEditorInitialised = true
          }
        }
      }

      // We could have a split window in this list, but since they're all being initialised from the same opening editor
      // there's no need to use the SPLIT scenario
      // Make sure we get all editors, including uninitialised
      injector.editorGroup.getEditorsRaw().forEach { vimEditor ->
        val editor = vimEditor.ij
        if (!initialisedEditors.contains(editor)) {
          add(editor, getOpeningEditor(editor)?.vim ?: injector.fallbackWindow, LocalOptionInitialisationScenario.NEW)
        }
      }
    }

    fun removeAll() {
      injector.editorGroup.getEditors().forEach { editor ->
        remove(editor.ij)
      }
    }

    fun add(editor: Editor, openingEditor: VimEditor, scenario: LocalOptionInitialisationScenario) {
      // We shouldn't be called with anything other than local editors, but let's just be sure. This will prevent any
      // unsupported editor from incorrectly being initialised.
      // TODO: If the user changes the 'ideavimsupport' option, existing editors won't be initialised
      if (vimDisabled(editor)) return

      // Protect against double initialisation
      if (editor.getUserData(editorListenersDisposableKey) != null) {
        return
      }

      // Make sure we explicitly dispose this per-editor disposable!
      // Because the listeners are registered with a parent disposable, they add child disposables that have to call a
      // method on the editor to remove the listener. This means the disposable contains a reference to the editor (even
      // if the listener handler is a singleton that doesn't hold a reference).
      // Unless the per-editor disposable is disposed, all of these disposables sit in the disposer tree until the
      // parent disposable is disposed, which will mean we leak editor instances.
      // The per-editor disposable is explicitly disposed when the editor is released, and disposed via its parent when
      // the plugin's on/off functionality is toggled, and so also when the plugin is disabled/unloaded by the platform.
      // It doesn't matter if we explicitly remove all listeners before disposing onOffDisposable, as that will remove
      // the per-editor disposable from the disposer tree.
      val perEditorDisposable = Disposer.newDisposable(VimPlugin.getInstance().onOffDisposable)
      editor.putUserData(editorListenersDisposableKey, perEditorDisposable)

      Disposer.register(perEditorDisposable) {
        if (VimListenerTestObject.enabled) {
          VimListenerTestObject.disposedCounter += 1
        }
      }

      // This listener and several below add a reference to the editor to the disposer tree
      editor.contentComponent.addKeyListener(perEditorDisposable, VimKeyListener)

      // Initialise the local options. We MUST do this before anything has the chance to query options
      val vimEditor = editor.vim
      VimPlugin.getOptionGroup().initialiseLocalOptions(vimEditor, openingEditor, scenario)

      startBackendUndoSteps(editor)

      val eventFacade = EventFacade.getInstance()
      eventFacade.addEditorMouseListener(editor, EditorMouseHandler, perEditorDisposable)
      eventFacade.addEditorMouseMotionListener(editor, EditorMouseHandler, perEditorDisposable)
      eventFacade.addEditorSelectionListener(editor, EditorSelectionHandler, perEditorDisposable)
      eventFacade.addComponentMouseListener(editor.contentComponent, ComponentMouseListener, perEditorDisposable)
      eventFacade.addCaretListener(editor, EditorCaretHandler, perEditorDisposable)

      // Search highlights only cover the part of the document that is on screen, so they have to follow it. Scrolling
      // and resizing both arrive as a visible area change; collapsing a fold does not, unless it happens to move the
      // scrollbar, but it does change which offsets are under those pixels
      val searchHighlightsViewportHandler = SearchHighlightsViewportHandler(editor, perEditorDisposable)
      eventFacade.addVisibleAreaListener(editor, searchHighlightsViewportHandler, perEditorDisposable)
      eventFacade.addFoldingListener(editor, searchHighlightsViewportHandler, perEditorDisposable)

      // 'ideascrollcursor': the caret follows the text when the user scrolls with the mouse wheel or the scrollbar
      val scrollCursorHandler = ScrollCursorHandler(editor)
      eventFacade.addVisibleAreaListener(editor, scrollCursorHandler, perEditorDisposable)
      eventFacade.addComponentMouseWheelListener(
        (editor as EditorEx).scrollPane,
        scrollCursorHandler,
        perEditorDisposable,
      )

      injector.editorGroup.editorCreated(IjVimEditor(editor))
      VimPlugin.getChange().editorCreated(IjVimEditor(editor), perEditorDisposable)
      CommentsOptionInitializer.initializeForEditor(editor)

      (editor as EditorEx).addFocusListener(VimFocusListener, perEditorDisposable)

      injector.listenersNotifier.notifyEditorCreated(vimEditor)

      // Colour control-character tokens (^M, ^[, …) in the control-chars editor, once the editor exists.
      if (editor.virtualFile?.getUserData(CmdwinKeys.KIND) == VirtualBufferKind.ControlCharsEditor) {
        ControlCharsEditorHighlighter.install(editor)
      }

      Disposer.register(perEditorDisposable) {
        ApplicationManager.getApplication().invokeLater {
          val editorGroup = ApplicationManager.getApplication().getServiceIfCreated(VimEditorGroup::class.java)
          editorGroup?.editorDeinit(editor.vim)
        }
      }
    }

    /**
     * Returns false if the editor was never initialised. Whether IdeaVim supports an editor can change during its
     * lifetime ('ideavimsupport', 'ideaeditor', being moved into a dialog), so callers can't rely on [vimDisabled]
     * to tell whether [add] was called.
     */
    fun remove(editor: Editor): Boolean {
      val editorDisposable = editor.removeUserData(editorListenersDisposableKey) ?: return false
      Disposer.dispose(editorDisposable)
      return true
    }
  }

  /**
   * Notifies other IdeaVim components of focus gain/loss, e.g. the mode widget. This will be called with non-local Code
   * With Me editors.
   */
  private object VimFocusListener : FocusChangeListener {
    override fun focusGained(editor: Editor) {
      if (editor.isDisposed) return
      if (vimDisabled(editor)) return
      injector.listenersNotifier.notifyEditorFocusGained(editor.vim)
    }

    override fun focusLost(editor: Editor) {
      if (editor.isDisposed) return
      if (vimDisabled(editor)) return
      injector.listenersNotifier.notifyEditorFocusLost(editor.vim)
    }
  }

  /**
   * Notifies other IdeaVim components of document changes. This will be called for all documents, even those only
   * open in non-local Code With Me guest editors, which we still want to process (e.g. to update marks when a guest
   * edits a file. Updating search highlights will be a no-op if there are no open local editors)
   */
  class VimDocumentListener : DocumentListener {
    override fun beforeDocumentChange(event: DocumentEvent) {
      MarkUpdater.beforeDocumentChange(event)
      snapshotChangedLine(event)
      IjVimSearchGroup.DocumentSearchListener.INSTANCE.beforeDocumentChange(event)
      IjVimRedrawService.RedrawListener.beforeDocumentChange(event)
    }

    override fun documentChanged(event: DocumentEvent) {
      MarkUpdater.documentChanged(event)
      IjVimSearchGroup.DocumentSearchListener.INSTANCE.documentChanged(event)
      IjVimRedrawService.RedrawListener.documentChanged(event)
    }

    override fun bulkUpdateFinished(document: Document) {
      IjVimSearchGroup.DocumentSearchListener.INSTANCE.bulkUpdateFinished(document)
    }

    /**
     * Saves the pristine line for the "U" command before it is changed. We only work out which line
     * is about to change here; the snapshot itself is owned by [injector.lineChange]. Only single-line
     * changes are tracked, mirroring Vim's `u_save` (which calls `u_saveline` only for a 1-line range).
     */
    private fun snapshotChangedLine(event: DocumentEvent) {
      if (VimPlugin.isNotEnabled()) return
      val doc = event.document
      val startLine = doc.getLineNumber(event.offset)
      val endLine = doc.getLineNumber(event.offset + event.oldLength)
      if (startLine != endLine || event.newFragment.contains('\n')) return
      val editor = EditorFactory.getInstance().getEditors(doc).firstOrNull()?.let { IjVimEditor(it) } ?: return
      injector.lineChange.snapshotLine(startLine, editor)
    }
  }

  object VimLastSelectedEditorTracker {
    // This stores a weak reference to an editor against a weak reference to a project, which means there is nothing
    // keeping the project or editor from being garbage collected at any time. Stale keys are automatically expunged
    // whenever the map is used.
    private val selectedEditors = WeakHashMap<Project, WeakReference<Editor>>()

    fun getLastSelectedEditor(project: Project): Editor? = selectedEditors[project]?.get()

    internal fun setLastSelectedEditor(fileEditor: FileEditor?) {
      (fileEditor as? TextEditor)?.editor?.let { editor ->
        editor.project?.let { project -> selectedEditors[project] = WeakReference(editor) }
      }
    }

    @TestOnly
    fun resetLastSelectedEditor(project: Project) {
      selectedEditors.remove(project)
    }
  }

  /**
   * Called when the selected file editor changes. In other words, when the user selects a new tab. Used to remember the
   * last selected file, update search highlights in the new tab, etc. This will be called with non-local Code With Me
   * guest editors.
   */
  class VimFileEditorManagerListener : FileEditorManagerListener {
    override fun selectionChanged(event: FileEditorManagerEvent) {
      // We can't rely on being passed a non-null editor, so check for Code With Me scenarios explicitly
      if (VimPlugin.isNotEnabled() || !ClientId.isCurrentlyUnderLocalId) return

      if (!isVirtualBuffer(event.oldFile) && !isVirtualBuffer(event.newFile)) {
        // Vim order: BufLeave → WinLeave → WinEnter → BufEnter
        // Buf events only fire when the buffer (file) actually changes
        val bufferChanged = event.oldFile?.path != event.newFile?.path
        if (bufferChanged) {
          injector.autoCmd.handleEvent(AutoCmdEvent.BufLeave, event.oldFile?.path)
        }
        injector.autoCmd.handleEvent(AutoCmdEvent.WinLeave, event.oldFile?.path)
        injector.autoCmd.handleEvent(AutoCmdEvent.WinEnter, event.newFile?.path)
        if (bufferChanged) {
          injector.autoCmd.handleEvent(AutoCmdEvent.BufEnter, event.newFile?.path)
        }
      }

      MotionGroup.fileEditorManagerSelectionChangedCallback(event)
      FileGroupHelper.fileEditorManagerSelectionChangedCallback(event)
      VimPlugin.getSearch().fileEditorManagerSelectionChangedCallback(event)
      IjVimRedrawService.fileEditorManagerSelectionChangedCallback(event)
      VimLastSelectedEditorTracker.setLastSelectedEditor(event.newEditor)
    }
  }

  /**
   * Listen to editor creation events in order to initialise IdeaVim compatible editors. This listener is called for all
   * editors, including non-local hidden Code With Me editors.
   */
  private object VimEditorFactoryListener : EditorFactoryListener, FileOpenedSyncListener {
    private data class OpeningEditor(
      val editor: Editor,
      val owningEditorWindow: EditorWindow?,
      val isPreview: Boolean,
      val canBeReused: Boolean,
    )

    private val openingEditorKey: Key<OpeningEditor> = Key("IdeaVim::OpeningEditor")

    private const val PYTHON_EXTENSION = "py"

    override fun editorCreated(event: EditorFactoryEvent) {
      if (vimDisabled(event.editor)) {
        scheduleDeferredInitialisation(event.editor)
        return
      }

      // This callback is called when an editor is created, but we cannot completely rely on it to initialise options.
      // We can find the currently selected editor, which we can use as the opening editor, and we're given the new
      // editor, but we don't know enough about it - this function is called before the new editor is added to an
      // EditorComposite and before that is added to an EditorWindow's tabbed container and finally an EditorsSplitter.
      // If it's a main file editor, the `FileOpenedSyncListener.fileOpenedSync` callback will allow us to find out, but
      // by that point, the opening editor might have been closed (i.e. if it's a preview tab or if the user has
      // selected to reuse unmodified tabs). If it's not a main editor, or backed by a real file, then that callback
      // isn't called, so we need to initialise early.
      val openingEditor = getOpeningEditor(event.editor)

      if (event.editor.virtualFile == null || event.editor.editorKind != EditorKind.MAIN_EDITOR || openingEditor == null || EditorHelper.isCommandHistoryWindow(
          event.editor
        )
      ) {
        // Preview and reused tabs are handled below
        initialiseFromOpeningEditor(event.editor, openingEditor)
      } else {
        // We've got a virtual file, so FileOpenedSyncListener will be called. Save data
        val project = openingEditor.project ?: return
        val virtualFile = openingEditor.virtualFile ?: return
        val manager = FileEditorManager.getInstance(project)

        // If the opening tab is a preview tab, and the new editor is in the same split, the preview tab will be
        // replaced, and we should use EDIT. If the new editor is in a different split, then it would be NEW
        val isPreview = manager.getComposite(virtualFile)?.isPreview ?: false

        // If the user has enabled "Open declaration source in the same tab", the opening editor will be replaced as
        // long as it's not pinned, and it's not modified, and we're in the same split
        val canBeReused = UISettings.getInstance().reuseNotModifiedTabs &&
          (manager.getComposite(virtualFile) as? EditorComposite)?.let { composite ->
            !composite.isPinned && !composite.isModified
          } ?: false

        // Keep a track of the owner of the opening editor, so we can compare later, potentially after the opening
        // editor has been closed. This is nullable, but should always have a value
        val owningEditorWindow = EditorHelper.getOwningEditorWindow(openingEditor)

        event.editor.putUserData(
          openingEditorKey,
          OpeningEditor(openingEditor, owningEditorWindow, isPreview, canBeReused)
        )
      }

      injector.listenersNotifier.notifyMarksChanges(null)
    }

    private fun initialiseFromOpeningEditor(editor: Editor, openingEditor: Editor?) {
      // If we don't have an opening editor, use the fallback window. If it's the first time, use the FALLBACK scenario
      // and make a full copy to get everything set in `~/.ideavimrc`. If it's not, then use EDIT, as if we still had a
      // current window and we are just replacing the buffer. If we do have an opening window, it's NEW.
      val scenario = when {
        openingEditor == null && !firstEditorInitialised -> LocalOptionInitialisationScenario.FALLBACK
        openingEditor == null -> LocalOptionInitialisationScenario.EDIT
        else -> LocalOptionInitialisationScenario.NEW
      }
      SlowOperations.knownIssue("VIM-3648").use {
        EditorListeners.add(editor, openingEditor?.vim ?: injector.fallbackWindow, scenario)
      }
      firstEditorInitialised = true
    }

    /**
     * Retries initialisation for editors that can only be recognised as supported after they've been created.
     *
     * Consoles mark themselves only after creating their editor: `PythonConsoleView` sets `PYDEV_CONSOLE_KEY` on the
     * virtual file after `LanguageConsoleImpl`'s constructor has created the input editor, and
     * `ConsoleViewImpl.createConsoleEditor` sets `CONSOLE_VIEW_IN_EDITOR_VIEW` after `EditorFactory.createViewer` - the
     * very call that triggers [editorCreated]. Both are fully constructed within a single EDT runnable, so re-checking
     * in `invokeLater` sees the markers. Anything still unsupported on the second look is dropped, as before.
     */
    private fun scheduleDeferredInitialisation(editor: Editor) {
      if (editor.isDisposed) return
      if (!mayBecomeSupported(editor)) return

      // Capture the opening editor now rather than in the callback - by then the selected editor might have changed
      val openingEditor = getOpeningEditor(editor)

      ApplicationManager.getApplication().invokeLater {
        if (editor.isDisposed || vimDisabled(editor)) return@invokeLater
        initialiseFromOpeningEditor(editor, openingEditor?.takeUnless { it.isDisposed })
      }
    }

    /**
     * Keeps [scheduleDeferredInitialisation] from queueing work for every unsupported editor. Consoles have no virtual
     * file to recognise them by at creation time, so [EditorKind.CONSOLE] is all we have to go on here.
     */
    private fun mayBecomeSupported(editor: Editor): Boolean {
      if (editor.editorKind == EditorKind.CONSOLE) return true
      val file = EditorHelper.getVirtualFile(editor) ?: return false
      return file is LightVirtualFile && file.extension == PYTHON_EXTENSION
    }

    override fun editorReleased(event: EditorFactoryEvent) {
      if (vimDisabled(event.editor)) return
      val vimEditor = event.editor.vim
      val isCmdwin = EditorHelper.isCommandHistoryWindow(event.editor)
      if (!EditorListeners.remove(event.editor)) return
      injector.listenersNotifier.notifyEditorReleased(vimEditor)
      injector.markService.editorReleased(vimEditor)
      if (isCmdwin) {
        // Cmdwin is a synthetic buffer: no autocmd BufLeave and no fallback-window option capture.
        return
      }
      // As above, for the other virtual buffers - the substitute preview and the control-chars editor. Unlike the
      // cmdwin, only the event is skipped: the fallback-window option capture below still has to run.
      if (!isVirtualBuffer(event.editor.virtualFile)) {
        injector.autoCmd.handleEvent(AutoCmdEvent.BufLeave, event.editor.virtualFile?.path)
      }

      // This ticket will have a different stack trace, but it's the same problem. Originally, we tracked the last
      // editor closing based on file selection (closing an editor would select the next editor - so a null selection
      // was taken to mean that there were no more editors to select). This assumption broke in 242, so it's changed to
      // check when the editor is released.
      // However, the actions taken when the last editor closes can still be expensive/slow because we copy options, and
      // some options are backed by PSI options. E.g. 'textwidth' is mapped to
      // CodeStyle.getSettings(ijEditor).isWrapOnTyping(language)), and getting the document's PSI language is a slow
      // operation. This underlying issue still needs to be addressed, even though the method has moved
      SlowOperations.knownIssue("VIM-3658").use {
        OptionGroup.editorReleased(event.editor)
      }
    }

    override fun fileOpenedSync(
      source: FileEditorManager,
      file: VirtualFile,
      editorsWithProviders: List<FileEditorWithProvider>,
    ) {
      // This callback is called once all editors are created for a file being opened. The EditorComposite has been
      // created (and the list of editors and providers is passed here) and added to an EditorWindow tab, inside a
      // splitter. We now know where the new editor is located, and we have stored the details of the opening editor
      // (which might no longer be open). It is still safe to use the editor itself because we're still synchronous to
      // where it's been removed, and we only need its user data, but make sure not to hold on to it and leak it
      // Note that the default scenario is NEW, because IdeaVim does not currently implement `:edit {file}` correctly.
      // It does not edit in place, in the current window, but opens a new window, so behaves like `:new {file}`. At
      // some point we should implement `:edit` like we do preview tabs, or reusing tabs, by opening a new editor and
      // closing the old one. We could identify this by adding user data to the virtual file in EditFileCommand, or
      // possibly by temporarily enabling the "reuse unmodified tabs" setting. We would also need to handle if the
      // editor is modified
      editorsWithProviders.forEach {
        (it.fileEditor as? TextEditor)?.editor?.let { editor ->
          if (vimDisabled(editor)) return@let

          // Protect against double initialisation, in case the editor was already initialised in editorCreated
          if (editor.vimInitialised) return@let

          val openingEditor = editor.removeUserData(openingEditorKey)
          val owningEditorWindow = EditorHelper.getOwningEditorWindow(editor)
          val isInSameSplit = owningEditorWindow == openingEditor?.owningEditorWindow

          // Sometimes the platform will not reuse a tab when you expect it to, e.g. when reuse tabs is enabled and
          // navigating to derived class. We'll confirm our heuristics by checking to see if the editor is still around
          val openingEditorIsClosed = editor.project?.let { p ->
            FileEditorManagerEx.getInstanceEx(p).allEditors.filterIsInstance<TextEditor>().all { textEditor ->
              textEditor.editor != openingEditor?.editor
            }
          } ?: false

          // Use fallback if there's no editor, but only once. Next time round, use the fallback window, but treat it as
          // the EDIT scenario as though we hadn't closed the last window (Vim never does)
          val scenario = when {
            openingEditor == null -> if (!firstEditorInitialised) LocalOptionInitialisationScenario.FALLBACK else LocalOptionInitialisationScenario.EDIT
            editor.document == openingEditor.editor.document -> LocalOptionInitialisationScenario.SPLIT
            (openingEditor.canBeReused || openingEditor.isPreview) && isInSameSplit && openingEditorIsClosed -> LocalOptionInitialisationScenario.EDIT
            else -> LocalOptionInitialisationScenario.NEW
          }
          // Vim copies the jump list into any window created by a split, whichever buffer ends up in the new window -
          // `:vsplit {file}`, `:vnew` and "Open in Right Split" included. The SPLIT scenario above is narrower than
          // that: it only covers a new window showing the *same* document, so it cannot be the condition here
          if (!isInSameSplit && openingEditor != null && injector.globalOptions().ideawindowjumps) {
            injector.jumpService.inheritJumps(openingEditor.editor.vim.jumpListId, editor.vim.jumpListId)
          }
          EditorListeners.add(editor, openingEditor?.editor?.vim ?: injector.fallbackWindow, scenario)
          firstEditorInitialised = true

          fireBufferLoadedEvents(editor)
        }
      }
      injector.listenersNotifier.notifyMarksChanges(null)
    }
  }


  /**
   * Callback for when an editor's text selection changes. Only registered for editors that we're interested in (so only
   * local editors). Fixes incorrect mouse selection at end of line, and synchronises selections across other editors.
   */
  private object EditorSelectionHandler : SelectionListener {
    /**
     * This event is executed for each caret using [com.intellij.openapi.editor.CaretModel.runForEachCaret]
     */
    override fun selectionChanged(selectionEvent: SelectionEvent) {
      VimVisualTimer.drop()
      val editor = selectionEvent.editor

      logger.trace { "Selection changed" }
      logger.trace { ExceptionUtil.currentStackTrace() }

      // TODO: It is very confusing that this logic is split between EditorSelectionHandler and EditorMouseHandler
      if (MouseEventsDataHolder.dragEventCount < MouseEventsDataHolder.allowedSkippedDragEvents) {
        includeCharacterAtDragStart(editor, selectionEvent.newRange)
      }

      if (SelectionVimListenerSuppressor.isNotLocked && !MouseEventsDataHolder.mouseDragging) {
        logger.debug("Adjust non vim selection change")
        IdeaSelectionControl.controlNonVimSelectionChange(editor)
      }
    }

    /**
     * The platform anchors a drag selection between characters, so a drag that starts past the end of a line, or at
     * the start of the next one, leaves out the character the drag started on. Moves the anchor to take it in.
     */
    private fun includeCharacterAtDragStart(editor: Editor, selection: TextRange) {
      val vimEditor = IjVimEditor(editor)
      val caret = editor.caretModel.currentCaret
      val caretOffset = ApplicationManager.getApplication().runReadAction<Int> { caret.offset }
      val lineStart = vimEditor.getLineStartForOffset(caretOffset)
      val lineEnd = vimEditor.getLineEndForOffset(caretOffset)
      if (lineStart == lineEnd || selection.startOffset != caretOffset) return

      val draggedUpFromStartOfNextLine = selection.endOffset == lineEnd + 1
      val draggedLeftFromPastLineEnd =
        ComponentMouseListener.cutOffEnd && selection.isEmpty && caretOffset == lineEnd - 1

      when {
        draggedUpFromStartOfNextLine -> caret.setSelection(vimEditor.coerceOffset(selection.endOffset + 1), caretOffset)
        draggedLeftFromPastLineEnd -> caret.setSelection(lineEnd, caretOffset)
      }
    }
  }

  /**
   * Listener for mouse events registered with editors that we are interested (so only local editors). Responsible for:
   * * Hiding ex entry and output panels when clicking inside editor area (but not when right-clicking)
   * * Removing secondary carets on mouse click (such as visual block selection)
   * * Exiting visual or select mode on mouse click
   * * Resets the dragEventCount on mouse press + release
   * * Fix up Vim selected mode on mouse release, after dragging
   * * Force bar cursor while dragging, which looks better because IntelliJ selects a character once selection has got
   *   over halfway through the char, while Vim selects when it enters the character bounding box
   *
   * @see ComponentMouseListener
   */
  // TODO: Can we merge this with ComponentMouseListener to fully handle all mouse actions in one place?
  private object EditorMouseHandler : EditorMouseListener, EditorMouseMotionListener {
    private var cutOffFixed = false

    override fun mouseDragged(e: EditorMouseEvent) {
      val editor = e.editor
      if (editor.isIdeaVimDisabledHere) return

      if (ModelessSelection.isGestureInProgress(editor)) {
        // We consumed the press, so the platform ignores the drag - make the modeless selection ourselves. Note that we
        // deliberately don't touch the drag bookkeeping: leaving dragEventCount alone keeps the end-of-line correction
        // in EditorSelectionHandler away from a selection that isn't Vim's
        ModelessSelection.extendSelection(editor, e.offset)
        e.consume()
        return
      }

      VisualShiftClick.forget()
      val caret = editor.caretModel.primaryCaret

      clearFirstSelectionEvents(e)

      if (MouseEventsDataHolder.mouseDragging && caret.hasSelection()) {
        /**
         * We force the bar caret while dragging because it matches IntelliJ's selection model better.
         * * Vim's drag selection is based on character bounding boxes. When 'selection' is set to "inclusive" (the
         *   default), Vim selects a character when the mouse cursor drags the text caret into its bounding box (LTR).
         *   The character at the text caret is selected and the block caret is drawn to cover the character (the bar
         *   caret would be between the selection and the last character of the selection, which is weird). See "v" in
         *   'guicursor'. When 'selection' is "exclusive", Vim will select a character when the mouse cursor drags the
         *   text caret out of its bounding box. The character at the text caret is not selected and the bar caret is
         *   drawn at the start of this character to make it more obvious that it is unselected. See "ve" in
         *   'guicursor'.
         * * IntelliJ's selection is based on character mid-points. E.g. the caret is moved to the start of offset 2
         *   when the second half of offset 1 is clicked, and a character is selected when the mouse is moved from the
         *   first half to the second half. This means:
         *   1) While dragging, the selection is always exclusive - the character at the text caret is not selected. We
         *   convert to an inclusive selection when the mouse is released, by moving back one character. It makes
         *   sense to match Vim's bar caret here.
         *   2) An exclusive selection should trail behind the mouse cursor, but IntelliJ doesn't, because the selection
         *   boundaries are mid-points - the text caret can be in front of/to the right of the mouse cursor (LTR).
         *   Using a block caret would push the block further out passed the selection and the mouse cursor, and
         *   feels wrong. The bar caret is a better user experience.
         *   RTL probably introduces other fun issues
         * We can implement inclusive/exclusive 'selection' with normal text movement, but unless we can change the way
         * selection works while dragging, I don't think we can match Vim's selection behaviour exactly.
         */
        caret.forceBarCursor()

        if (!cutOffFixed && ComponentMouseListener.cutOffEnd) {
          cutOffFixed = true
          SelectionVimListenerSuppressor.lock {
            if (caret.selectionEnd == e.editor.document.getLineEndOffset(caret.logicalPosition.line) - 1 &&
              caret.leadSelectionOffset == caret.selectionEnd
            ) {
              // A small but important customization. Because IdeaVim doesn't allow to put the caret on the line end,
              //   the selection can omit the last character if the selection was started in the middle on the
              //   last character in line and has a negative direction.
              caret.setSelection(caret.selectionStart, caret.selectionEnd + 1)
            }
            // This is the same correction, but for the newer versions of the IDE: 213+
            if (caret.selectionEnd == e.editor.document.getLineEndOffset(caret.logicalPosition.line) &&
              caret.selectionEnd == caret.selectionStart + 1
            ) {
              caret.setSelection(caret.selectionEnd, caret.selectionEnd)
            }
          }
        }
      }
      MouseEventsDataHolder.dragEventCount -= 1
    }

    /**
     * When user places the caret, sometimes they perform a small drag. This doesn't affect clear IJ, but with IdeaVim
     * it may introduce unwanted selection. Here we remove any selection if "dragging" happens for less than 3 events.
     * This is because the first click moves the caret passed the end of the line, is then received in
     * [ComponentMouseListener] and the caret is moved back to the start of the last character of the line. If there is
     * a drag, this translates to a selection of the last character. In this case, remove the selection.
     * We force the bar caret simply because it looks better - the block caret is dragged to the end, becomes a less
     * intrusive bar caret and snaps back to the last character (and block caret) when the mouse is released.
     * TODO: Vim supports selection of the character after the end of line
     * (Both with mouse and with v$. IdeaVim treats v$ as an exclusive selection)
     */
    private fun clearFirstSelectionEvents(e: EditorMouseEvent) {
      if (MouseEventsDataHolder.dragEventCount > 0) {
        logger.debug("Mouse dragging")
        VimVisualTimer.swingTimer?.stop()
        MouseEventsDataHolder.mouseDragging = true

        val caret = e.editor.caretModel.primaryCaret
        if (onLineEnd(caret)) {
          SelectionVimListenerSuppressor.lock {
            caret.removeSelection()
            caret.forceBarCursor()
          }
        }
      }
    }

    private fun onLineEnd(caret: Caret): Boolean {
      val editor = caret.editor
      val lineEnd = IjVimEditor(editor).getLineEndForOffset(caret.offset)
      val lineStart = IjVimEditor(editor).getLineStartForOffset(caret.offset)
      return caret.offset == lineEnd && lineEnd != lineStart && caret.offset - 1 == caret.selectionStart && caret.offset == caret.selectionEnd
    }

    override fun mousePressed(event: EditorMouseEvent) {
      if (event.editor.isIdeaVimDisabledHere) return

      // Unconditional bookkeeping first - it is not 'mouse'-dependent, and leaving it out of any early return is what
      // keeps a stale mouseDragging from disabling IdeaSelectionControl for the rest of the session
      MouseEventsDataHolder.dragEventCount = MouseEventsDataHolder.allowedSkippedDragEvents
      MouseEventsDataHolder.mouseDragging = false

      if (!ModelessSelection.isMouseEnabled(event.editor) && ModelessSelection.appliesTo(event)) {
        // Vim doesn't use the mouse in this mode, so the caret must not move. Consuming the press is the only way to
        // stop the platform from placing it, which also means we make any selection ourselves. See [ModelessSelection]
        ModelessSelection.beginGesture(event.editor, event.offset)
        event.consume()
      } else {
        ModelessSelection.endGesture(event.editor)
      }

      if (VimPasteFromX11Handler.shouldKeepCaretOnPress(event)) {
        event.consume()
      }

      VisualShiftClick.rememberArea(event)
    }

    /**
     * This method may not be called
     * Known cases:
     * - Click-hold and close editor (ctrl-w)
     * - Click-hold and switch editor (ctrl-tab)
     */
    override fun mouseReleased(event: EditorMouseEvent) {
      if (event.editor.isIdeaVimDisabledHere) return

      if (ModelessSelection.isGestureInProgress(event.editor)) {
        // Everything below is for turning a mouse selection into a Vim one, which is exactly what must not happen here.
        // The modeless selection stays until a command is typed or the next gesture starts.
        //
        // Consume the release as well, or the platform's processMouseReleased can drop our selection: it ends with a
        // `removeSelection()` guarded by `myKeepSelectionOnMousePress` and `myDragStarted`, and because we consumed the
        // press, neither of those was recomputed for this gesture. Not for a popup trigger though - on Windows that is
        // the release, and consuming it would swallow the context menu
        if (!event.mouseEvent.isPopupTrigger) {
          event.consume()
        }
        MouseEventsDataHolder.dragEventCount = MouseEventsDataHolder.allowedSkippedDragEvents
        MouseEventsDataHolder.mouseDragging = false
        cutOffFixed = false
        ModelessSelection.endGesture(event.editor)
        return
      }

      if (VisualShiftClick.finishClick()) {
        MouseEventsDataHolder.dragEventCount = MouseEventsDataHolder.allowedSkippedDragEvents
        MouseEventsDataHolder.mouseDragging = false
        return
      }

      clearFirstSelectionEvents(event)
      MouseEventsDataHolder.dragEventCount = MouseEventsDataHolder.allowedSkippedDragEvents
      if (MouseEventsDataHolder.mouseDragging) {
        logger.debug("Release mouse after dragging")
        val editor = event.editor
        SelectionVimListenerSuppressor.lock {
          val predictedMode = injector.application
            .runReadAction { IdeaSelectionControl.predictMode(editor, SelectionSource.MOUSE) }
          IdeaSelectionControl.controlNonVimSelectionChange(editor, SelectionSource.MOUSE)
          // TODO: This should only be for 'selection'=inclusive
          moveCaretOneCharLeftFromSelectionEnd(editor, predictedMode)

          // Reset caret after forceBarShape while dragging
          editor.updateCaretsVisualAttributes()
        }

        MouseEventsDataHolder.mouseDragging = false
        cutOffFixed = false
      }
    }

    override fun mouseClicked(event: EditorMouseEvent) {
      if (event.editor.isIdeaVimDisabledHere) return
      logger.debug("Mouse clicked")

      if (event.area == EditorMouseEventArea.EDITING_AREA) {
        val editor = event.editor
        injector.commandLine.getActiveCommandLine()?.close(refocusOwningEditor = true, resetCaret = false)
        injector.modalInput.getCurrentModalInput()?.deactivate(refocusOwningEditor = true, resetCaret = false)

        injector.outputPanel.getCurrentOutputPanel()?.close()

        val caretModel = editor.caretModel
        if (editor.vim.mode.selectionType != null) {
          caretModel.removeSecondaryCarets()
        }

        // Removing selection on just clicking.
        //
        // Actually, this event should not be fired on right click (when the menu appears), but since 202 it happens
        //   sometimes. To prevent unwanted selection removing, an assertion for isRightClick was added.
        // See:
        //   https://youtrack.jetbrains.com/issue/IDEA-277716
        //   https://youtrack.jetbrains.com/issue/VIM-2368
        if (event.mouseEvent.clickCount == 1 && !SwingUtilities.isRightMouseButton(event.mouseEvent)) {
          val hasSelection = ApplicationManager.getApplication().runReadAction<Boolean> {
            editor.selectionModel.hasSelection(true)
          }
          if (!hasSelection) {
            if (editor.inVisualMode) {
              editor.vim.exitVisualMode()
            } else if (editor.vim.inSelectMode) {
              editor.vim.exitSelectMode(false)
              KeyHandler.getInstance().reset(editor.vim)
            }
          }
        }
      } else if (event.area != EditorMouseEventArea.ANNOTATIONS_AREA &&
        event.area != EditorMouseEventArea.FOLDING_OUTLINE_AREA &&
        event.mouseEvent.button != MouseEvent.BUTTON3
      ) {
        injector.commandLine.getActiveCommandLine()?.close(refocusOwningEditor = true, resetCaret = false)
        injector.modalInput.getCurrentModalInput()?.deactivate(refocusOwningEditor = true, resetCaret = false)

        injector.outputPanel.getCurrentOutputPanel()?.close()
      }
    }
  }

  /**
   * A mouse listener registered to the editor component for editors that we are interested in (so only local editors).
   * Fixes some issues with mouse selection, namely:
   * * Clicking at the end of the line will place the caret on the last character rather than after it
   * * Double-clicking a word will place the caret on the last character rather than after it
   *
   * @see EditorMouseHandler
   */
  // TODO: Can we merge this with ComponentMouseListener to fully handle all mouse actions in one place?
  private object ComponentMouseListener : MouseAdapter() {

    var cutOffEnd = false

    override fun mousePressed(e: MouseEvent?) {
      val editor = (e?.component as? EditorComponentImpl)?.editor ?: return
      if (editor.isIdeaVimDisabledHere) return
      // AWT delivers consumed events to component listeners too, but everything below fixes up what the platform's own
      // press handling did - and that was skipped for a consumed press
      if (e.isConsumed) return
      val predictedMode = injector.application.runReadAction {
        IdeaSelectionControl.predictMode(editor, SelectionSource.MOUSE)
      }
      when (e.clickCount) {
        1 -> {
          // If you click after the line, the caret is placed by IJ after the last symbol.
          // This is not allowed in some vim modes, so we move the caret over the last symbol.
          if (!editor.vim.allowsCaretAtLineEnd(predictedMode)) {
            @Suppress("ideavimRunForEachCaret")
            editor.caretModel.runForEachCaret { caret ->
              val lineEnd = IjVimEditor(editor).getLineEndForOffset(caret.offset)
              val lineStart = IjVimEditor(editor).getLineStartForOffset(caret.offset)
              cutOffEnd = if (caret.offset == lineEnd && lineEnd != lineStart) {
                caret.moveToInlayAwareOffset(caret.offset - 1)
                true
              } else {
                false
              }
            }
          } else {
            cutOffEnd = false
          }
          VimPasteFromX11Handler.rememberPress(editor, e, cutOffEnd)
          VisualShiftClick.reanchor(editor)
        }
        // Double-clicking a word in IntelliJ will select the word and locate the caret at the end of the selection,
        // on the following character. When using a bar caret, this is drawn as between the end of selection and the
        // following char. With a block caret, this draws the caret "over" the following character.
        // In Vim, when 'selection' is "inclusive" (default), double clicking a word will select the last character of
        // the word and leave the caret on the last character, drawn as a block caret. We move one character left to
        // match this behaviour.
        // When 'selection' is exclusive, the caret is placed *after* the end of the word, and is drawn using the 've'
        // option of 'guicursor' - as a bar, so it appears to be in between the end of the word and the start of the
        // following character.
        // TODO: Modify this to support 'selection' set to "exclusive"
        2 -> moveCaretOneCharLeftFromSelectionEnd(editor, predictedMode)
      }
    }
  }

  /**
   * Keeps the viewport-scoped search highlights in step with what the editor is actually showing.
   *
   * Both events are per editor and both arrive on the EDT, which is what reading the visible area and writing to the
   * markup model need.
   */
  private class SearchHighlightsViewportHandler(
    private val editor: Editor,
    parentDisposable: Disposable,
  ) : VisibleAreaListener, FoldingListener {

    private val alarm = Alarm(Alarm.ThreadToUse.SWING_THREAD, parentDisposable)

    override fun visibleAreaChanged(event: VisibleAreaEvent) {
      // The viewport fires this for horizontal scrolling too, which doesn't change which lines are on screen.
      // Width is part of the test because with soft wrap it does: a narrower editor wraps more, so fewer buffer
      // lines fit on screen
      val old = event.oldRectangle
      val new = event.newRectangle
      if (old != null && old.y == new.y && old.height == new.height && old.width == new.width) return
      scheduleRefresh()
    }

    override fun onFoldProcessingEnd() {
      scheduleRefresh()
    }

    /**
     * VisibleAreaEvent comes straight from the viewport's own Swing ChangeListener, synchronously on the EDT - once
     * per frame of an animated scroll, once per trackpad tick. Rebuilding the highlights inside that dispatch is
     * what makes the scrollbar stick, so the work is coalesced instead. This is what the platform does for its own
     * viewport-driven work in EditorMarkupModelImpl.
     *
     * The delay costs nothing visible: the highlights already extend a screen beyond the viewport, so you would have
     * to scroll further than that within the delay to see unhighlighted text.
     */
    private fun scheduleRefresh() {
      if (injector.application.isUnitTest()) {
        // Tests assert the markup model directly after typing, and an alarm firing afterwards would be a race
        editor.vimSearchHighlights.refreshForViewport()
        return
      }
      alarm.cancelAllRequests()
      alarm.addRequest({
        if (!editor.isDisposed) editor.vimSearchHighlights.refreshForViewport()
      }, COALESCE_DELAY_MS)
    }

    private companion object {
      private const val COALESCE_DELAY_MS = 50
    }
  }

  /**
   * Moves the caret along with the text when the user scrolls with the mouse wheel or drags a scrollbar, so it never
   * leaves the screen, like Vim does. Only active when 'ideascrollcursor' is set.
   *
   * The caret only follows scrolling started by the user. IntelliJ and IdeaVim also scroll programmatically to show
   * the caret after a jump, a search, etc. and those scrolls must leave the caret where it was put, even if that is
   * inside the 'scrolloff' margin.
   *
   * A wheel notch can be animated (smooth scrolling) or arrive as a burst of precise trackpad events, so the visible
   * area keeps changing for a short while after the wheel event. The scroll pane's own wheel listener might also run
   * before ours and scroll synchronously, so the caret is moved both on the wheel event itself and on every visible
   * area change shortly after it.
   */
  private class ScrollCursorHandler(private val editor: Editor) : VisibleAreaListener, MouseWheelListener {
    private var lastWheelTime = 0L

    override fun mouseWheelMoved(e: MouseWheelEvent) {
      // Ctrl/Cmd+wheel changes the font size instead of scrolling
      if (e.isControlDown || e.isMetaDown) return
      lastWheelTime = System.currentTimeMillis()
      followScroll()
    }

    override fun visibleAreaChanged(event: VisibleAreaEvent) {
      if (isScrollBarDragged() || System.currentTimeMillis() - lastWheelTime <= WHEEL_SCROLL_TIMEOUT_MS) {
        followScroll()
      }
    }

    private fun isScrollBarDragged(): Boolean {
      val scrollPane = (editor as EditorEx).scrollPane
      return scrollPane.verticalScrollBar.valueIsAdjusting || scrollPane.horizontalScrollBar.valueIsAdjusting
    }

    private fun followScroll() {
      if (editor.isDisposed || editor.isIdeaVimDisabledHere) return
      if (!injector.globalIjOptions().ideascrollcursor) return

      // Vim has a single cursor, and moving only the primary caret would be surprising
      if (editor.caretModel.caretCount > 1) return

      // Don't interfere with the command line or a mouse drag selection, which already moves the caret
      if (editor.vim.mode is Mode.CMD_LINE || MouseEventsDataHolder.mouseDragging) return

      MotionGroup.moveCaretToView(editor)
    }

    private companion object {
      private const val WHEEL_SCROLL_TIMEOUT_MS = 500
    }
  }

  /**
   * Caret listener registered only for editors that we're interested in. Used to update caret shapes when carets are
   * added/removed. Also tracks the expected last column location of the caret.
   */
  private object EditorCaretHandler : CaretListener {
    override fun caretPositionChanged(event: CaretEvent) {
      event.caret.resetVimLastColumn()
      val editor = event.editor
      // The current search match highlight only belongs to an in-progress 'incsearch' - moving the caret does not make
      // a match current, it just takes the highlight away (VIM-4308)
      clearCurrentSearchMatchHighlight(editor)

      val vimEditor = editor.vim
      if (vimEditor.mode is Mode.INSERT) {
        // Moving the caret ends any CTRL-X completion sub-mode (:help i_CTRL-X)
        injector.vimState.ctrlXCompletionMode = CtrlXCompletionMode.NONE
        noteCaretMoveInInsertSession(vimEditor, editor.document.modificationStamp)
      }
    }

    override fun caretAdded(event: CaretEvent) = updateAttributesUnlessSuppressed(event)
    override fun caretRemoved(event: CaretEvent) = updateAttributesUnlessSuppressed(event)

    // updateCaretsVisualAttributes() walks every caret in the editor. A single block-visual
    // motion can fire caretAdded/caretRemoved N times (one per caret added/removed by
    // setBlockSelection), giving O(N²) per motion. When wrapped in
    // [CaretVisualAttributesListenerSuppressor], skip the walk; the bulk op runs one final
    // update at the end.
    private fun updateAttributesUnlessSuppressed(event: CaretEvent) {
      if (CaretVisualAttributesListenerSuppressor.isNotLocked) {
        event.editor.updateCaretsVisualAttributes()
      }
    }
  }

  enum class SelectionSource {
    MOUSE,
    OTHER,
  }
}

internal object VimListenerTestObject {
  var enabled: Boolean = false
  var disposedCounter = 0
}

private object MouseEventsDataHolder {
  const val allowedSkippedDragEvents = 3
  var dragEventCount = allowedSkippedDragEvents

  /**
   * Ground-truth for "is a mouse drag currently in progress".
   */
  var mouseDragging = false
}

/**
 * Whether [file] hosts one of IdeaVim's virtual buffers - the cmdwin, the substitute preview, the control-chars editor.
 *
 * These are an implementation detail rather than a buffer the user opened, so they must not raise autocmd events. Vim
 * takes the same care with its own scratch buffers, blocking autocommands while entering them (`block_autocmds` in
 * `aucmd_prepbuf`).
 */
private fun isVirtualBuffer(file: VirtualFile?): Boolean = file?.getUserData(CmdwinKeys.KIND) != null

/**
 * Fires autocmd events that correspond to Vim's "load a buffer" sequence.
 */
private fun fireBufferLoadedEvents(editor: Editor) {
  val virtualFile = editor.virtualFile ?: return
  if (isVirtualBuffer(virtualFile)) return
  val vimEditor = editor.vim
  val path = virtualFile.path

  if (BufNewFileTracker.consumeIfNew(path)) {
    injector.autoCmd.handleEvent(AutoCmdEvent.BufNewFile, path, vimEditor)
  } else {
    injector.autoCmd.handleEvent(AutoCmdEvent.BufReadPost, path, vimEditor)
  }

  val vimFileType = IjFileTypeMapping.toVimFileType(virtualFile)
  if (vimFileType != null) {
    injector.autoCmd.handleEvent(AutoCmdEvent.FileType, vimFileType, vimEditor)
  }
}

/**
 * Fires Vim's buffer write events when IntelliJ saves a document to disk.
 *
 * `BufWritePre` (== `BufWrite` in Vim) fires before the write; `BufWritePost` after.
 * Note: IntelliJ auto-saves aggressively (focus loss, tab switch, build, etc.), so these
 * fire more often than Vim's `:w`. Handlers should be idempotent.
 */
private object BufWriteListener : FileDocumentManagerListener {
  override fun beforeDocumentSaving(document: Document) {
    fireWriteEvent(document, pre = true)
  }

  override fun afterDocumentSaved(document: Document) {
    fireWriteEvent(document, pre = false)
  }

  private fun fireWriteEvent(document: Document, pre: Boolean) {
    val virtualFile = FileDocumentManager.getInstance().getFile(document) ?: return
    val editor = getMainEditor(document) ?: return
    val vimEditor = IjVimEditor(editor)
    val path = virtualFile.path
    if (pre) {
      injector.autoCmd.handleEvent(AutoCmdEvent.BufWritePre, path, vimEditor)
    } else {
      injector.autoCmd.handleEvent(AutoCmdEvent.BufWritePost, path, vimEditor)
    }
  }

  private fun getMainEditor(document: Document): Editor? = EditorFactory.getInstance().getEditors(document)
    .firstOrNull { ed ->
      ed.editorKind != EditorKind.CONSOLE &&
        ed.editorKind != EditorKind.DIFF &&
        ClientEditorManager.getClientId(ed).isLocal
    }
}

/**
 * Tracks paths of newly-created VirtualFiles so that when a file is subsequently opened we can fire Vim's `BufNewFile`
 * event instead of `BufRead`. Entries are removed on first matching open; files created but never opened stay in the
 * set (bounded by a TTL and max size).
 */
internal object BufNewFileTracker : BulkFileListener {

  private const val ENTRY_TTL_MILLIS = 60_000L

  private const val MAX_ENTRIES = 256

  private val createdFiles = ConcurrentHashMap<String, Long>()

  @TestOnly
  internal var clock: () -> Long = System::currentTimeMillis

  override fun after(events: List<VFileEvent>) {
    val now = clock()
    for (event in events) {
      if (event !is VFileCreateEvent || event.isDirectory) continue
      if (event.isFromRefresh || event.requestor == null) continue
      createdFiles[event.path] = now
    }
    if (createdFiles.size > MAX_ENTRIES) sweepStale(now)
  }

  fun consumeIfNew(path: String): Boolean {
    val timestamp = createdFiles.remove(path) ?: return false
    return clock() - timestamp < ENTRY_TTL_MILLIS
  }

  fun clear() {
    createdFiles.clear()
  }

  @TestOnly
  internal fun size(): Int = createdFiles.size

  private fun sweepStale(now: Long) {
    createdFiles.entries.removeIf { now - it.value > ENTRY_TTL_MILLIS }
  }
}

private class AutoCmdInsertEnterListener : ModeWillChangeListener {
  override fun modeWillChange(editor: VimEditor, oldMode: Mode, newMode: Mode) {
    if (!oldMode.isInsertish && newMode.isInsertish) {
      keepingCaretPositions(editor.ij) {
        injector.autoCmd.handleEvent(AutoCmdEvent.InsertEnter, editor.getPath(), editor)
      }
    }
  }

  /**
   * Vim restores the cursor after InsertEnter (`:help InsertEnter`). The editor is still in Normal mode here, so an IDE
   * action would otherwise leave the caret before the last character instead of at the line end (VIM-4400).
   */
  private fun keepingCaretPositions(editor: Editor, block: () -> Unit) {
    val positions = editor.caretModel.allCarets.map { it to editor.document.createRangeMarker(it.offset, it.offset) }
    try {
      block()
      if (editor.isDisposed) return
      for ((caret, position) in positions) {
        if (caret.isValid && position.isValid && caret.offset != position.startOffset) {
          caret.moveToOffset(position.startOffset)
        }
      }
    } finally {
      positions.forEach { (_, position) -> position.dispose() }
    }
  }
}

private class AutoCmdInsertLeaveListener : ModeChangeListener {
  override fun modeChanged(editor: VimEditor, oldMode: Mode) {
    if (oldMode.isInsertish && !editor.mode.isInsertish) {
      injector.autoCmd.handleEvent(AutoCmdEvent.InsertLeave, editor.getPath(), editor)
    }
  }
}

private class AbbreviationSessionResetListener : ModeChangeListener {
  override fun modeChanged(editor: VimEditor, oldMode: Mode) {
    if (oldMode !is Mode.INSERT && editor.mode is Mode.INSERT) {
      resetAbbreviationSession(editor, editor.ij.document.modificationStamp)
    }
  }
}

// Vim fires InsertEnter/Leave for both Insert and Replace modes (`:help InsertEnter`).
private val Mode.isInsertish: Boolean
  get() = this is Mode.INSERT || this == Mode.REPLACE
