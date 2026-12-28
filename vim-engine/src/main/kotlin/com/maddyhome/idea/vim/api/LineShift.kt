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
) {
  fun shiftedLine(filepath: String, protocol: String, line: Int): Int? {
    if (line < firstAffectedLine || filepath != path || protocol != this.protocol) return null
    return (line + lineDelta).coerceAtLeast(firstAffectedLine)
  }
}
