/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.newapi

import com.intellij.codeInsight.folding.impl.FoldingUtil
import com.intellij.execution.impl.ConsoleViewImpl
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.EditorModificationUtil
import com.intellij.openapi.editor.FoldRegion
import com.intellij.openapi.editor.LogicalPosition
import com.intellij.openapi.editor.VisualPosition
import com.intellij.openapi.editor.event.CaretEvent
import com.intellij.openapi.editor.event.CaretListener
import com.intellij.openapi.editor.ex.EditorEx
import com.intellij.openapi.editor.ex.ScrollingModelEx
import com.intellij.openapi.editor.ex.util.EditorUtil
import com.intellij.openapi.editor.impl.CaretModelImpl
import com.intellij.openapi.editor.impl.EditorImpl
import com.intellij.openapi.vfs.VirtualFileManager
import com.intellij.platform.project.projectId
import com.maddyhome.idea.vim.api.BufferPosition
import com.maddyhome.idea.vim.api.ExecutionContext
import com.maddyhome.idea.vim.api.ImmutableVimCaret
import com.maddyhome.idea.vim.api.LineDeleteShift
import com.maddyhome.idea.vim.api.MutableLinearEditor
import com.maddyhome.idea.vim.api.VimCaret
import com.maddyhome.idea.vim.api.VimCaretListener
import com.maddyhome.idea.vim.api.VimDocument
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.api.VimEditorBase
import com.maddyhome.idea.vim.api.VimFoldRegion
import com.maddyhome.idea.vim.api.VimIndentConfig
import com.maddyhome.idea.vim.api.VimScrollingModel
import com.maddyhome.idea.vim.api.VimVirtualFile
import com.maddyhome.idea.vim.api.VimVisualPosition
import com.maddyhome.idea.vim.api.VirtualBufferKind
import com.maddyhome.idea.vim.api.getVisualStartLine
import com.maddyhome.idea.vim.api.globalOptions
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.api.isSingleLine
import com.maddyhome.idea.vim.common.IndentConfig
import com.maddyhome.idea.vim.common.LiveRange
import com.maddyhome.idea.vim.common.TextRange
import com.maddyhome.idea.vim.common.VimEditorReplaceMask
import com.maddyhome.idea.vim.group.visual.vimSetSystemBlockSelectionSilently
import com.maddyhome.idea.vim.helper.EditorHelper
import com.maddyhome.idea.vim.helper.StrictMode
import com.maddyhome.idea.vim.helper.enableVirtualSpace
import com.maddyhome.idea.vim.helper.exitInsertMode
import com.maddyhome.idea.vim.helper.exitSelectMode
import com.maddyhome.idea.vim.helper.getTopLevelEditor
import com.maddyhome.idea.vim.helper.inExMode
import com.maddyhome.idea.vim.helper.isTemplateActive
import com.maddyhome.idea.vim.helper.replaceMask
import com.maddyhome.idea.vim.helper.restoreVirtualSpace
import com.maddyhome.idea.vim.helper.vimChangeActionSwitchMode
import com.maddyhome.idea.vim.helper.vimLastSelectionType
import com.maddyhome.idea.vim.impl.state.VimStateMachineImpl
import com.maddyhome.idea.vim.state.mode.Mode
import com.maddyhome.idea.vim.state.mode.SelectionType
import com.maddyhome.idea.vim.state.mode.inBlockSelection
import com.maddyhome.idea.vim.undo.VimKeyBasedUndoService
import com.maddyhome.idea.vim.undo.VimTimestampBasedUndoService
import org.jetbrains.annotations.ApiStatus
import java.lang.System.identityHashCode

@ApiStatus.Internal
open class IjVimEditor(editor: Editor) : MutableLinearEditor, VimEditorBase() {
  companion object {
    // For cases where Editor does not have a project (for some reason)
    // It's something IJ Platform related and stored here because of this reason
    const val DEFAULT_PROJECT_ID = "no project"
  }

