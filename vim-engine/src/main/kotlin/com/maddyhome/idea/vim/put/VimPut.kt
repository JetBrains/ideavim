/*
 * Copyright 2003-2023 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.put

import com.maddyhome.idea.vim.api.ExecutionContext
import com.maddyhome.idea.vim.api.VimCaret
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.helper.VimLockLabel
import com.maddyhome.idea.vim.state.mode.SelectionType

interface VimPut {
  @VimLockLabel.SelfSynchronized
  fun putText(
    editor: VimEditor,
    context: ExecutionContext,
    data: PutData,
    updateVisualMarks: Boolean = false,
    modifyRegister: Boolean = true,
  ): Boolean

  @VimLockLabel.SelfSynchronized
  fun putTextForCaret(
    editor: VimEditor,
    caret: VimCaret,
    context: ExecutionContext,
    data: PutData,
    updateVisualMarks: Boolean = false,
    modifyRegister: Boolean = true,
  ): Boolean

  @Deprecated(DEPRECATION_MESSAGE)
  fun doIndent(editor: VimEditor, caret: VimCaret, context: ExecutionContext, startOffset: Int, endOffset: Int): Int

  @Deprecated(DEPRECATION_MESSAGE)
  fun notifyAboutIdeaPut(editor: VimEditor?)

  @Deprecated(DEPRECATION_MESSAGE)
  @VimLockLabel.SelfSynchronized
  fun putTextAndSetCaretPosition(
    editor: VimEditor,
    context: ExecutionContext,
    text: ProcessedTextData,
    data: PutData,
    additionalData: Map<String, Any>,
  )

  @Deprecated(DEPRECATION_MESSAGE)
  @VimLockLabel.SelfSynchronized
  fun putTextViaIde(
    pasteProvider: VimPasteProvider,
    vimEditor: VimEditor,
    vimContext: ExecutionContext,
    text: ProcessedTextData,
    selectionType: SelectionType,
    data: PutData,
    additionalData: Map<String, Any>,
  )

  @Deprecated(DEPRECATION_MESSAGE)
  fun getProviderForPasteViaIde(
    editor: VimEditor,
    typeInRegister: SelectionType,
    data: PutData,
  ): VimPasteProvider?
}

@Deprecated(DEPRECATION_MESSAGE)
interface VimPasteProvider

private const val DEPRECATION_MESSAGE = "Part of the put implementation, use putText or putTextForCaret"
