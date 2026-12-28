/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.put

import com.maddyhome.idea.vim.api.ExecutionContext
import com.maddyhome.idea.vim.api.VimCaret
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.api.VirtualBufferKind
import com.maddyhome.idea.vim.api.globalOptions
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.api.setChangeMarks
import com.maddyhome.idea.vim.api.setVisualSelectionMarks
import com.maddyhome.idea.vim.common.TextRange
import com.maddyhome.idea.vim.diagnostic.VimLogger
import com.maddyhome.idea.vim.diagnostic.vimLogger
import com.maddyhome.idea.vim.helper.VimLockLabel
import com.maddyhome.idea.vim.helper.fillVirtualSpace
import com.maddyhome.idea.vim.mark.VimMarkConstants.MARK_CHANGE_POS
import com.maddyhome.idea.vim.options.OptionConstants
import com.maddyhome.idea.vim.state.mode.SelectionType
import com.maddyhome.idea.vim.state.mode.isChar
import com.maddyhome.idea.vim.state.mode.isLine
import kotlin.math.min

class VimPutService(private val platform: VimPutPlatform) {
  @VimLockLabel.SelfSynchronized
  fun putText(
    editor: VimEditor,
    context: ExecutionContext,
    data: PutData,
    updateVisualMarks: Boolean,
    modifyRegister: Boolean,
  ): Boolean {
    val blockArea = VisualBlockArea.of(editor, data)
    deleteSelections(editor, context, data, modifyRegister)
    val text = prepareText(editor, data) ?: return false
    putAtCarets(editor, context, data, text, blockArea)
    if (updateVisualMarks) markPutText(editor.currentCaret(), data)
    return true
  }

  @VimLockLabel.SelfSynchronized
  fun putTextForCaret(
    editor: VimEditor,
    caret: VimCaret,
    context: ExecutionContext,
    data: PutData,
    updateVisualMarks: Boolean,
    modifyRegister: Boolean,
  ): Boolean {
    val blockArea = VisualBlockArea.of(editor, data)
    var currentCaret = caret
    if (data.visualSelection != null) {
      currentCaret = deleteSelection(editor, context, caret, data.visualSelection, modifyRegister) ?: return false
    }
    val text = prepareText(editor, data)
    if (text == null) {
      if (data.visualSelection != null) markEmptyPut(currentCaret)
      return false
    }
    currentCaret = putAtCaret(editor, context, currentCaret, data, text, blockArea)
    if (updateVisualMarks) markPutText(currentCaret, data)
    return true
  }

  @VimLockLabel.SelfSynchronized
  private fun deleteSelections(editor: VimEditor, context: ExecutionContext, data: PutData, modifyRegister: Boolean) {
    val visualSelection = data.visualSelection ?: return
    visualSelection.caretsAndSelections.keys.sortedByDescending { it.getBufferPosition() }
      .forEach { deleteSelection(editor, context, it, visualSelection, modifyRegister) }
  }

  @VimLockLabel.SelfSynchronized
  private fun deleteSelection(
    editor: VimEditor,
    context: ExecutionContext,
    caret: VimCaret,
    visualSelection: PutData.VisualSelection,
    modifyRegister: Boolean,
  ): VimCaret? {
    if (!caret.isValid) return null
    // TODO [vakhitov] what if it is ImmutableCaret and it was changed from the one added to [caretsAndSelections]? We should introduce caret ids that won't change
    val selection = visualSelection.caretsAndSelections[caret] ?: return null
    val range = selection.toVimTextRange(false).normalize()
    injector.application.runWriteAction {
      if (modifyRegister) {
        injector.changeGroup.deleteRange(editor, context, caret, range, selection.type, false)
      } else {
        injector.changeGroup.deleteRangeWithoutYank(editor, caret, range, selection.type, false)
      }
    }
    return caret.moveToInlayAwareOffset(range.startOffset)
  }

  private fun prepareText(editor: VimEditor, data: PutData): ProcessedTextData? {
    val textData = data.textData ?: return null
    val text = textData.textFor(editor).fitTo(textData.typeInRegister, data.visualSelection?.typeInEditor)
    return ProcessedTextData(textData.registerChar, textData.copiedText.updateText(text), textData.typeInRegister)
  }

