/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.group

import com.intellij.openapi.editor.event.DocumentEvent
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.maddyhome.idea.vim.api.LineShift

/**
 * The shift of the lines below the edited one. Call it before the document changes.
 *
 * An insertion at the start of a line either puts whole lines above it or breaks it, the text doesn't tell which.
 * This leaves the edited line where it is, [lineShiftWithEditedLine] moves it too.
 */
fun DocumentEvent.lineShiftBelowEditedLine(): LineShift? = lineShiftFrom(firstLineBelowEdit())

/** Same as [lineShiftBelowEditedLine], but an insertion at the start of a line moves that line too. */
fun DocumentEvent.lineShiftWithEditedLine(): LineShift? {
  val startLine = document.getLineNumber(offset)
  val insertedAtLineStart = oldLength == 0 && offset == document.getLineStartOffset(startLine)
  return lineShiftFrom(if (insertedAtLineStart) startLine else firstLineBelowEdit())
}

private fun DocumentEvent.lineShiftFrom(firstAffectedLine: Int): LineShift? {
  val lineDelta = newFragment.lineBreaks() - oldFragment.lineBreaks()
  if (lineDelta == 0) return null
  val file = FileDocumentManager.getInstance().getFile(document) ?: return null
  return LineShift(file.path, file.fileSystem.protocol, firstAffectedLine, lineDelta)
}

private fun DocumentEvent.firstLineBelowEdit(): Int {
  val startLine = document.getLineNumber(offset)
  val oldBreaks = oldFragment.lineBreaks()
  if (oldBreaks > 0) return startLine + minOf(oldBreaks, newFragment.lineBreaks())
  return startLine + 1
}

private fun CharSequence.lineBreaks(): Int = count { it == '\n' }
