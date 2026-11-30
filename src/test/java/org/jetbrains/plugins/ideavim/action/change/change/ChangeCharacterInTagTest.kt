/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.change.change

import com.intellij.ide.highlighter.HtmlFileType
import com.intellij.idea.TestFor
import com.maddyhome.idea.vim.state.mode.Mode
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test

@TestWithoutNeovim(
  reason = SkipNeovimReason.SEE_DESCRIPTION,
  description = "Simultaneous tag name editing is an IDE feature with no Neovim equivalent",
)
class ChangeCharacterInTagTest : VimTestCase() {
  @Test
  @TestFor(issues = ["VIM-1268"])
  fun `test replacing a character in an opening tag changes the closing tag`() {
    doTest(
      "rp",
      "<${c}div>text</div>",
      "<${c}piv>text</piv>",
      Mode.NORMAL(),
      HtmlFileType.INSTANCE,
    )
  }

  @Test
  @TestFor(issues = ["VIM-1268"])
  fun `test replacing a character in a closing tag changes the opening tag`() {
    doTest(
      "rx",
      """
        <body>
        </b${c}ody>
      """.trimIndent(),
      """
        <bxdy>
        </b${c}xdy>
      """.trimIndent(),
      Mode.NORMAL(),
      HtmlFileType.INSTANCE,
    )
  }

  @Test
  @TestFor(issues = ["VIM-1268"])
  fun `test replacing several characters in an opening tag changes the closing tag`() {
    doTest(
      "l3rz",
      "<${c}html></html>",
      "<hzz${c}z></hzzz>",
      Mode.NORMAL(),
      HtmlFileType.INSTANCE,
    )
  }
}