  // All the editor actions should be performed with top level editor!!!
  // Be careful: all the EditorActionHandler implementation should correctly process InjectedEditors
  // TBH, I don't like the names. Need to think a bit more about this
  val editor = editor.getTopLevelEditor()
  override var replaceMask: VimEditorReplaceMask?
    get() = editor.replaceMask
    set(value) {
      editor.replaceMask = value
    }
  override val jumpListId: String
    get() {
      if (!injector.globalOptions().ideawindowjumps) return projectId
      return injector.windowIdService.getWindowScopeId(this) ?: projectId
    }

  override fun updateMode(mode: Mode) {
    (injector.vimState as VimStateMachineImpl).mode = mode
  }

  override fun updateIsReplaceCharacter(isReplaceCharacter: Boolean) {
    (injector.vimState as VimStateMachineImpl).isReplaceCharacter = isReplaceCharacter
  }

  override val lfMakesNewLine: Boolean = true
  override var vimChangeActionSwitchMode: Mode?
    get() = editor.vimChangeActionSwitchMode
    set(value) {
      editor.vimChangeActionSwitchMode = value
    }
  override val indentConfig: VimIndentConfig
    get() = IndentConfig.create(editor)

  override fun fileSize(): Long = editor.document.textLength.toLong()

  override fun text(): CharSequence {
    return editor.document.charsSequence
  }

  override fun nativeLineCount(): Int {
    return editor.document.lineCount
  }

  override fun deleteRange(leftOffset: Int, rightOffset: Int) {
    editor.document.deleteString(leftOffset, rightOffset)
  }

  override fun addLine(atPosition: Int): Int {
    val offset: Int = if (atPosition < lineCount()) {
      // The new line character is inserted before the new line char of the previous line. So it works line an enter
      //   on a line end. I believe that the correct implementation would be to insert the new line char after the
      //   \n of the previous line, however at the moment this won't update the mark on this line.
      //   https://youtrack.jetbrains.com/issue/IDEA-286587

      val lineStart = (editor.document.getLineStartOffset(atPosition) - 1).coerceAtLeast(0)
      val guard = editor.document.getOffsetGuard(lineStart)
      if (guard != null && guard.endOffset == lineStart + 1) {
        // Dancing around guarded blocks. It may happen that this concrete position is locked, but the next
        //   (after the new line character) is not. In this case we can actually insert the line after this
        //   new line char
        // Such thing is often used in pycharm notebooks.
        lineStart + 1
      } else {
        lineStart
      }
    } else {
      fileSize().toInt()
    }
    editor.document.insertString(offset, "\n")
    return atPosition
  }

  override fun insertText(caret: VimCaret, atPosition: Int, text: CharSequence) {
    if (injector.vimState.mode is Mode.INSERT) {
      val undo = injector.undo
      when (undo) {
        is VimKeyBasedUndoService -> undo.setInsertNonMergeUndoKey()
        is VimTimestampBasedUndoService -> {
          undo.startInsertSequence(caret, atPosition, System.nanoTime())
        }
      }
    }
    if (!isWritable()) return
    editor.document.insertString(atPosition, text)
  }

  override fun replaceString(start: Int, end: Int, newString: String) {
    editor.document.replaceString(start, end, newString)
  }

  // TODO: 30.12.2021 Is end offset inclusive?
  override fun getLineRange(line: Int): Pair<Int, Int> {
    // TODO: 30.12.2021 getLineEndOffset returns the same value for "xyz" and "xyz\n"
    return editor.document.getLineStartOffset(line) to editor.document.getLineEndOffset(line)
  }

  override fun getLine(offset: Int): Int {
    return editor.offsetToLogicalPosition(offset).line
  }

  override fun carets(): List<VimCaret> {
    return if (editor.vim.inBlockSelection || (editor.inExMode && editor.vim.vimLastSelectionType == SelectionType.BLOCK_WISE)) {
      listOf(IjVimCaret(editor.caretModel.primaryCaret))
    } else {
      editor.caretModel.allCarets.map { IjVimCaret(it) }
    }
  }

