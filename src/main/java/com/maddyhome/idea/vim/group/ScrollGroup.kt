/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */
package com.maddyhome.idea.vim.group

import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.VisualPosition
import com.maddyhome.idea.vim.api.VimCaret
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.api.VimScrollGroup
import com.maddyhome.idea.vim.api.getVisualLineCount
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.api.normalizeLine
import com.maddyhome.idea.vim.api.normalizeVisualLine
import com.maddyhome.idea.vim.api.options
import com.maddyhome.idea.vim.api.visualLineToBufferLine
import com.maddyhome.idea.vim.helper.EditorHelper
import com.maddyhome.idea.vim.helper.ScrollViewHelper
import com.maddyhome.idea.vim.helper.StrictMode
import com.maddyhome.idea.vim.helper.EditorWindowLayout
import com.maddyhome.idea.vim.helper.keepVisualLineInScrollOffset
import com.maddyhome.idea.vim.helper.getNormalizedSideScrollOffset
import com.maddyhome.idea.vim.newapi.ij
import com.maddyhome.idea.vim.newapi.vim
import com.maddyhome.idea.vim.scroll.ScrollTarget
import com.maddyhome.idea.vim.scroll.VerticalScroll
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sign

internal class ScrollGroup : VimScrollGroup {
  override fun scrollCaretIntoView(editor: VimEditor) {
    scrollCaretIntoView(editor, caretChangedLine = false)
  }

  override fun scrollCaretIntoView(editor: VimEditor, caretChangedLine: Boolean) {
    ScrollViewHelper.scrollCaretIntoView(editor.ij, caretChangedLine)
  }

  override fun scrollFullPage(editor: VimEditor, caret: VimCaret, pages: Int): Boolean {
    StrictMode.assert(pages != 0, "pages != 0")
    return if (pages > 0) scrollFullPageDown(editor, caret, pages) else scrollFullPageUp(editor, caret, abs(pages))
  }

  private fun scrollFullPageDown(editor: VimEditor, caret: VimCaret, pages: Int): Boolean {
    val ijEditor = editor.ij
    val result = EditorHelper.scrollFullPageDown(ijEditor, pages)
    val caretVisualLine = keepVisualLineInScrollOffset(ijEditor, result.second)
    if (caretVisualLine != caret.ij.visualPosition.line) {
      val offset = injector.motion.moveCaretToLineWithStartOfLineOption(
        editor,
        editor.visualLineToBufferLine(caretVisualLine),
        caret,
      )
      caret.moveToOffset(offset)
      return result.first
    }
    return false
  }

  private fun scrollFullPageUp(editor: VimEditor, caret: VimCaret, pages: Int): Boolean {
    val ijEditor = editor.ij
    val result = EditorHelper.scrollFullPageUp(ijEditor, pages)
    val caretVisualLine = if (result.second == -1) -1 else keepVisualLineInScrollOffset(ijEditor, result.second)
    if (caretVisualLine != caret.ij.visualPosition.line && caretVisualLine != -1) {
      val offset = injector.motion.moveCaretToLineWithStartOfLineOption(
        editor,
        editor.visualLineToBufferLine(caretVisualLine),
        caret,
      )
      caret.moveToOffset(offset)
      return result.first
    }

    // We normally report an error if we didn't move the caret, but we have a special case for a page showing only the
    // last two lines of the file and virtual space. Vim normally scrolls window height minus two, but when the caret is
    // on last line minus one, this becomes window height minus one, meaning the top line of the current page becomes
    // the bottom line of the new page, and the caret doesn't move. Make sure we don't beep in this scenario.
    return caretVisualLine == editor.getVisualLineCount() - 2
  }

  override fun scrollHalfPage(editor: VimEditor, caret: VimCaret, rawCount: Int, down: Boolean): Boolean {
    val ijEditor = editor.ij
    val caretModel = ijEditor.caretModel
    val currentLogicalLine = caretModel.logicalPosition.line
    if (!down && currentLogicalLine <= 0 || down && currentLogicalLine >= editor.lineCount() - 1) {
      return false
    }
    val visibleArea = EditorHelper.getVisibleArea(ijEditor)

    // We want to scroll the screen and keep the caret in the same screen-relative position. Calculate which line will
    // be at the current caret line and work the offsets out from that
    var targetCaretVisualLine = getScrollScreenTargetCaretVisualLine(ijEditor, rawCount, down)

    // Scroll at most one screen height
    val yInitialCaret = ijEditor.visualLineToY(caretModel.visualPosition.line)
    val yTargetVisualLine = ijEditor.visualLineToY(targetCaretVisualLine)
    if (abs(yTargetVisualLine - yInitialCaret) > visibleArea.height) {
      val yPrevious = visibleArea.y
      val moved: Boolean
      if (down) {
        targetCaretVisualLine = EditorHelper.getVisualLineAtBottomOfScreen(ijEditor) + 1
        moved = EditorHelper.scrollVisualLineToTopOfScreen(ijEditor, targetCaretVisualLine)
      } else {
        targetCaretVisualLine = EditorHelper.getVisualLineAtTopOfScreen(ijEditor) - 1
        moved = EditorHelper.scrollVisualLineToBottomOfScreen(ijEditor, targetCaretVisualLine)
      }
      if (moved) {
        // We'll keep the caret at the same position, although that might not be the same line offset as previously
        EditorHelper.getVisibleArea(ijEditor).let { newArea ->
          targetCaretVisualLine = ijEditor.yToVisualLine(yInitialCaret + newArea.y - yPrevious)
        }
      }
    } else {
      EditorHelper.scrollVisualLineToCaretLocation(ijEditor, targetCaretVisualLine)
      targetCaretVisualLine = keepVisualLineInScrollOffset(ijEditor, targetCaretVisualLine)
    }
    val logicalLine = editor.visualLineToBufferLine(targetCaretVisualLine)
    val caretOffset = injector.motion.moveCaretToLineWithStartOfLineOption(editor, logicalLine, caret)
    caret.moveToOffset(caretOffset)
    return true
  }

