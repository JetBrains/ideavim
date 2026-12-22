/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.put

import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.api.getLeadingWhitespace
import kotlin.math.max

/** Shifts the indent of [text] so that its first non-empty line gets the indent of [line]. Empty lines stay empty */
internal fun VimEditor.indentLikeLine(line: Int, text: String): String {
  val textLines = text.split('\n')
  val firstIndentedLine = textLines.firstOrNull { it.isNotEmpty() } ?: return text
  val shift = indentConfig.getIndentWidth(getLeadingWhitespace(line)) -
    indentConfig.getIndentWidth(firstIndentedLine.leadingWhitespace())
  return textLines.joinToString("\n") { textLine ->
    if (textLine.isEmpty()) textLine else shiftIndent(textLine, shift)
  }
}

private fun VimEditor.shiftIndent(textLine: String, shift: Int): String {
  val leadingWhitespace = textLine.leadingWhitespace()
  val shiftedWidth = max(0, indentConfig.getIndentWidth(leadingWhitespace) + shift)
  return indentConfig.createIndentBySize(shiftedWidth) + textLine.substring(leadingWhitespace.length)
}

private fun String.leadingWhitespace() = takeWhile { it == ' ' || it == '\t' }