  override fun nativeCarets(): List<VimCaret> {
    return editor.caretModel.allCarets.map { IjVimCaret(it) }
  }

  @Suppress("ideavimRunForEachCaret")
  override fun forEachCaret(action: (VimCaret) -> Unit) {
    if (editor.vim.inBlockSelection) {
      action(IjVimCaret(editor.caretModel.primaryCaret))
    } else {
      editor.caretModel.runForEachCaret({
        if (it.isValid) {
          action(IjVimCaret(it))
        }
      }, false)
    }
  }

  override fun forEachNativeCaret(action: (VimCaret) -> Unit, reverse: Boolean) {
    editor.caretModel.runForEachCaret({ action(IjVimCaret(it)) }, reverse)
  }

  override fun isInForEachCaretScope(): Boolean {
    if (editor.caretModel !is CaretModelImpl) return false
    return (editor.caretModel as CaretModelImpl).isIteratingOverCarets
  }

  override fun primaryCaret(): VimCaret {
    return IjVimCaret(editor.caretModel.primaryCaret)
  }

  override fun currentCaret(): VimCaret {
    return IjVimCaret(editor.caretModel.currentCaret)
  }

  override fun isWritable(): Boolean {
    // The Editor is in read-only "viewer" mode. This includes "rendered" mode which is read-only and hides the caret
    if (editor.isViewer) {
      // The editor might be a console view with a running process, such as the stdin/stdout of a console-based run
      // configuration. We can consider this to be writable
      editor.getUserData(ConsoleViewImpl.CONSOLE_VIEW_IN_EDITOR_VIEW)?.let { if (it.isRunning) return true }
    }

    // Check if the editor allows modification (weirdly, TextComponentEditor doesn't?!) and also request writing access
    // to the document. Both can display a hint that can be configured per-editor, or from the WritingAccessProvider EP.
    // If the editor is read-only, we get a "This view is read-only" hint, and if we can't write to the file, we get
    // "File is read-only"
    val modificationAllowed = EditorModificationUtil.checkModificationAllowed(editor)
    val writeRequested = EditorModificationUtil.requestWriting(editor)
    return modificationAllowed && writeRequested
  }

  override fun isDocumentWritable(): Boolean {
    return editor.document.isWritable
  }

  override fun isOneLineMode(): Boolean {
    return editor.isOneLineMode
  }

  override fun getVirtualBufferKind(): VirtualBufferKind? =
    editor.virtualFile?.getUserData(com.maddyhome.idea.vim.helper.CmdwinKeys.KIND)

  override fun getCmdwinOriginalEditor(): VimEditor? {
    val originalFile = editor.virtualFile?.getUserData(com.maddyhome.idea.vim.helper.CmdwinKeys.ORIGINAL_FILE)
      ?: return null
    val project = editor.project ?: return null
    val fem = com.intellij.openapi.fileEditor.FileEditorManager.getInstance(project)
    val textEditor = (fem.getSelectedEditor(originalFile) as? com.intellij.openapi.fileEditor.TextEditor)
      ?: fem.getEditors(originalFile).filterIsInstance<com.intellij.openapi.fileEditor.TextEditor>().firstOrNull()
      ?: return null
    return textEditor.editor.vim
  }

  override fun getText(left: Int, right: Int): CharSequence {
    return editor.document.charsSequence.subSequence(left, right)
  }

