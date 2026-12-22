/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action

import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimJavaTestCase
import org.junit.jupiter.api.Test

/**
 * `<Tab>` in Insert mode inside the arguments of a call inserts white space at the caret. It must not jump to the next
 * argument.
 */
@TestWithoutNeovim(
  reason = SkipNeovimReason.INTELLIJ_PLATFORM_INHERITED_DIFFERENCE,
  description = "The Platform expands <Tab> by the code style of the language, Neovim by 'expandtab' and 'tabstop'",
)
class InsertTabInCallArgumentsTest : VimJavaTestCase() {
  @Test
  fun `test tab before the first argument of a call inserts white space`() {
    configureByJavaText(
      """
      class Main {
          void foo(int a, int b) {
              foo(${c}a, b);
          }
      }
      """.trimIndent(),
    )
    typeText("i<Tab>X<Esc>")
    assertState(
      """
      class Main {
          void foo(int a, int b) {
              foo(    ${c}Xa, b);
          }
      }
      """.trimIndent(),
    )
  }

  @Test
  fun `test tab before the second argument of a call inserts white space`() {
    configureByJavaText(
      """
      class Main {
          void foo(int a, int b) {
              foo(a, ${c}b);
          }
      }
      """.trimIndent(),
    )
    typeText("i<Tab>X<Esc>")
    assertState(
      """
      class Main {
          void foo(int a, int b) {
              foo(a,  ${c}Xb);
          }
      }
      """.trimIndent(),
    )
  }
}
