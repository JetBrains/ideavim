/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.group.copy

import com.maddyhome.idea.vim.VimPlugin.getNotifications
import com.maddyhome.idea.vim.api.ExecutionContext
import com.maddyhome.idea.vim.api.VimCaret
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.helper.EngineStringHelper
import com.maddyhome.idea.vim.helper.VimLockLabel
import com.maddyhome.idea.vim.newapi.ij
import com.maddyhome.idea.vim.put.PutData
import com.maddyhome.idea.vim.put.VimPut
import com.maddyhome.idea.vim.put.VimPutService

internal class PutGroup : VimPut {
  private val put = VimPutService(IjPutPlatform())

  @VimLockLabel.SelfSynchronized
  override fun putText(
    editor: VimEditor,
    context: ExecutionContext,
    data: PutData,
    updateVisualMarks: Boolean,
    modifyRegister: Boolean,
  ): Boolean {
    val pasted = put.putText(editor, context, data, updateVisualMarks, modifyRegister)
    if (pasted) suggestControlCharsEditorIfNeeded(editor, data)
    return pasted
  }

  @VimLockLabel.SelfSynchronized
  override fun putTextForCaret(
    editor: VimEditor,
    caret: VimCaret,
    context: ExecutionContext,
    data: PutData,
    updateVisualMarks: Boolean,
    modifyRegister: Boolean,
  ): Boolean = put.putTextForCaret(editor, caret, context, data, updateVisualMarks, modifyRegister)

  /** After a paste, suggest the control-chars editor if the pasted text contains control characters. */
  private fun suggestControlCharsEditorIfNeeded(editor: VimEditor, data: PutData) {
    if (editor.getVirtualBufferKind() != null) return // the user is already editing in a virtual buffer
    val text = data.textData?.rawText ?: return
    if (!EngineStringHelper.containsControlCharacters(text)) return
    val project = editor.ij.project ?: return
    getNotifications(project).notifyControlCharactersPasted()
  }
}
