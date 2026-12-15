/*
 * Copyright 2003-2023 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.api

import com.maddyhome.idea.vim.common.Graphemes
import com.maddyhome.idea.vim.common.TextRange
import java.nio.CharBuffer

// TODO: [visual] try to remove all uses of visual line/position. This is an IntelliJ concept
interface EngineEditorHelper {
  // Keep it for now. See the IJ implementation, there are some hacks regarding that
  fun amountOfInlaysBeforeVisualPosition(editor: VimEditor, pos: VimVisualPosition): Int
  fun getVisualLineAtTopOfScreen(editor: VimEditor): Int
  fun getVisualLineAtBottomOfScreen(editor: VimEditor): Int

  /**
   * Return the approximate width, in columns, of the editor surface
   *
   * This is used for calculating the usable editor width, for editor features such as horizontal scrolling.
   */
  fun getApproximateScreenWidth(editor: VimEditor): Int

  /**
   * Return the approximate width, in columns, of the output panel for a given editor
   *
   * This value is the approximate number of columns that can be displayed in the output panel for an editor. It will be
   * greater than the value returned by [getApproximateScreenWidth], which is the number of editor columns in what Vim
   * calls a "screen". That value does not include the space taken up by the editor gutter and other components, and if
   * used for the output panel will leave a gap on the right-hand side of the panel.
   */
  fun getApproximateOutputPanelWidth(editor: VimEditor): Int
  fun handleWithReadonlyFragmentModificationHandler(editor: VimEditor, exception: java.lang.Exception)
  fun pad(editor: VimEditor, line: Int, to: Int): String
  fun inlayAwareOffsetToVisualPosition(editor: VimEditor, offset: Int): VimVisualPosition
  fun createRangeMarker(editor: VimEditor, startOffset: Int, endOffset: Int): VimRangeMarker

  fun getVisualLineLength(editor: VimEditor, visualLine: Int): Int
  fun normalizeVisualColumn(editor: VimEditor, visualLine: Int, col: Int, allowEnd: Boolean): Int
}

fun VimEditor.endsWithNewLine(): Boolean {
  val textLength = this.fileSize().toInt()
  if (textLength == 0) return false
  return this.text()[textLength - 1] == '\n'
}

fun VimEditor.getLeadingCharacterOffset(line: Int, col: Int = 0): Int {
  val start = getLineStartOffset(line) + col
  val end = getLineEndOffset(line)
  val chars = text()
  var pos = end
  for (offset in start until end) {
    if (offset >= chars.length) {
      break
    }
    if (!Character.isWhitespace(chars[offset])) {
      pos = offset
      break
    }
  }
  return pos
}

fun VimEditor.getLeadingWhitespace(line: Int): String {
  val start = getLineStartOffset(line)
  val end = getLeadingCharacterOffset(line)
  return text().subSequence(start, end).toString()
}

/**
 * Ensures that the supplied column number for the given buffer line is within the range 0 (incl) and the
 * number of columns in the line (excl).
 *
 * @param line     The buffer line number
 * @param col      The column number to normalize
 * @param allowEnd True if newline allowed
 * @return The normalized column number
 */
fun VimEditor.normalizeColumn(line: Int, col: Int, allowEnd: Boolean): Int {
  return (lineLength(line) - if (allowEnd) 0 else 1).coerceIn(0..col)
}

/**
 * Gets the number of characters on the specified buffer line. This will be different from the number of visual
 * characters if there are "real" tabs in the line.
 *
 * @return The number of characters in the specified line
 */
fun VimEditor.lineLength(line: Int): Int {
  return if (lineCount() == 0) {
    0
  } else {
    offsetToBufferPosition(getLineEndOffset(line)).column.coerceAtLeast(0)
  }
}

/**
 * Converts a visual line number to a buffer line number.
 *
 * @param visualLine   The visual line number to convert
 * @return The buffer line number
 */
fun VimEditor.visualLineToBufferLine(visualLine: Int): Int {
  val bufferLine: Int = visualPositionToBufferPosition(VimVisualPosition(visualLine, 0)).line
  return normalizeLine(bufferLine)
}

/**
 * Ensures that the supplied buffer line is within the range 0 (incl) and the number of buffer lines in the file (excl).
 *
 * @param line   The buffer line number to normalize
 * @return The normalized buffer line number
 */
fun VimEditor.normalizeLine(line: Int): Int {
  return line.coerceIn(0 until lineCount().coerceAtLeast(1))
}

