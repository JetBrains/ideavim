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

fun DocumentEvent.lineShiftBeforeChange(): LineShift? {
  val oldBreaks = oldFragment.count { it == '\n' }
  val newBreaks = newFragment.count { it == '\n' }
  val lineDelta = newBreaks - oldBreaks
  if (lineDelta == 0) return null
  val file = FileDocumentManager.getInstance().getFile(document) ?: return null
  return LineShift(file.path, file.fileSystem.protocol, firstAffectedLine(oldBreaks, newBreaks), lineDelta)
}

private fun DocumentEvent.firstAffectedLine(oldBreaks: Int, newBreaks: Int): Int {
  val startLine = document.getLineNumber(offset)
  if (oldBreaks > 0) return startLine + minOf(oldBreaks, newBreaks)
  if (oldLength == 0 && offset == document.getLineStartOffset(startLine)) return startLine
  return startLine + 1
}