  override fun scrollLines(editor: VimEditor, lines: Int): Boolean {
    assert(lines != 0) { "lines cannot be 0" }
    val ijEditor = editor.ij
    EditorHelper.scrollVertically(ijEditor, offsetToScrollLines(EditorWindowLayout(ijEditor), lines))
    MotionGroup.moveCaretToView(ijEditor)
    return true
  }

  // The sticky lines panel can hide the line we scroll to wherever we put it, e.g. when the panel grows by a row as we
  // scroll a row, so we scroll more lines until the window moves, or there is nothing left to scroll
  private fun offsetToScrollLines(layout: EditorWindowLayout, lines: Int): Int {
    val direction = lines.sign
    if (layout.isAtScrollLimit(direction)) return layout.offset
    var count = lines
    var previous = layout.view
    while (true) {
      val view = VerticalScroll.scrollLines(layout, layout.view, count)
      if (view == previous) return layout.offset
      val offset = layout.offsetShowing(view)
      if ((offset - layout.offset).sign == direction) return offset
      previous = view
      count += direction
    }
  }

  override fun withTopLineKept(editor: VimEditor, action: () -> Unit) {
    val ijEditor = editor.ij
    val topVisualLine = EditorHelper.getVisualLineAtTopOfScreen(ijEditor)
    val bottomVisualLine = EditorHelper.getVisualLineAtBottomOfScreen(ijEditor)
    val caretWasVisible = ijEditor.caretModel.visualPosition.line in topVisualLine..bottomVisualLine
    val topBufferLine = editor.visualLineToBufferLine(topVisualLine)
    fun topBufferLineY() = ijEditor.visualLineToY(editor.bufferLineToVisualLine(topBufferLine))

    val scrollingModel = ijEditor.scrollingModel
    val viewportY = scrollingModel.visibleAreaOnScrollingFinished.y
    val topBufferLineYBefore = topBufferLineY()
    ijEditor.foldingModel.runBatchFoldingOperation(action, true, false)
    scrollingModel.disableAnimation()
    try {
      EditorHelper.scrollVertically(ijEditor, viewportY + topBufferLineY() - topBufferLineYBefore)
      if (caretWasVisible) scrollCaretIntoView(editor)
    } finally {
      scrollingModel.enableAnimation()
    }
  }

  override fun scrollCurrentLineToDisplayTop(editor: VimEditor, rawCount: Int, start: Boolean): Boolean {
    scrollLineToScreenLocation(editor, ScreenLocation.TOP, rawCount, start)
    return true
  }

  override fun scrollCurrentLineToDisplayMiddle(editor: VimEditor, rawCount: Int, start: Boolean): Boolean {
    scrollLineToScreenLocation(editor, ScreenLocation.MIDDLE, rawCount, start)
    return true
  }

  override fun scrollCurrentLineToDisplayBottom(editor: VimEditor, rawCount: Int, start: Boolean): Boolean {
    scrollLineToScreenLocation(editor, ScreenLocation.BOTTOM, rawCount, start)
    return true
  }

  // Scrolls current or [count] line to given screen location
  // In Vim, [count] refers to a file line, so it's a one-based logical line
  private fun scrollLineToScreenLocation(
    editor: VimEditor,
    screenLocation: ScreenLocation,
    rawCount: Int,
    start: Boolean,
  ) {
    val ijEditor = editor.ij
    val scrollOffset = injector.options(editor).scrolloff
    val visualLine = if (rawCount == 0) {
      editor.primaryCaret().getVisualPosition().line
    } else {
      editor.bufferLineToVisualLine(editor.normalizeLine(rawCount - 1))
    }
    val layout = EditorWindowLayout(ijEditor)
    val target = when (screenLocation) {
      ScreenLocation.TOP -> VerticalScroll.scrollCursorToTop(layout, layout.view, visualLine, scrollOffset)
      ScreenLocation.MIDDLE -> ScrollTarget.Centre(visualLine, atEnd = true)
      ScreenLocation.BOTTOM -> VerticalScroll.scrollCursorToBottom(layout, layout.view, visualLine, scrollOffset)
    }
    EditorHelper.scrollTo(ijEditor, target)
    if (visualLine != editor.primaryCaret().getVisualPosition().line || start) {
      val offset = injector.motion.run {
        if (start) {
          moveCaretToLineStartSkipLeading(editor, editor.visualLineToBufferLine(visualLine))
        } else {
          moveCaretToLineWithSameColumn(editor, editor.visualLineToBufferLine(visualLine), editor.primaryCaret())
        }
      }
      editor.primaryCaret().moveToOffset(offset)
    }
  }

