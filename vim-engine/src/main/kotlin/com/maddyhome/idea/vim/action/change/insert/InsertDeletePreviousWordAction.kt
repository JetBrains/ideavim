/*
 * Copyright 2003-2023 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */
package com.maddyhome.idea.vim.action.change.insert

import com.intellij.vim.annotations.CommandOrMotion
import com.intellij.vim.annotations.Mode
import com.maddyhome.idea.vim.api.ExecutionContext
import com.maddyhome.idea.vim.api.VimCaret
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.api.moveToSingleLineFoldStart
import com.maddyhome.idea.vim.command.Argument
import com.maddyhome.idea.vim.command.Command
import com.maddyhome.idea.vim.command.CommandFlags
import com.maddyhome.idea.vim.command.OperatorArguments
import com.maddyhome.idea.vim.common.TextRange
import com.maddyhome.idea.vim.handler.ChangeEditorActionHandler
import com.maddyhome.idea.vim.handler.Motion.AbsoluteOffset
import com.maddyhome.idea.vim.helper.deleteWordInVirtualSpace
import com.maddyhome.idea.vim.helper.enumSetOf
import com.maddyhome.idea.vim.state.mode.SelectionType
import java.util.*

@CommandOrMotion(
  keys = ["<C-W>"],
  modes = [Mode.INSERT],
  description = "In Insert mode, delete the word before the cursor."
)
class InsertDeletePreviousWordAction : ChangeEditorActionHandler.ForEachCaret() {
  override val type: Command.Type = Command.Type.INSERT

  override val flags: EnumSet<CommandFlags> = enumSetOf(CommandFlags.FLAG_CLEAR_STROKES)

  override fun execute(
    editor: VimEditor,
    caret: VimCaret,
    context: ExecutionContext,
    argument: Argument?,
    operatorArguments: OperatorArguments,
  ): Boolean {
    return insertDeletePreviousWord(editor, context, caret)
  }
}

// TODO This behavior should be configured via the `backspace` option
private fun insertDeletePreviousWord(editor: VimEditor, context: ExecutionContext, caret: VimCaret): Boolean {
  if (editor.insertMode && caret.deleteWordInVirtualSpace()) return true
  val deleteTo: Int = if (caret.getBufferPosition().column == 0) {
    caret.offset - 1
  } else {
    var pointer = caret.offset - 1
    val chars = editor.text()
    while (pointer >= 0 && chars[pointer] == ' ' && chars[pointer] != '\n') {
      pointer--
    }
    if (chars[pointer] == '\n') {
      pointer + 1
    } else {
      val motion = injector.motion.findOffsetOfNextWord(editor, pointer + 1, -1, false)
      if (motion is AbsoluteOffset) {
        editor.moveToSingleLineFoldStart(motion.offset)
      } else {
        return false
      }
    }
  }
  if (deleteTo < 0) {
    return false
  }
  val range = TextRange(deleteTo, caret.offset)
  if (editor.insertMode) {
    injector.changeGroup.deleteRange(editor, context, caret, range, SelectionType.CHARACTER_WISE, true)
  } else {
    replaceModeBackspaceOverEachCharacter(editor, caret, range)
  }
  return true
}

private fun replaceModeBackspaceOverEachCharacter(editor: VimEditor, caret: VimCaret, range: TextRange) {
  for (offset in (range.startOffset..<range.endOffset).reversed()) {
    replaceModeBackspace(editor, caret, offset)
  }
}
