/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.extension.hints

import com.maddyhome.idea.vim.extension.VimExtension
import com.maddyhome.idea.vim.extension.nerdtree.EscEverywhere
import com.maddyhome.idea.vim.extension.nerdtree.NerdTreeEverywhere
import com.maddyhome.idea.vim.extension.windownavigation.ToolWindowNavEverywhere

internal class VimHintsExtension : VimExtension {
  private val nerdTreeEverywhere = NerdTreeEverywhere()
  private val toolWindowNavEverywhere = ToolWindowNavEverywhere()
  private val tableEverywhere = TableEverywhere()
  private val escEverywhere = EscEverywhere()
  private val markdownPreviewEverywhere = MarkdownPreviewEverywhere()

  override fun getName() = "VimEverywhere"

  override fun init() {
    nerdTreeEverywhere.init()
    toolWindowNavEverywhere.init()
    tableEverywhere.init()
    escEverywhere.init()
    markdownPreviewEverywhere.init()
  }

  override fun dispose() {
    nerdTreeEverywhere.dispose()
    toolWindowNavEverywhere.dispose()
    tableEverywhere.dispose()
    escEverywhere.dispose()
    markdownPreviewEverywhere.dispose()
    super.dispose()
  }
}