  override fun search(
    pair: Pair<Int, Int>,
    editor: VimEditor,
    shiftType: LineDeleteShift,
  ): Pair<Pair<Int, Int>, LineDeleteShift>? {
    val ijEditor = (editor as IjVimEditor).editor
    return when (shiftType) {
      LineDeleteShift.NO_NL -> if (pair.noGuard(ijEditor)) return pair to shiftType else null
      LineDeleteShift.NL_ON_END -> {
        if (pair.noGuard(ijEditor)) return pair to shiftType

        pair.shift(-1, -1) {
          if (this.noGuard(ijEditor)) return this to LineDeleteShift.NL_ON_START
        }

        pair.shift(shiftEnd = -1) {
          if (this.noGuard(ijEditor)) return this to LineDeleteShift.NO_NL
        }

        null
      }

      LineDeleteShift.NL_ON_START -> {
        if (pair.noGuard(ijEditor)) return pair to shiftType

        pair.shift(shiftStart = 1) {
          if (this.noGuard(ijEditor)) return this to LineDeleteShift.NO_NL
        }

        null
      }
    }
  }

  override fun offsetToVisualPosition(offset: Int): VimVisualPosition {
    return editor.offsetToVisualPosition(offset).let { VimVisualPosition(it.line, it.column, it.leansRight) }
  }

  override fun offsetToBufferPosition(offset: Int): BufferPosition {
    return editor.offsetToLogicalPosition(offset).let { BufferPosition(it.line, it.column, it.leansForward) }
  }

  override fun bufferPositionToOffset(position: BufferPosition): Int {
    val logicalPosition = LogicalPosition(position.line, position.column, position.leansForward)
    return editor.logicalPositionToOffset(logicalPosition)
  }

  override fun getVirtualFile(): VimVirtualFile? {
    val vf = EditorHelper.getVirtualFile(editor)
    return vf?.let {
      object : VimVirtualFile {
        override val path: String = vf.path
        override val protocol: String = vf.fileSystem.protocol
        override val extension: String? = vf.extension
      }
    }
  }

  override fun deleteString(range: TextRange) {
    editor.document.deleteString(range.startOffset, range.endOffset)
  }

  override fun getScrollingModel(): VimScrollingModel {
    return object : VimScrollingModel {
      private val sm = editor.scrollingModel as ScrollingModelEx

      override fun accumulateViewportChanges() {
        sm.accumulateViewportChanges()
      }

      override fun flushViewportChanges() {
        sm.flushViewportChanges()
      }
    }
  }

  override fun removeCaret(caret: VimCaret) {
    editor.caretModel.removeCaret((caret as IjVimCaret).caret)
  }

  override fun addCaret(offset: Int): VimCaret? {
    return editor.caretModel.addCaret(
      editor.offsetToVisualPosition(offset)
    )?.vim
  }

  override fun removeSecondaryCarets() {
    editor.caretModel.removeSecondaryCarets()
  }

  override fun vimSetSystemBlockSelectionSilently(start: BufferPosition, end: BufferPosition) {
    val startPosition = LogicalPosition(start.line, start.column, start.leansForward)
    val endPosition = LogicalPosition(end.line, end.column, end.leansForward)
    editor.selectionModel.vimSetSystemBlockSelectionSilently(startPosition, endPosition)
  }

  override fun runBatchCaretOperation(runnable: () -> Unit) {
    editor.caretModel.runBatchCaretOperation(runnable)
  }

  override fun runAsAllCaretsAction(runnable: () -> Unit) {
    // Piggy-back on runForEachCaret to fire the CaretActionListener
    // `beforeAllCaretsAction`/`afterAllCaretsAction` pair, which is split-mode's
    // PatchEngineEditorSynchronizer's batching window: per-caret events fired during the
    // runnable get swallowed (`isInsideAllCaretsAction` is true), and a single snapshot is sent
    // over the RD protocol at the end — instead of N caret events × walk-all-N-carets
    // serialization, which is O(N²) for block-visual motions on large blocks.
    //
    // The action is run exactly once regardless of caret count; we use runForEachCaret purely
    // for its lifecycle. Caller must guarantee no nested runForEachCaret (e.g. no IDE actions);
    // we fall back to a plain batch if that contract is broken.
    if (ApplicationManager.getApplication().isDispatchThread()) {
      try {
        runOnceInsideRunForEachCaret(runnable)
        return
      } catch (_: IllegalStateException) {
        // Already inside runForEachCaret — fall back to plain batch.
      }
    }
    editor.caretModel.runBatchCaretOperation(runnable)
  }

