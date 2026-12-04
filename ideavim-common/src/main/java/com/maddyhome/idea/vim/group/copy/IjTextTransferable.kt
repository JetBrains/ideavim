/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.group.copy

import com.intellij.codeInsight.editorActions.TextBlockTransferable
import com.intellij.codeInsight.editorActions.TextBlockTransferableData
import com.intellij.openapi.editor.CaretStateTransferableData
import com.intellij.openapi.editor.RawText
import org.jetbrains.annotations.ApiStatus

/**
 * Builds the `TextBlockTransferable` for clipboard and PRIMARY writes and for [ClipboardlessPaste]. We pin a
 * single-range `CaretStateTransferableData` so IntelliJ doesn't reshape the pasted text to match whatever
 * multi-caret arrangement the destination editor has.
 *
 * Throws [java.awt.HeadlessException] on a headless JVM; callers handle.
 */
@ApiStatus.Internal
@Suppress("UNCHECKED_CAST")
fun buildIjTextTransferable(
  text: String,
  rawText: String,
  transferableData: List<Any>,
): TextBlockTransferable {
  val mutableData = (transferableData as List<TextBlockTransferableData>).toMutableList()
  val normalized = TextBlockTransferable.convertLineSeparators(text, "\n", mutableData)
  if (mutableData.none { it is CaretStateTransferableData }) {
    mutableData += CaretStateTransferableData(intArrayOf(0), intArrayOf(normalized.length))
  }
  return TextBlockTransferable(normalized, mutableData, RawText(rawText))
}