/**
 * Ensures that the supplied offset for the given buffer line is within the range for the line. If allowEnd is true, the
 * range will allow for the offset to be one past the last character on the line.
 *
 * @param line     The buffer line number
 * @param offset   The offset to normalize
 * @param allowEnd true if the offset can be one past the last character on the line, false if not
 * @return The normalized column number
 */
fun VimEditor.normalizeOffset(line: Int, offset: Int, allowEnd: Boolean): Int {
  if (fileSize() == 0L) {
    return 0
  }
  val min: Int = getLineStartOffset(line)
  val max: Int = getLineEndOffset(line, allowEnd)
  return offset.coerceIn(min..max)
}

/**
 * Returns the offset of the end of the requested line.
 *
 * @param line     The buffer line to get the end offset for
 * @param allowEnd True include newline
 * @return 0 if line is &lt 0, file size of line is bigger than file, else the end offset for the line
 */
fun VimEditor.getLineEndOffset(line: Int, allowEnd: Boolean): Int {
  return if (line < 0) {
    0
  } else if (line >= lineCount()) {
    fileSize().toInt()
  } else {
    val startOffset: Int = getLineStartOffset(line)
    val endOffset: Int = getLineEndOffset(line)

    if (startOffset == endOffset || allowEnd) {
      endOffset
    } else {
      Graphemes.prev(text(), endOffset) ?: endOffset
    }
  }
}

fun VimEditor.normalizeOffset(offset: Int, allowEnd: Boolean = true): Int {
  var myOffset = offset
  if (myOffset <= 0) {
    myOffset = 0
  }
  val textLength: Int = text().length
  if (myOffset > textLength) {
    myOffset = textLength
  }
  val line: Int = offsetToBufferPosition(myOffset).line
  return normalizeOffset(line, myOffset, allowEnd)
}

/**
 * Ensures that the supplied visual line is within the range 0 (incl) and the number of visual lines in the file
 * (excl).
 *
 * @param visualLine   The visual line number to normalize
 * @return The normalized visual line number
 */
fun VimEditor.normalizeVisualLine(visualLine: Int): Int {
  return visualLine.coerceIn(0 until getVisualLineCount().coerceAtLeast(1))
}

/**
 * Gets the number of visible lines in the editor. This will less than the actual number of lines in the file
 * if there are any collapsed folds.
 *
 * @return The number of visible lines in the file
 */
fun VimEditor.getVisualLineCount(): Int {
  val count = lineCount()
  return if (count == 0) 0 else this.bufferLineToVisualLine(count - 1) + 1
}

fun VimEditor.getLineStartForOffset(offset: Int): Int {
  val pos = offsetToBufferPosition(normalizeOffset(offset, true))
  return getLineStartOffset(pos.line)
}

/**
 * Gets the offset of the end of the line containing the supplied offset
 *
 * @param offset The offset within the line
 * @return The offset of the line end
 */
fun VimEditor.getLineEndForOffset(offset: Int): Int {
  val pos = offsetToBufferPosition(normalizeOffset(offset, true))
  return getLineEndOffset(pos.line)
}

/**
 * Gets a string representation of the file for the supplied offset range
 *
 * @param start  The starting offset (inclusive)
 * @param end    The ending offset (exclusive)
 * @return The string, never null but empty if start == end
 */
fun VimEditor.getText(start: Int, end: Int): String {
  if (start == end) return ""
  val documentChars: CharSequence = text()
  return documentChars.subSequence(normalizeOffset(start), normalizeOffset(end)).toString()
}

fun VimEditor.getText(range: TextRange): String {
  val len = range.size()
  return if (len == 1) {
    val start = range.startOffset
    val end = range.endOffset
    getText(start, end)
  } else {
    val res = StringBuilder()
    val max = range.maxLength
    for (i in 0 until len) {
      if (i > 0 && res.isNotEmpty() && res[res.length - 1] != '\n') {
        res.append('\n')
      }
      val start = range.startOffsets[i]
      val end = range.endOffsets[i]
      val line = getText(start, end)
      if (line.isEmpty()) {
        repeat(max) { res.append(' ') }
      } else {
        res.append(line)
      }
    }
    res.toString()
  }
}

fun VimEditor.getOffset(line: Int, column: Int): Int {
  return bufferPositionToOffset(BufferPosition(line, column))
}

fun VimEditor.getLineBuffer(line: Int): CharBuffer {
  val start: Int = getLineStartOffset(line)
  return CharBuffer.wrap(text(), start, start + getLineEndOffset(line, true) - getLineStartOffset(line))
}

