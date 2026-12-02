/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.group.copy

import com.intellij.codeInsight.editorActions.TextBlockTransferable
import com.intellij.openapi.editor.CaretStateTransferableData
import com.intellij.openapi.editor.Document
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.RawText
import com.intellij.openapi.editor.ex.EditorEx
import com.intellij.openapi.editor.ex.util.EditorUtil
import com.intellij.openapi.editor.impl.EditorId
import com.intellij.openapi.editor.impl.findEditorOrNull
import com.intellij.openapi.util.TextRange
import com.maddyhome.idea.vim.group.onEdt
import com.maddyhome.idea.vim.put.PutCaretPlacement
import kotlin.math.min

internal class PasteRemoteApiImpl : PasteRemoteApi {
  override suspend fun paste(
    editorId: EditorId,
    text: String,
    offset: Int,
    caretPlacement: PutCaretPlacement,
    isInsertMode: Boolean,
  ): PastedText? = onEdt {
    val editor = editorId.findEditorOrNull() ?: return@onEdt null
    if (ClipboardlessPaste.isTextTakenFromClipboard()) return@onEdt null
    val insertHandler = ClipboardlessPaste.findInsertHandler() ?: return@onEdt null

    editor.caretModel.removeSecondaryCarets()
    editor.caretModel.moveToOffset(offset)
    editor.putUserData(EditorEx.LAST_PASTED_REGION, null)
    // A single range, so the text isn't reshaped to the carets of the editor
    val caretState = CaretStateTransferableData(intArrayOf(0), intArrayOf(text.length))
    val content = TextBlockTransferable(text, listOf(caretState), RawText(text))
    ClipboardlessPaste.paste(editor, EditorUtil.getEditorDataContext(editor), content, insertHandler)

    val pasted = editor.getUserData(EditorEx.LAST_PASTED_REGION) ?: TextRange(offset, offset + text.length)
    editor.caretModel.moveToOffset(editor.document.caretOffset(caretPlacement, pasted, isInsertMode))
    PastedText(editor.positionOf(pasted.startOffset), editor.positionOf(pasted.endOffset - 1))
  }

  private fun Document.caretOffset(placement: PutCaretPlacement, pasted: TextRange, isInsertMode: Boolean): Int {
    return when (placement) {
      PutCaretPlacement.START -> pasted.startOffset
      PutCaretPlacement.START_SKIP_LEADING -> leadingCharacterOffset(getLineNumber(pasted.startOffset))
      PutCaretPlacement.BEFORE_END -> pasted.endOffset - 1
      PutCaretPlacement.AFTER_END -> pasted.endOffset + 1
      PutCaretPlacement.END_WITHIN_LINE -> {
        val lineEnd = getLineEndOffset(getLineNumber(pasted.endOffset - 1))
        min(pasted.endOffset, if (isInsertMode) lineEnd else lineEnd - 1)
      }
    }.coerceIn(0, textLength)
  }

  private fun Document.leadingCharacterOffset(line: Int): Int {
    val lineEnd = getLineEndOffset(line)
    val lineChars = getLineStartOffset(line) until lineEnd
    return lineChars.firstOrNull { !Character.isWhitespace(charsSequence[it]) } ?: lineEnd
  }

  private fun Editor.positionOf(offset: Int): PastedPosition {
    val line = document.getLineNumber(offset)
    return PastedPosition(line, offset - document.getLineStartOffset(line))
  }
}
