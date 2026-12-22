/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.put

import com.maddyhome.idea.vim.api.VimCaret
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.api.getLineEndForOffset
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.state.mode.Mode
import com.maddyhome.idea.vim.state.mode.SelectionType
import com.maddyhome.idea.vim.state.mode.isBlock
import com.maddyhome.idea.vim.state.mode.isLine
import kotlin.math.min

fun PutData.caretPlacement(typeInRegister: SelectionType): PutCaretPlacement {
  val intoLineSelection = visualSelection?.typeInEditor?.isLine == true
  return when {
    caretAfterInsertedText && (typeInRegister.isLine || intoLineSelection) -> PutCaretPlacement.AFTER_END
    caretAfterInsertedText -> PutCaretPlacement.END_WITHIN_LINE
    typeInRegister.isLine -> PutCaretPlacement.START_SKIP_LEADING
    typeInRegister.isBlock || intoLineSelection -> PutCaretPlacement.START
    else -> PutCaretPlacement.BEFORE_END
  }
}

fun VimCaret.moveAfterPut(editor: VimEditor, placement: PutCaretPlacement, startOffset: Int, endOffset: Int): VimCaret =
  when (placement) {
    PutCaretPlacement.START -> moveToOffset(startOffset)
    PutCaretPlacement.START_SKIP_LEADING -> {
      val atStart = moveToOffset(startOffset)
      atStart.moveToOffset(injector.motion.moveCaretToCurrentLineStartSkipLeading(editor, atStart))
    }
    PutCaretPlacement.BEFORE_END -> moveToOffset(endOffset - 1)
    PutCaretPlacement.AFTER_END -> moveToOffset(endOffset + 1)
    PutCaretPlacement.END_WITHIN_LINE -> moveToOffset(min(endOffset, lastCaretOffsetOfLine(editor, endOffset - 1)))
  }

private fun lastCaretOffsetOfLine(editor: VimEditor, offset: Int): Int {
  val lineEnd = editor.getLineEndForOffset(offset)
  // it's not possible to place a caret at the end of the line in any mode except insert
  return if (editor.mode is Mode.INSERT) lineEnd else lineEnd - 1
}