  private fun runOnceInsideRunForEachCaret(runnable: () -> Unit) {
    var alreadyRan = false
    editor.caretModel.runForEachCaret {
      if (alreadyRan) return@runForEachCaret
      alreadyRan = true
      runnable()
    }
  }

  override fun getLineStartOffset(line: Int): Int {
    return if (line < 0) {
      StrictMode.fail("Incorrect line: $line")
      0
    } else if (line >= this.lineCount()) {
      if (lineCount() != 0) {
        StrictMode.fail("Incorrect line: $line, out of ${lineCount()}")
      }
      editor.document.textLength
    } else {
      editor.document.getLineStartOffset(line)
    }
  }

  override fun getLineEndOffset(line: Int): Int {
    return editor.document.getLineEndOffset(line)
  }

  val listenersMap: MutableMap<VimCaretListener, CaretListener> = mutableMapOf()

  override fun addCaretListener(listener: VimCaretListener) {
    val caretListener = object : CaretListener {
      override fun caretRemoved(event: CaretEvent) {
        listener.caretRemoved(event.caret?.vim)
      }
    }
    listenersMap[listener] = caretListener
    editor.caretModel.addCaretListener(caretListener)
  }

  override fun removeCaretListener(listener: VimCaretListener) {
    val caretListener = listenersMap.remove(listener) ?: error("Existing listener expected")
    editor.caretModel.removeCaretListener(caretListener)
  }

  override fun isDisposed(): Boolean {
    return editor.isDisposed
  }

  override fun removeSelection() {
    editor.selectionModel.removeSelection()
  }

  override fun getPath(): String? {
    return EditorHelper.getVirtualFile(editor)?.path
  }

  override fun extractProtocol(): String? {
    return EditorHelper.getVirtualFile(editor)?.url?.let { VirtualFileManager.extractProtocol(it) }
  }

  override val projectId = editor.project?.projectId()?.serializeToString() ?: DEFAULT_PROJECT_ID

  override fun visualPositionToOffset(position: VimVisualPosition): Int {
    return editor.visualPositionToOffset(VisualPosition(position.line, position.column, position.leansRight))
  }

  override fun exitInsertMode(context: ExecutionContext) {
    editor.exitInsertMode(context.ij)
  }

  override fun exitSelectModeNative(adjustCaret: Boolean, nextMode: Mode) {
    this.exitSelectMode(adjustCaret, nextMode)
  }

  override fun startGuardedBlockChecking() {
    val doc = editor.document
    doc.startGuardedBlockChecking()
  }

  override fun stopGuardedBlockChecking() {
    val doc = editor.document
    doc.stopGuardedBlockChecking()
  }

  override var vimLastSelectionType: SelectionType?
    get() = editor.vimLastSelectionType
    set(value) {
      editor.vimLastSelectionType = value
    }

  override fun isTemplateActive(): Boolean {
    return editor.isTemplateActive()
  }

  override fun enableVirtualSpace() = enableVirtualSpace(editor)

  override fun restoreVirtualSpace(): Boolean = restoreVirtualSpace(editor)

  override fun hasUnsavedChanges(): Boolean {
    return EditorHelper.hasUnsavedChanges(this.editor)
  }

  override fun getLastVisualLineColumnNumber(line: Int): Int {
    return EditorUtil.getLastVisualLineColumnNumber(this.ij, line)
  }

  override fun visualPositionToBufferPosition(position: VimVisualPosition): BufferPosition {
    val logPosition = editor.visualToLogicalPosition(
      VisualPosition(
        position.line,
        position.column,
        position.leansRight,
      ),
    )
    return BufferPosition(logPosition.line, logPosition.column, logPosition.leansForward)
  }

