/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.put

import kotlinx.serialization.Serializable

/** Where the caret goes after a put, relative to the put text */
@Serializable
enum class PutCaretPlacement {
  START,
  START_SKIP_LEADING,
  BEFORE_END,
  AFTER_END,

  /** At the end of the put text, but not past the end of its last line outside of Insert mode */
  END_WITHIN_LINE,
}
