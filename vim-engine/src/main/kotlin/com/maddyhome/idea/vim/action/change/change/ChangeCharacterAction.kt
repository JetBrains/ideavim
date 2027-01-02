/*
 * Copyright 2003-2023 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */
package com.maddyhome.idea.vim.action.change.change

import com.intellij.vim.annotations.CommandOrMotion
import com.intellij.vim.annotations.Mode
import com.maddyhome.idea.vim.api.ExecutionContext
import com.maddyhome.idea.vim.api.VimCaret
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.api.VimMarkService
import com.maddyhome.idea.vim.api.getLeadingWhitespace
import com.maddyhome.idea.vim.api.getLineEndForOffset
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.api.offsetAfterCharacterAt
import com.maddyhome.idea.vim.command.Argument
import com.maddyhome.idea.vim.command.Command
import com.maddyhome.idea.vim.command.OperatorArguments
import com.maddyhome.idea.vim.common.TextRange
import com.maddyhome.idea.vim.handler.ChangeEditorActionHandler
import com.maddyhome.idea.vim.helper.fillVirtualSpace
import com.maddyhome.idea.vim.state.KeyHandlerState
import kotlin.math.max

@CommandOrMotion(
  keys = ["r"],
  modes = [Mode.NORMAL],
  description = "Replace [count] characters under and after the cursor with {char}."
)
class ChangeCharacterAction : ChangeEditorActionHandler.ForEachCaret() {
  override val type: Command.Type = Command.Type.CHANGE
  override val argumentType: Argument.Type = Argument.Type.CHARACTER

  override fun onStartWaitingForArgument(editor: VimEditor, context: ExecutionContext, keyState: KeyHandlerState) {
    editor.isReplaceCharacter = true
  }

  override fun execute(
    editor: VimEditor,
    caret: VimCaret,
    context: ExecutionContext,
    argument: Argument?,
    operatorArguments: OperatorArguments,
  ): Boolean {
    return argument is Argument.Character && changeCharacter(
      editor,
      caret,
      operatorArguments.count1,
      argument.character
    )
  }
}

/**
 * Replaces the next [count] characters with [ch]. A collapsed single-line fold counts as one character.
 *
 * @return false if the line has fewer than [count] characters from the caret
 */
private fun changeCharacter(editor: VimEditor, vimCaret: VimCaret, count: Int, ch: Char): Boolean {
  val caret = vimCaret.fillVirtualSpace(count)
  val startOffset = caret.offset
  val range = TextRange(startOffset, editor.offsetAfterCharacters(startOffset, count))
  if (range.endOffset > editor.getLineEndForOffset(startOffset)) {
    return false
  }

  if (ch == '\n') {
    editor.replaceWithNewLine(caret, range, count)
  } else {
    editor.replaceCharacters(caret, range, count, ch.toString().repeat(count))
    // Vim leaves the caret on the last replaced character, see `:h r`
    caret.moveToInlayAwareOffset(startOffset + count - 1)
  }
  return true
}

private fun VimEditor.replaceWithNewLine(caret: VimCaret, range: TextRange, count: Int) {
  val indent = getLeadingWhitespace(offsetToBufferPosition(range.startOffset).line)
  replaceCharacters(caret, range, count, "\n")
  val newLineStart = range.startOffset + 1
  injector.changeGroup.insertText(this, caret, newLineStart, indent)
  // Vim breaks the line in Insert mode, which leaves the '^ mark
  injector.markService.setMark(caret, VimMarkService.INSERT_EXIT_MARK, newLineStart + indent.length)
  caret.moveToInlayAwareOffset(range.startOffset + max(indent.length, 1))
}

private fun VimEditor.replaceCharacters(caret: VimCaret, range: TextRange, count: Int, text: String) {
  val coversFold = range.endOffset - range.startOffset > count
  if (coversFold) {
    // Replacing the whole range of a fold keeps the fold, and its old placeholder would hide the new text
    injector.application.runWriteAction { deleteString(range) }
    injector.changeGroup.replaceText(this, caret, range.startOffset, range.startOffset, text)
  } else {
    injector.changeGroup.replaceText(this, caret, range.startOffset, range.endOffset, text)
  }
}

private fun VimEditor.offsetAfterCharacters(offset: Int, count: Int): Int {
  var endOffset = offset
  repeat(count) { endOffset = offsetAfterCharacterAt(endOffset) }
  return endOffset
}
