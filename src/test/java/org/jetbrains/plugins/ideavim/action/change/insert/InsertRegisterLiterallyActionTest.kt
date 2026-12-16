/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.change.insert

import com.maddyhome.idea.vim.state.mode.Mode
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class InsertRegisterLiterallyActionTest : VimTestCase() {
  @ParameterizedTest
  @ValueSource(strings = ["<C-R>", "<C-O>", "<C-P>"])
  fun `test insert register literally`(modifier: String) {
    doTest(
      "yiwA <C-R>$modifier\"",
      "${c}Hello world",
      "Hello world Hello${c}",
      Mode.INSERT,
    )
  }

  @ParameterizedTest
  @ValueSource(strings = ["<C-R>", "<C-O>", "<C-P>"])
  fun `test insert named register literally`(modifier: String) {
    doTest(
      "\"ayiwj^i<C-R>${modifier}a ",
      """
        |${c}alpha bravo
        |    second line
      """.trimMargin(),
      """
        |alpha bravo
        |    alpha ${c}second line
      """.trimMargin(),
      Mode.INSERT,
    )
  }
}
