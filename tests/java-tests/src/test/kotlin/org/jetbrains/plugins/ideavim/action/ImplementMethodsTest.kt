/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */
package org.jetbrains.plugins.ideavim.action

import com.maddyhome.idea.vim.state.mode.Mode
import com.maddyhome.idea.vim.state.mode.SelectionType
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimJavaTestCase
import org.jetbrains.plugins.ideavim.waitAndAssert
import org.jetbrains.plugins.ideavim.waitAndAssertMode
import org.junit.jupiter.api.Test

class ImplementMethodsTest : VimJavaTestCase() {
  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test motions work in Visual mode entered after implementing methods`() {
    configureByJavaText(
      """
      interface Shape {
          double area();
      }

      class ${c}Circle implements Shape {
      }
      """.trimIndent(),
    )
    enterCommand("action ImplementMethods")
    waitAndAssert(timeInMillis = 5_000) { fixture.editor.document.text.contains("return 0;") }
    waitAndAssertMode(fixture, Mode.VISUAL(SelectionType.CHARACTER_WISE))
    typeText("j")
    assertState(
      """
      interface Shape {
          double area();
      }

      class Circle implements Shape {
          @java.lang.Override
          public double area() {
              return 0${s};
          }${c}
      ${se}}
      """.trimIndent(),
    )
    typeText("<Esc>")
    assertMode(Mode.NORMAL())
    typeText("k")
    assertState(
      """
      interface Shape {
          double area();
      }

      class Circle implements Shape {
          @java.lang.Override
          public double area() {
          ${c}    return 0;
          }
      }
      """.trimIndent(),
    )
  }
}