  override fun scrollColumns(editor: VimEditor, columns: Int): Boolean {
    val ijEditor = editor.ij
    val caretVisualPosition = ijEditor.caretModel.visualPosition
    if (columns > 0) {
      // TODO: Don't add columns to visual position. This includes inlays and folds
      var visualColumn = EditorHelper.normalizeVisualColumn(
        ijEditor,
        caretVisualPosition.line,
        EditorHelper.getVisualColumnAtLeftOfDisplay(ijEditor, caretVisualPosition.line) + columns,
        false,
      )

      // If the target column has an inlay preceding it, move passed it. This inlay will have been (incorrectly)
      // included in the simple visual position, so it's ok to step over. If we don't do this, scrollColumnToLeftOfScreen
      // can get stuck trying to make sure the inlay is visible.
      // A better solution is to not use VisualPosition everywhere, especially for arithmetic
      val inlay =
        ijEditor.inlayModel.getInlineElementAt(VisualPosition(caretVisualPosition.line, visualColumn - 1))
      if (inlay != null && !inlay.isRelatedToPrecedingText) {
        visualColumn++
      }
      EditorHelper.scrollColumnToLeftOfScreen(ijEditor, caretVisualPosition.line, visualColumn)
    } else {
      // Don't normalise the rightmost column, or we break virtual space
      val visualColumn =
        EditorHelper.getVisualColumnAtRightOfDisplay(ijEditor, caretVisualPosition.line) + columns
      EditorHelper.scrollColumnToRightOfScreen(ijEditor, caretVisualPosition.line, visualColumn)
    }
    MotionGroup.moveCaretToView(ijEditor)
    return true
  }

  override fun scrollCaretColumnToDisplayLeftEdge(vimEditor: VimEditor): Boolean {
    val editor = vimEditor.ij
    val caretVisualPosition = editor.caretModel.visualPosition
    val scrollOffset = getNormalizedSideScrollOffset(editor)
    // TODO: Should the offset be applied to visual columns? This includes inline inlays and folds
    val column = max(0, caretVisualPosition.column - scrollOffset)
    EditorHelper.scrollColumnToLeftOfScreen(editor, caretVisualPosition.line, column)
    return true
  }

  override fun scrollCaretColumnToDisplayRightEdge(editor: VimEditor): Boolean {
    val ijEditor = editor.ij
    val caretVisualPosition = ijEditor.caretModel.visualPosition
    val scrollOffset = getNormalizedSideScrollOffset(ijEditor)
    // TODO: Should the offset be applied to visual columns? This includes inline inlays and folds
    val column = EditorHelper.normalizeVisualColumn(
      ijEditor,
      caretVisualPosition.line,
      caretVisualPosition.column + scrollOffset,
      false
    )
    EditorHelper.scrollColumnToRightOfScreen(ijEditor, caretVisualPosition.line, column)
    return true
  }

  override fun onScrollOptionChanged(editor: VimEditor) {
    ScrollViewHelper.scrollCaretIntoView(editor.ij)
  }

  private enum class ScreenLocation {
    TOP, MIDDLE, BOTTOM
  }

  companion object {
    // Get the visual line that will be in the same screen relative location as the current caret line, after the screen
    // has been scrolled
    private fun getScrollScreenTargetCaretVisualLine(editor: Editor, rawCount: Int, down: Boolean): Int {
      val visibleArea = EditorHelper.getVisibleArea(editor)
      val caretVisualLine = editor.caretModel.visualPosition.line
      val scrollOption = getScrollOption(editor.vim, rawCount)
      val targetCaretVisualLine = if (scrollOption == 0) {
        // Scroll up/down half window size by default. We can't use line count here because of block inlays
        val offset = if (down) visibleArea.height / 2 else editor.lineHeight - visibleArea.height / 2
        editor.yToVisualLine(editor.visualLineToY(caretVisualLine) + offset)
      } else {
        if (down) caretVisualLine + scrollOption else caretVisualLine - scrollOption
      }
      return editor.vim.normalizeVisualLine(targetCaretVisualLine)
    }

    private fun getScrollOption(editor: VimEditor, rawCount: Int): Int {
      if (rawCount == 0) {
        return injector.options(editor).scroll
      }
      // TODO: This should be reset whenever the window size changes
      injector.options(editor).scroll = rawCount
      return rawCount
    }
  }
}
