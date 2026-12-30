/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.group

import com.intellij.openapi.command.CommandProcessor
import com.intellij.openapi.command.undo.BasicUndoableAction
import com.intellij.openapi.command.undo.DocumentReferenceManager
import com.intellij.openapi.command.undo.UndoManager
import com.intellij.openapi.command.undo.UndoUtil
import com.intellij.openapi.editor.Document
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.maddyhome.idea.vim.api.ImmutableVimCaret
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.api.VimMarkService.Companion.LOWERCASE_MARKS
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.mark.DeletedMarkChange
import com.maddyhome.idea.vim.mark.VimMark
import com.maddyhome.idea.vim.newapi.ij

/**
 * Puts lowercase marks that a deletion removed or moved back where they were when that deletion is undone.
 *
 * A mark set again after the deletion is a different [VimMark] instance and is left alone.
 */
internal object MarkUndoRecorder {
  fun registerUndo(editor: VimEditor, changes: List<DeletedMarkChange>) {
    // Every editor of the file reports the same marks, only the first report has the line before the deletion
    val restorable = changes.filter { it.caret?.isPrimary == true && it.mark.isLowerCase() }
      .distinctBy { it.mark.key }
      .map { MarkLine(it.mark, it.lineBefore) }
    if (restorable.isEmpty()) return

    val document = editor.ij.document
    if (CommandProcessor.getInstance().currentCommand == null || isUndoDisabledFor(document)) return
    val undoManager = undoManager()
    if (undoManager.isUndoOrRedoInProgress) return
    undoManager.undoableActionPerformed(RestoreMarksAction(document, restorable))
  }

  fun isUndoOrRedoInProgress(): Boolean = undoManager().isUndoOrRedoInProgress

  private fun undoManager(): UndoManager =
    CommandProcessor.getInstance().currentCommandProject?.let { UndoManager.getInstance(it) }
      ?: UndoManager.getGlobalInstance()

  private fun isUndoDisabledFor(document: Document): Boolean {
    val file = FileDocumentManager.getInstance().getFile(document)
    return UndoUtil.isUndoDisabledFor(document) || file != null && UndoUtil.isUndoDisabledFor(file)
  }

  private data class MarkLine(val mark: VimMark, val line: Int)

  private class RestoreMarksAction(
    private val document: Document,
    private val positionsBeforeChange: List<MarkLine>,
  ) : BasicUndoableAction(DocumentReferenceManager.getInstance().create(document)) {
    override fun undo() {
      val caret = MarkUpdater.getAnyEditorForDocument(document)?.primaryCaret() ?: return
      positionsBeforeChange.forEach { (mark, line) -> restore(caret, mark, line) }
    }

    override fun redo() {
      // Redoing the deletion moves or removes the marks again
    }

    private fun restore(caret: ImmutableVimCaret, mark: VimMark, line: Int) {
      val current = injector.markService.getMark(caret, mark.key)
      when {
        current == null -> {
          mark.line = line
          injector.markService.setMark(caret, mark)
        }

        current === mark -> mark.line = line
      }
    }
  }
}
