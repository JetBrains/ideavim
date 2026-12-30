/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.put

import com.maddyhome.idea.vim.api.BufferPosition
import com.maddyhome.idea.vim.api.ExecutionContext
import com.maddyhome.idea.vim.api.VimCaret
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.api.lineLength
import com.maddyhome.idea.vim.api.moveToMotion
import com.maddyhome.idea.vim.api.shiftLinePushedDown
import com.maddyhome.idea.vim.common.TextRange
import com.maddyhome.idea.vim.state.mode.SelectionType
import com.maddyhome.idea.vim.state.mode.isLine

/** Inserts the put text at one start offset and moves the caret to where the put leaves it */
internal class PutTextInserter(
  private val editor: VimEditor,
  private val context: ExecutionContext,
  private val data: PutData,
  private val platform: VimPutPlatform,
) {
  private val intoLineSelection = data.visualSelection?.typeInEditor?.isLine == true

  class Inserted(val range: TextRange, val caret: VimCaret)

  fun insert(caret: VimCaret, text: String, typeInRegister: SelectionType, startOffset: Int): Inserted {
    val placement = data.caretPlacement(typeInRegister)
    return when (typeInRegister) {
      SelectionType.CHARACTER_WISE -> insertCharacterwise(caret, text, startOffset).placeCaret(placement)
      SelectionType.LINE_WISE -> insertLinewise(caret, text, startOffset, placement)
      SelectionType.BLOCK_WISE -> insertBlockwise(caret, text, startOffset).placeCaret(placement)
    }
  }

  private fun Inserted.placeCaret(placement: PutCaretPlacement): Inserted =
    Inserted(range, caret.moveAfterPut(editor, placement, range.startOffset, range.endOffset))

  private fun insertCharacterwise(caret: VimCaret, text: String, startOffset: Int): Inserted {
    val insertedText = text.repeat(data.count)
    val updated = injector.changeGroup.insertText(editor, caret.moveToOffset(startOffset), insertedText)
    return Inserted(indentIfNeeded(startOffset, startOffset + insertedText.length), updated)
  }

  private fun insertLinewise(
    caret: VimCaret,
    text: String,
    startOffset: Int,
    placement: PutCaretPlacement,
  ): Inserted {
    val overlappedCarets = editor.carets()
      .filter { it.offset == startOffset && it != caret }
      .map { it.moveToMotion(injector.motion.getHorizontalMotion(editor, it, 1, true)) }

    // The caret is placed before the overlapped carets come back
    val inserted = insertCharacterwise(caret, text, startOffset).placeCaret(placement)
    val startLine = editor.offsetToBufferPosition(startOffset).line
    injector.shiftLinePushedDown(editor, startLine, text.getLineBreakCount() * data.count)

    overlappedCarets.forEach { it.moveToMotion(injector.motion.getHorizontalMotion(editor, it, -1, true)) }
    return inserted
  }

  private fun insertBlockwise(caret: VimCaret, text: String, startOffset: Int): Inserted {
    val startPosition = editor.offsetToBufferPosition(startOffset)
    val column = if (intoLineSelection) 0 else startPosition.column
    val segments = text.split('\n')
    val width = segments.maxOf { it.length }

    var updated = appendMissingLines(caret, startPosition.line + text.getLineBreakCount() + 1)
    var endOffset = startOffset
    // Empty segments are skipped and don't take a line
    segments.filter { it.isNotEmpty() }.forEachIndexed { index, segment ->
      val line = startPosition.line + index
      val padded = segment.padEnd(width)
      val firstCopy = if (column != 0 && column < editor.lineLength(line)) padded else segment
      val pad = injector.engineEditorHelper.pad(editor, line, column)

      val insertOffset = editor.bufferPositionToOffset(BufferPosition(line, column))
      val insertedText = firstCopy + padded.repeat(data.count - 1)
      updated = injector.changeGroup.insertText(editor, updated.moveToOffset(insertOffset), insertedText)
      endOffset += insertedText.length

      if (intoLineSelection) {
        updated = injector.changeGroup.insertText(editor, updated.moveToOffset(endOffset), "\n")
        ++endOffset
      } else if (pad.isNotEmpty()) {
        updated = injector.changeGroup.insertText(editor, updated.moveToOffset(insertOffset), pad)
        endOffset += pad.length
      }
    }
    return Inserted(indentIfNeeded(startOffset, endOffset), updated)
  }

  private fun appendMissingLines(caret: VimCaret, neededLineCount: Int): VimCaret {
    var updated = caret
    repeat(neededLineCount - editor.nativeLineCount()) {
      updated = injector.changeGroup.insertText(editor, updated.moveToOffset(editor.fileSize().toInt()), "\n")
    }
    return updated
  }

  private fun indentIfNeeded(startOffset: Int, endOffset: Int): TextRange {
    val range = TextRange(startOffset, endOffset)
    if (!data.indent) return range
    return TextRange(startOffset, platform.indentLines(editor, context, range))
  }
}

// This is taken from StringUtil of IntelliJ IDEA
private fun CharSequence.getLineBreakCount(): Int {
  var count = 0
  var i = 0
  while (i < length) {
    val c = this[i]
    if (c == '\n') {
      count++
    } else if (c == '\r') {
      if (i + 1 < length && this[i + 1] == '\n') {
        i++
      }
      count++
    }
    i++
  }
  return count
}
