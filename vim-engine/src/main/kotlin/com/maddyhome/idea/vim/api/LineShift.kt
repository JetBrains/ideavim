/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.api

import kotlinx.serialization.Serializable

/** A line edit in one file. Positions inside a deletion stay at the deletion site. */
@Serializable
class LineShift(
  private val path: String,
  private val protocol: String,
  val firstAffectedLine: Int,
  private val lineDelta: Int,
  private val lastAffectedLine: Int = Int.MAX_VALUE,
) {
  fun shiftedLine(filepath: String, protocol: String, line: Int): Int? {
    if (filepath != path || protocol != this.protocol) return null
    return shiftedLine(line)
  }

  fun shiftedLine(line: Int): Int? {
    if (line !in firstAffectedLine..lastAffectedLine) return null
    return (line + lineDelta).coerceAtLeast(firstAffectedLine)
  }
}

/**
 * Moves the marks, jumps and tags on [line] down after a command put [count] whole lines above it.
 *
 * The command has to say so: for the document this looks the same as `<CR>` at the start of the line or `cc`, which
 * leave them where they are. The lines below [line] are shifted with the document change.
 */
fun VimInjector.shiftLinePushedDown(editor: VimEditor, line: Int, count: Int) {
  val file = editor.getVirtualFile() ?: return
  val shift = LineShift(file.path, file.protocol, line, count, lastAffectedLine = line)
  markService.shiftMarks(editor, shift)
  jumpService.shiftJumps(shift)
  tagService.shiftTags(shift)
}