  override fun bufferPositionToVisualPosition(position: BufferPosition): VimVisualPosition {
    val visualPosition =
      editor.logicalToVisualPosition(position.run { LogicalPosition(line, column, leansForward) })
    return visualPosition.run { VimVisualPosition(line, column, leansRight) }
  }

  override fun createLiveMarker(start: Int, end: Int): LiveRange {
    return editor.document.createRangeMarker(start, end).vim
  }

  /**
   * Converts a logical line number to a visual line number. Several logical lines can map to the same
   * visual line when there are collapsed fold regions.
   */
  override fun bufferLineToVisualLine(line: Int): Int {
    if (editor is EditorImpl) {
      // This is faster than simply calling Editor#logicalToVisualPosition
      return editor.offsetToVisualLine(editor.document.getLineStartOffset(line))
    }
    return super<MutableLinearEditor>.bufferLineToVisualLine(line)
  }

  override var insertMode: Boolean
    get() = (editor as? EditorEx)?.isInsertMode ?: false
    set(value) {
      (editor as? EditorEx)?.isInsertMode = value
    }

  override val document: VimDocument
    get() = IjVimDocument(editor.document)

  override fun createIndentBySize(size: Int): String {
    return IndentConfig.create(editor).createIndentBySize(size)
  }

  override fun getCollapsedFoldRegionAtOffset(offset: Int): VimFoldRegion? {
    val ijFoldRegion = editor.foldingModel.getCollapsedRegionAtOffset(offset) ?: return null
    return toVimFoldRegion(ijFoldRegion)
  }

  override fun getFoldRegionsAtOffset(offset: Int): List<VimFoldRegion> {
    val ijFoldRegions = FoldingUtil.getFoldRegionsAtOffset(editor, offset)
    return ijFoldRegions.map { toVimFoldRegion(it) }
  }

  override fun getFoldRegionAtLine(line: Int): VimFoldRegion? {
    val ijFoldRegion = FoldingUtil.findFoldRegionStartingAtLine(editor, line) ?: return null
    return toVimFoldRegion(ijFoldRegion)
  }

  override fun getCollapsedFoldRegionAtVisualStartLine(line: Int): VimFoldRegion? {
    return editor.foldingModel.allFoldRegions
      .map { toVimFoldRegion(it) }
      .firstOrNull { !it.isExpanded && !it.isSingleLine(this) && it.getVisualStartLine(this) == line }
  }

  override fun getAllFoldRegions(): List<VimFoldRegion> {
    return editor.foldingModel.allFoldRegions.map { toVimFoldRegion(it) }
  }

  override fun applyFoldLevel(foldLevel: Int) {
    val allFolds = editor.foldingModel.allFoldRegions
    if (allFolds.isEmpty()) return

    val depths = FoldDepthCalculator.computeDepths(allFolds)

    editor.foldingModel.runBatchFoldingOperation {
      for (i in allFolds.indices) {
        allFolds[i].isExpanded = depths[i] < foldLevel
      }
    }
  }

  override fun getMaxFoldDepth(): Int {
    val allFolds = editor.foldingModel.allFoldRegions
    if (allFolds.isEmpty()) return 0

    val depths = FoldDepthCalculator.computeDepths(allFolds)
    var max = 0
    for (d in depths) if (d > max) max = d
    return max
  }

  override fun createFoldRegion(startOffset: Int, endOffset: Int, collapse: Boolean): VimFoldRegion? {
    require(startOffset < endOffset) { "startOffset ($startOffset) must be less than endOffset ($endOffset)" }

    var foldingRegion: FoldRegion? = null
    editor.foldingModel.runBatchFoldingOperation {
      foldingRegion = editor.foldingModel.addFoldRegion(startOffset, endOffset, "...")
      foldingRegion?.isExpanded = !collapse
    }
    return foldingRegion?.let { toVimFoldRegion(it) }
  }

