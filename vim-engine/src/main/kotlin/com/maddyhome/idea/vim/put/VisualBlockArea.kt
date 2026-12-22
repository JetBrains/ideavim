/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.put

import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.state.mode.isBlock
import kotlin.math.max
import kotlin.math.min

/** The visual block selection of the primary caret, taken before the selection is deleted */
data class VisualBlockArea(val firstLine: Int, val lastLine: Int, val startColumn: Int) {
  companion object {
    fun of(editor: VimEditor, data: PutData): VisualBlockArea? {
      val visualSelection = data.visualSelection ?: return null
      if (!visualSelection.typeInEditor.isBlock) return null
      val selection = visualSelection.caretsAndSelections.getValue(editor.primaryCaret())
      val start = editor.offsetToBufferPosition(selection.vimStart)
      val end = editor.offsetToBufferPosition(selection.vimEnd)
      return VisualBlockArea(min(start.line, end.line), max(start.line, end.line), min(start.column, end.column))
    }
  }
}