fun VimEditor.anyNonWhitespace(offset: Int, dir: Int): Boolean {
  val start: Int
  val end: Int
  val fileSize = fileSize().toInt()
  if (dir > 0) {
    start = offset.coerceAtMost(fileSize - 1)
    end = getLineEndForOffset(offset).coerceAtMost(fileSize - 1)
  } else {
    start = getLineStartForOffset(offset)
    // Do not coerce to 0. At offset 0 there is nothing before the caret, and the range 0..-1 is correctly empty,
    // while 0..0 would inspect the character *under* the caret
    end = offset - 1
  }
  val chars: CharSequence = text()
  for (i in start..end) {
    if (!Character.isWhitespace(chars[i])) {
      return true
    }
  }
  return false
}

fun VimEditor.isLineEmpty(line: Int, allowBlanks: Boolean): Boolean {
  val chars: CharSequence = text()
  if (chars.isEmpty()) return true
  var offset: Int = getLineStartOffset(line)
  if (offset >= chars.length || chars[offset] == '\n') {
    return true
  } else if (allowBlanks) {
    while (offset < chars.length) {
      if (chars[offset] == '\n') {
        return true
      } else if (!Character.isWhitespace(chars[offset])) {
        return false
      }
      offset++
    }
  }
  return false
}

fun VimEditor.coerceOffset(offset: Int): Int {
  if (offset < 0) return 0
  if (offset > this.fileSize()) return this.fileSize().toInt()
  return offset
}

fun VimFoldRegion.isSingleLine(editor: VimEditor): Boolean =
  editor.offsetToBufferPosition(startOffset).line == editor.offsetToBufferPosition(endOffset).line

fun VimEditor.getCollapsedSingleLineFoldHiding(offset: Int): VimFoldRegion? =
  getCollapsedFoldRegionAtOffset(offset)?.takeIf { offset > it.startOffset && it.isSingleLine(this) }

fun VimEditor.getCollapsedSingleLineFoldStartingAt(offset: Int): VimFoldRegion? =
  getCollapsedFoldRegionAtOffset(offset)?.takeIf { offset == it.startOffset && it.isSingleLine(this) }

fun VimEditor.offsetAfterCharacterAt(offset: Int): Int =
  getCollapsedSingleLineFoldStartingAt(offset)?.endOffset ?: (offset + 1)

fun VimEditor.moveToSingleLineFoldStart(offset: Int): Int =
  getCollapsedSingleLineFoldHiding(offset)?.startOffset ?: offset

fun VimEditor.skipPastSingleLineFold(offset: Int): Int =
  getCollapsedSingleLineFoldHiding(offset)?.endOffset ?: offset

/**
 * The buffer line where a fold visually starts when collapsed.
 *
 * IDE structural folds often place [VimFoldRegion.startOffset] on the first hidden character (e.g. the
 * body line after `{`), while manual `zf` folds place it on the first line of the selected region.
 * We detect the visual header by probing which line's offsets are associated with this fold region.
 */
fun VimFoldRegion.getVisualStartLine(editor: VimEditor): Int {
  val startLine = editor.offsetToBufferPosition(startOffset).line
  val lineStart = editor.getLineStartOffset(startLine)

  if (startOffset > lineStart) {
    return startLine
  }

  if (startLine == 0) {
    return 0
  }

  val prevLine = startLine - 1
  return detectVisualStartLine(editor, prevLine, startLine, lineStart)
}

private fun VimFoldRegion.detectVisualStartLine(
  editor: VimEditor,
  prevLine: Int,
  startLine: Int,
  startLineStart: Int,
): Int {
  fun matchesThisFold(offset: Int): Boolean {
    if (offset < 0 || offset >= editor.fileSize()) return false
    return editor.getFoldRegionsAtOffset(offset).any { fold ->
      fold.startOffset == startOffset && fold.endOffset == endOffset
    }
  }

  val prevLineStart = editor.getLineStartOffset(prevLine)
  val prevLineEndOffset = (editor.getLineEndOffset(prevLine) - 1).coerceAtLeast(prevLineStart)

  if (matchesThisFold(prevLineEndOffset)) {
    return prevLine
  }

  if (matchesThisFold(startLineStart)) {
    return startLine
  }

  return prevLine
}

interface VimRangeMarker {
  val startOffset: Int
  val endOffset: Int
  val isValid: Boolean

  fun dispose()
}