  override fun deleteFoldRegionAtOffset(offset: Int): Boolean {
    val foldToDelete = findInnermostFoldAtLine(offset) ?: return false
    editor.foldingModel.runBatchFoldingOperation {
      editor.foldingModel.removeFoldRegion(foldToDelete)
    }
    return true
  }

  override fun deleteFoldRegionsRecursivelyAtOffset(offset: Int): Boolean {
    val targetFold = findInnermostFoldAtLine(offset) ?: return false
    val allFolds = editor.foldingModel.allFoldRegions
    val foldsToDelete = allFolds.filter { fold ->
      fold.isContainedIn(targetFold)
    }
    if (foldsToDelete.isEmpty()) return false
    editor.foldingModel.runBatchFoldingOperation {
      foldsToDelete.forEach { fold ->
        editor.foldingModel.removeFoldRegion(fold)
      }
    }
    return true
  }

  /**
   * Finds the innermost fold region at the line containing the given offset.
   *
   * This method finds folds based on line level, not exact cursor position.
   * A fold matches if:
   * - The fold starts on the current line, OR
   * - The fold contains the current line (cursor is inside the fold)
   *
   * If multiple folds match, returns the smallest (innermost) one.
   */
  private fun findInnermostFoldAtLine(offset: Int): FoldRegion? {
    val line = editor.document.getLineNumber(offset)
    val allFolds = editor.foldingModel.allFoldRegions
    return allFolds
      .filter { fold ->
        val foldStartLine = editor.document.getLineNumber(fold.startOffset)
        val foldEndLine = editor.document.getLineNumber(fold.endOffset)
        foldStartLine == line || (line in foldStartLine..foldEndLine)
      }
      .minByOrNull { fold -> fold.endOffset - fold.startOffset }
  }

  private fun toVimFoldRegion(ijFoldRegion: FoldRegion): VimFoldRegion {
    return IjVimFoldRegion(ijFoldRegion, editor)
  }

  private class IjVimFoldRegion(
    val ijFoldRegion: FoldRegion,
    private val editor: Editor,
  ) : VimFoldRegion {
    override var isExpanded: Boolean
      get() = ijFoldRegion.isExpanded
      set(value) {
        editor.foldingModel.runBatchFoldingOperation {
          ijFoldRegion.isExpanded = value
        }
      }
    override val startOffset: Int
      get() = ijFoldRegion.startOffset
    override val endOffset: Int
      get() = ijFoldRegion.endOffset
  }

  override fun <T : ImmutableVimCaret> findLastVersionOfCaret(caret: T): T {
    return caret
  }

  private fun Pair<Int, Int>.noGuard(editor: Editor): Boolean {
    return editor.document.getRangeGuard(this.first, this.second) == null
  }

  private fun FoldRegion.isContainedIn(other: FoldRegion): Boolean {
    return this.startOffset >= other.startOffset && this.endOffset <= other.endOffset
  }

  private inline fun Pair<Int, Int>.shift(
    shiftStart: Int = 0,
    shiftEnd: Int = 0,
    action: Pair<Int, Int>.() -> Unit,
  ) {
    val data =
      (this.first + shiftStart).coerceAtLeast(0) to (this.second + shiftEnd).coerceAtLeast(0)
    data.action()
  }

  override fun equals(other: Any?): Boolean {
    error("equals and hashCode should not be used with IjVimEditor")
  }

  override fun hashCode(): Int {
    error("equals and hashCode should not be used with IjVimEditor")
  }

  override fun toString(): String {
    // We can't use Object.toString() as this includes hashcode, which produces an error
    return "IjVimEditor[$editor@${identityHashCode(editor).toString(16)}]"
  }
}

val Editor.vim: VimEditor
  get() = VimEditorFactory.getInstance().createVimEditor(this)

val VimEditor.ij: Editor
  get() = VimEditorFactory.getInstance().extractEditor(this)

val com.intellij.openapi.util.TextRange.vim: TextRange
  get() = TextRange(this.startOffset, this.endOffset)

