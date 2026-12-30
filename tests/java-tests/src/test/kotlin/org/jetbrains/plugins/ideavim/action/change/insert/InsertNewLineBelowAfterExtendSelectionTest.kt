/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.change.insert

import com.maddyhome.idea.vim.state.mode.Mode
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimJavaTestCase
import org.junit.jupiter.api.Test

class InsertNewLineBelowAfterExtendSelectionTest : VimJavaTestCase() {
  // VIM-2054
  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test open line below after extend selection keeps semicolon in place`() {
    configureByJavaText(
      """
        class A {
            void f() {
                foo(${c}bar);
            }
        }
      """.trimIndent(),
    )
    enterCommand("action EditorSelectWord")
    enterCommand("action EditorSelectWord")
    typeText("<Esc>", "o")
    assertMode(Mode.INSERT)
    assertState(
      """
        class A {
            void f() {
                foo(bar);
                $c
            }
        }
      """.trimIndent(),
    )
  }
}