  private fun PutData.TextData.textFor(editor: VimEditor): String =
    if (editor.getVirtualBufferKind() == VirtualBufferKind.ControlCharsEditor) printableString ?: rawText else rawText

  private fun String.fitTo(typeInRegister: SelectionType, typeInEditor: SelectionType?): String = when {
    // TODO: shouldn't it be adjusted when we are storing the text?
    typeInRegister.isLine && isNotEmpty() && !endsWith('\n') -> this + '\n'
    typeInRegister.isChar && typeInEditor?.isLine == true -> this + '\n'
    typeInRegister.isChar && typeInEditor != null && endsWith('\n') -> dropLast(1)
    else -> this
  }

  @VimLockLabel.SelfSynchronized
  fun putAtCarets(
    editor: VimEditor,
    context: ExecutionContext,
    data: PutData,
    text: ProcessedTextData,
    blockArea: VisualBlockArea?,
  ) {
    editor.nativeCarets().forEach { fillVirtualSpace(it, data, text) }
    if (mayPasteViaIde(data, text) && platform.pasteViaIde(editor, context, data, text, blockArea)) {
      logger.debug("Perform put via idea paste")
      return
    }

    logger.debug("Perform put via plugin")
    val carets = data.visualSelection?.caretsAndSelections?.keys?.sortedByDescending { it.getBufferPosition() }
      ?: editor.sortedNativeCarets().reversed()
    carets.forEach { putAtCaret(editor, context, it, data, text, blockArea) }
  }

  private fun mayPasteViaIde(data: PutData, text: ProcessedTextData): Boolean =
    !adjustsIndent(data, text) && injector.globalOptions().clipboard.contains(OptionConstants.clipboard_ideaput)

  @VimLockLabel.SelfSynchronized
  private fun putAtCaret(
    editor: VimEditor,
    context: ExecutionContext,
    caret: VimCaret,
    data: PutData,
    text: ProcessedTextData,
    blockArea: VisualBlockArea?,
  ): VimCaret {
    platform.notifyAboutIdeaPut(editor)
    if (data.visualSelection?.typeInEditor?.isLine == true && editor.isOneLineMode()) return caret
    var updated = fillVirtualSpace(caret, data, text)
    val textToPut = textToPut(editor, updated, data, text)
    val inserter = PutTextInserter(editor, context, data, platform)
    PutStartOffsets.compute(editor, updated, text.typeInRegister, data, blockArea).forEach { startOffset ->
      val inserted = inserter.insert(updated, textToPut, text.typeInRegister, startOffset)
      injector.markService.setChangeMarks(inserted.caret, inserted.range)
      updated = inserted.caret
    }
    return updated
  }

  private fun fillVirtualSpace(caret: VimCaret, data: PutData, text: ProcessedTextData): VimCaret {
    if (data.visualSelection != null || text.typeInRegister.isLine) return caret
    return caret.fillVirtualSpace(if (data.insertTextBeforeCaret) 0 else 1)
  }

  private fun textToPut(editor: VimEditor, caret: VimCaret, data: PutData, text: ProcessedTextData): String {
    val rawText = text.copiedText.text
    return if (adjustsIndent(data, text)) editor.indentLikeLine(caret.getBufferPosition().line, rawText) else rawText
  }

  private fun adjustsIndent(data: PutData, text: ProcessedTextData): Boolean =
    data.adjustIndentToCurrentLine && text.typeInRegister.isLine

  private fun markEmptyPut(caret: VimCaret) {
    val offset = caret.offset
    injector.markService.setMark(caret, MARK_CHANGE_POS, offset)
    injector.markService.setChangeMarks(caret, TextRange(offset, offset + 1))
  }

  /**
   * see ":h gv":
   * After using "p" or "P" in Visual mode the text that was put will be selected
   */
  private fun markPutText(caret: VimCaret, data: PutData) {
    val textLength = data.textData?.rawText?.length ?: return
    val caretsAndSelections = data.visualSelection?.caretsAndSelections ?: return
    val selection = caretsAndSelections[caret] ?: caretsAndSelections.entries.firstOrNull()?.value ?: return
    val leftIndex = min(selection.vimStart, selection.vimEnd)
    injector.markService.setVisualSelectionMarks(caret, TextRange(leftIndex, leftIndex + textLength - 1))
  }

  private companion object {
    val logger: VimLogger by lazy { vimLogger<VimPutService>() }
  }
}
