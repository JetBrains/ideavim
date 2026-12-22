/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.put

import com.maddyhome.idea.vim.api.BufferPosition
import com.maddyhome.idea.vim.api.MutableVimEditor
import com.maddyhome.idea.vim.api.VimCaret
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.api.getLineEndOffset
import com.maddyhome.idea.vim.api.getText
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.api.isLineEmpty
import com.maddyhome.idea.vim.api.offsetAfterCharacterAt
import com.maddyhome.idea.vim.common.TextRange
import com.maddyhome.idea.vim.helper.VimLockLabel
import com.maddyhome.idea.vim.state.mode.SelectionType
import com.maddyhome.idea.vim.state.mode.isBlock
import com.maddyhome.idea.vim.state.mode.isChar
import com.maddyhome.idea.vim.state.mode.isLine
import kotlin.math.min

/** The offsets the text is put at, one for each insertion. Adds the line breaks the put text needs */
object PutStartOffsets {
  @VimLockLabel.SelfSynchronized
  fun compute(
    editor: VimEditor,
    caret: VimCaret,
    typeInRegister: SelectionType,
    data: PutData,
    blockArea: VisualBlockArea?,
  ): List<Int> {
    val typeInEditor = data.visualSelection?.typeInEditor
    return when {
      typeInEditor != null -> inVisualSelection(editor, caret, typeInRegister, typeInEditor, data, blockArea)
      data.insertTextBeforeCaret -> listOf(beforeCaret(editor, caret, typeInRegister))
      else -> listOf(afterCaret(editor, caret, typeInRegister, data))
    }
  }

  private fun inVisualSelection(
    editor: VimEditor,
    caret: VimCaret,
    typeInRegister: SelectionType,
    typeInEditor: SelectionType,
    data: PutData,
    blockArea: VisualBlockArea?,
  ): List<Int> = when {
    typeInEditor.isChar && typeInRegister.isLine -> {
      insertLineBreak(editor, caret, caret.offset)
      listOf(caret.offset + 1)
    }
    typeInEditor.isBlock -> inBlockSelection(editor, caret, typeInRegister, data, checkNotNull(blockArea))
    typeInEditor.isLine -> listOf(inLineSelection(editor, caret))
    else -> listOf(caret.offset)
  }

  private fun inBlockSelection(
    editor: VimEditor,
    caret: VimCaret,
    typeInRegister: SelectionType,
    data: PutData,
    area: VisualBlockArea,
  ): List<Int> = when (typeInRegister) {
    SelectionType.LINE_WISE -> listOf(linesAroundBlock(editor, caret, data, area))
    SelectionType.CHARACTER_WISE -> (area.lastLine downTo area.firstLine)
      .map { editor.bufferPositionToOffset(BufferPosition(it, area.startColumn)) }
    SelectionType.BLOCK_WISE -> listOf(editor.bufferPositionToOffset(BufferPosition(area.firstLine, area.startColumn)))
  }

  private fun linesAroundBlock(editor: VimEditor, caret: VimCaret, data: PutData, area: VisualBlockArea): Int {
    if (data.insertTextBeforeCaret) {
      return editor.getLineStartOffset(area.firstLine.coerceAtMost(editor.lineCount() - 1))
    }
    val lineEnd = editor.getLineEndOffset(area.lastLine.coerceAtMost(editor.lineCount() - 1), true)
    insertLineBreak(editor, caret, lineEnd)
    return lineEnd + 1
  }

  private fun inLineSelection(editor: VimEditor, caret: VimCaret): Int {
    val fileSize = editor.fileSize().toInt()
    val endsWithoutLineBreak = fileSize > 0 && editor.getText(TextRange(fileSize - 1, fileSize))[0] != '\n'
    if (caret.offset != fileSize || !endsWithoutLineBreak) return caret.offset
    insertLineBreak(editor, caret, caret.offset)
    return caret.offset + 1
  }

  private fun beforeCaret(editor: VimEditor, caret: VimCaret, typeInRegister: SelectionType): Int =
    if (typeInRegister.isLine) injector.motion.moveCaretToCurrentLineStart(editor, caret) else caret.offset

  private fun afterCaret(editor: VimEditor, caret: VimCaret, typeInRegister: SelectionType, data: PutData): Int {
    val line = lineToPutAt(editor, caret, data, typeInRegister)
    val startOffset = if (typeInRegister.isLine) {
      nextToLine(editor, caret, line, data)
    } else {
      afterCharacter(editor, caret, line)
    }
    return min(startOffset, editor.text().length)
  }

  private fun nextToLine(editor: VimEditor, caret: VimCaret, line: Int, data: PutData): Int {
    var startOffset = if (data.putBeforeLine) {
      injector.motion.moveCaretToLineStart(editor, line)
    } else {
      min(editor.text().length, injector.motion.moveCaretToLineEnd(editor, line, true) + 1)
    }
    // At the end of a notebook cell the next symbol is a guard,
    // so we add a newline to be able to paste. Fixes VIM-2577
    if (startOffset > 0 && editor.document.getOffsetGuard(startOffset) != null) {
      insertLineBreak(editor, caret, startOffset - 1)
    }
    if (startOffset > 0 && startOffset == editor.text().length && editor.text()[startOffset - 1] != '\n') {
      insertLineBreak(editor, caret, startOffset)
      startOffset++
    }
    return startOffset
  }

  private fun afterCharacter(editor: VimEditor, caret: VimCaret, line: Int): Int =
    if (editor.isLineEmpty(line, false)) caret.offset else editor.offsetAfterCharacterAt(caret.offset)

  private fun lineToPutAt(editor: VimEditor, caret: VimCaret, data: PutData, typeInRegister: SelectionType): Int {
    val line = if (data.putToLine < 0) caret.getBufferPosition().line else data.putToLine
    if (!typeInRegister.isLine || data.putBeforeLine || !data.putAfterClosedFold) return line
    val foldRegion = editor.getCollapsedFoldRegionAtVisualStartLine(line) ?: return line
    return editor.offsetToBufferPosition(foldRegion.endOffset - 1).line
  }

  private fun insertLineBreak(editor: VimEditor, caret: VimCaret, offset: Int) {
    injector.application.runWriteAction { (editor as MutableVimEditor).insertText(caret, offset, "\n") }
  }
}
