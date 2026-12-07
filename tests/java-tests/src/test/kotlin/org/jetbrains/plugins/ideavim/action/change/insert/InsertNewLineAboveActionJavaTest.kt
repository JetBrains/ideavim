/*
 * Copyright 2003-2024 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.change.insert

import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimJavaTestCase
import org.junit.jupiter.api.Test

class InsertNewLineAboveActionJavaTest : VimJavaTestCase() {
  @TestWithoutNeovim(SkipNeovimReason.PLUGIN) // Java support would be a neovim plugin
  @Test
  fun `test insert new line above matches indent for java`() {
    val before = """public class C {
      |  Integer a;
      |  ${c}Integer b;
      |}
    """.trimMargin()
    val after = """public class C {
      |  Integer a;
      |  $c
      |  Integer b;
      |}
    """.trimMargin()
    configureByJavaText(before)
    typeText("O")
    assertState(after)
  }

  @TestWithoutNeovim(SkipNeovimReason.PLUGIN)
  @Test
  fun `test insert new line above closing brace after empty line takes indent of the code`() {
    val before = """public class C {
      |  Integer a;
      |
      |${c}}
    """.trimMargin()
    val after = """public class C {
      |  Integer a;
      |
      |  $c
      |}
    """.trimMargin()
    configureByJavaText(before)
    typeText("O")
    assertState(after)
  }
}