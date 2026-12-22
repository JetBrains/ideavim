/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.group.copy

import com.intellij.ide.PasteProvider
import com.maddyhome.idea.vim.VimPlugin.getNotifications
import com.maddyhome.idea.vim.api.ExecutionContext
import com.maddyhome.idea.vim.api.VimCaret
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.common.TextRange
import com.maddyhome.idea.vim.helper.EngineStringHelper
import com.maddyhome.idea.vim.helper.VimLockLabel
import com.maddyhome.idea.vim.newapi.ij
import com.maddyhome.idea.vim.put.ProcessedTextData
import com.maddyhome.idea.vim.put.PutData
import com.maddyhome.idea.vim.put.VimPasteProvider
import com.maddyhome.idea.vim.put.VimPut
import com.maddyhome.idea.vim.put.VimPutService
import com.maddyhome.idea.vim.put.VisualBlockArea
import com.maddyhome.idea.vim.state.mode.SelectionType

@Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
internal class PutGroup : VimPut {
  private val platform = IjPutPlatform()
  private val put = VimPutService(platform)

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

  override fun doIndent(
    editor: VimEditor,
    caret: VimCaret,
    context: ExecutionContext,
    startOffset: Int,
    endOffset: Int,
  ): Int = platform.indentLines(editor, context, TextRange(startOffset, endOffset))

  override fun notifyAboutIdeaPut(editor: VimEditor?) = platform.notifyAboutIdeaPut(editor)

  @VimLockLabel.SelfSynchronized
  override fun putTextAndSetCaretPosition(
    editor: VimEditor,
    context: ExecutionContext,
    text: ProcessedTextData,
    data: PutData,
    additionalData: Map<String, Any>,
  ) = put.putAtCarets(editor, context, data, text, additionalData.toVisualBlockArea())

  @VimLockLabel.SelfSynchronized
  override fun putTextViaIde(
    pasteProvider: VimPasteProvider,
    vimEditor: VimEditor,
    vimContext: ExecutionContext,
    text: ProcessedTextData,
    selectionType: SelectionType,
    data: PutData,
    additionalData: Map<String, Any>,
  ) {
    val ideaPasteProvider = (pasteProvider as IjPasteProvider).pasteProvider
    platform.pasteAtCarets(ideaPasteProvider, vimEditor, vimContext, data, text, additionalData.toVisualBlockArea())
  }

  override fun getProviderForPasteViaIde(
    editor: VimEditor,
    typeInRegister: SelectionType,
    data: PutData,
  ): VimPasteProvider? = platform.findPasteProvider(editor, typeInRegister, data)?.let(::IjPasteProvider)

  private fun Map<String, Any>.toVisualBlockArea(): VisualBlockArea? {
    val firstLine = get("firstSelectedLine") as? Int ?: return null
    return VisualBlockArea(firstLine, firstLine + get("selectedLines") as Int, get("startColumnOfSelection") as Int)
  }
}

@Suppress("DEPRECATION")
internal class IjPasteProvider(val pasteProvider: PasteProvider) : VimPasteProvider
