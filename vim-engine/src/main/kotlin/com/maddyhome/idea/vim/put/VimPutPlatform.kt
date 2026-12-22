/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.put

import com.maddyhome.idea.vim.api.ExecutionContext
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.common.TextRange
import com.maddyhome.idea.vim.helper.VimLockLabel

/** What a put needs from the IDE */
interface VimPutPlatform {
  /** Indents the lines of [range] and returns the new end offset of the put text */
  fun indentLines(editor: VimEditor, context: ExecutionContext, range: TextRange): Int

  fun notifyAboutIdeaPut(editor: VimEditor?)

  /** Puts the text with the paste of the IDE ('ideaput'). Returns false if the IDE can't paste it */
  @VimLockLabel.SelfSynchronized
  fun pasteViaIde(
    editor: VimEditor,
    context: ExecutionContext,
    data: PutData,
    text: ProcessedTextData,
    blockArea: VisualBlockArea?,
  ): Boolean
}
