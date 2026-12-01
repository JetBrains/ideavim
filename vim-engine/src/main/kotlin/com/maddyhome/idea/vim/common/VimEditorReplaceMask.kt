/*
 * Copyright 2003-2024 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.common

import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.api.getLineEndForOffset
import com.maddyhome.idea.vim.api.injector

sealed interface ReplaceModeEdit {
  data class Overwrote(val original: Char) : ReplaceModeEdit

  data object Inserted : ReplaceModeEdit
}

/**
 * Vim's replace stack, keyed by the offset of the typed character rather than by insertion order.
 *
 * Each edit's position is tracked by a live marker, so it follows the typed character when other text in the document
 * changes (e.g. edits made by another caret). Edits are looked up by the marker's current offset. The markers can't be
 * used as hash keys, because their offsets, and so their hash codes, change while they are stored.
 */
class VimEditorReplaceMask(private val editor: VimEditor) {
  private class RecordedEdit(val position: LiveRange, val edit: ReplaceModeEdit)

  private val edits = mutableListOf<RecordedEdit>()

  fun recordTypedCharacterAtCaret() {
    for (caret in editor.carets()) {
      val offset = caret.offset
      if (offset < editor.getLineEndForOffset(offset)) {
        record(offset, ReplaceModeEdit.Overwrote(editor.charAt(offset)))
      } else {
        record(offset, ReplaceModeEdit.Inserted)
      }
    }
  }

  fun recordLineBreakAtCaret() {
    for (caret in editor.carets()) {
      recordAutoIndentAndLineBreakBefore(caret.offset)
    }
  }

  private fun recordAutoIndentAndLineBreakBefore(caretOffset: Int) {
    var offset = caretOffset - 1
    while (offset >= 0 && isAutoIndentWhitespace(offset)) {
      record(offset, ReplaceModeEdit.Inserted)
      offset--
    }
    if (offset >= 0 && editor.charAt(offset) == '\n') {
      record(offset, ReplaceModeEdit.Inserted)
    }
  }

  private fun isAutoIndentWhitespace(offset: Int): Boolean {
    val char = editor.charAt(offset)
    return char != '\n' && char.isWhitespace()
  }

  fun recordOverwriteAt(offset: Int, original: Char) {
    record(offset, ReplaceModeEdit.Overwrote(original))
  }

  fun recordInsertAt(offset: Int) {
    record(offset, ReplaceModeEdit.Inserted)
  }

  fun popEditAt(offset: Int): ReplaceModeEdit? {
    val index = edits.indexOfLast { it.position.startOffset == offset }
    return if (index >= 0) edits.removeAt(index).edit else null
  }

  private fun record(offset: Int, edit: ReplaceModeEdit) {
    edits.removeAll { it.position.startOffset == offset }
    edits.add(RecordedEdit(editor.createLiveMarker(offset, offset), edit))
  }
}

fun forgetAllReplaceMasks() {
  injector.editorGroup.getEditors().forEach { it.replaceMask = null }
}
