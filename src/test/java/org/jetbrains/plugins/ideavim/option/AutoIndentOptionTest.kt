/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.option

import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test

/**
 * Tests for the 'autoindent' option in a file with no language aware indent.
 *
 * The option is on by default, which matches the Neovim default ('autoindent' is off in Vim, see
 * `runtime/doc/vim_diff.txt`). It copies the indent of the current line, and that is the only way a plain text file
 * can be indented, because the IDE has no formatter to work an indent out with. With the option off, `cc`, `S`, `o`,
 * `O` and Enter in Insert mode therefore do not indent the new line at all, and Vim puts the caret in column 0
 * (`beginline(0)` in `op_delete()`, ops.c).
 *
 * A file of a language the IDE does have a formatter for is indented the way 'indentexpr' and 'cindent' indent in Vim,
 * which 'autoindent' has no say over. Those cases are in [AutoIndentOptionJavaTest] in the java-tests module.
 *
 * The expected results below were captured from `nvim --clean` with `set noautoindent` on a buffer with no file name,
 * so that no indent script is loaded and 'indentexpr' stays empty.
 */
class AutoIndentOptionTest : VimTestCase() {
  @Test
  fun `test cc does not indent the new line when autoindent is off`() {
    configureByText(
      """
            fun main() {
                ${c}println("hi")
            }
      """.trimIndent(),
    )
    enterCommand("set noautoindent")
    typeText("ccx<Esc>")
    assertState(
      """
            fun main() {
            ${c}x
            }
      """.trimIndent(),
    )
  }

  @Test
  fun `test S does not indent the new line when autoindent is off`() {
    configureByText(
      """
            fun main() {
                ${c}println("hi")
            }
      """.trimIndent(),
    )
    enterCommand("set noautoindent")
    typeText("Sx<Esc>")
    assertState(
      """
            fun main() {
            ${c}x
            }
      """.trimIndent(),
    )
  }

  @Test
  fun `test o does not indent the new line when autoindent is off`() {
    configureByText(
      """
            fun main() {
                ${c}println("hi")
            }
      """.trimIndent(),
    )
    enterCommand("set noautoindent")
    typeText("ox<Esc>")
    assertState(
      """
            fun main() {
                println("hi")
            ${c}x
            }
      """.trimIndent(),
    )
  }

  @Test
  fun `test O does not indent the new line when autoindent is off`() {
    configureByText(
      """
            fun main() {
                ${c}println("hi")
            }
      """.trimIndent(),
    )
    enterCommand("set noautoindent")
    typeText("Ox<Esc>")
    assertState(
      """
            fun main() {
            ${c}x
                println("hi")
            }
      """.trimIndent(),
    )
  }

  @Test
  fun `test enter does not copy the indent when autoindent is off`() {
    configureByText(
      """
            fun main() {
                ${c}println("hi")
            }
      """.trimIndent(),
    )
    enterCommand("set noautoindent")
    typeText("A<CR>x<Esc>")
    assertState(
      """
            fun main() {
                println("hi")
            ${c}x
            }
      """.trimIndent(),
    )
  }

  // With 'autoindent' off there is no indent to remove, so the result of `cc<Esc>` is the same as with 'autoindent' on -
  // only the intermediate state differs
  @Test
  fun `test cc and immediate escape leaves an empty line when autoindent is off`() {
    configureByText(
      """
            fun main() {
                ${c}println("hi")
            }
      """.trimIndent(),
    )
    enterCommand("set noautoindent")
    typeText("cc<Esc>")
    assertState(
      """
            fun main() {
            $c
            }
      """.trimIndent(),
    )
  }

  // The option is local to buffer, so `:setlocal` is enough to change it for the current buffer
  @Test
  fun `test setlocal noautoindent affects the current buffer`() {
    configureByText(
      """
            fun main() {
                ${c}println("hi")
            }
      """.trimIndent(),
    )
    enterCommand("setlocal noautoindent")
    typeText("ccx<Esc>")
    assertState(
      """
            fun main() {
            ${c}x
            }
      """.trimIndent(),
    )
  }

  @Test
  fun `test autoindent is on by default`() {
    configureByText(
      """
            fun main() {
                ${c}println("hi")
            }
      """.trimIndent(),
    )
    typeText("ccx<Esc>")
    assertState(
      """
            fun main() {
                ${c}x
            }
      """.trimIndent(),
    )
  }

  // With 'autoindent' on, the copied indent is deleted again if nothing is typed. The results are from `nvim --clean`

  @Test
  fun `test o and immediate escape leaves an empty line`() {
    configureByText("    ${c}foo\n    bar")
    typeText("o<Esc>")
    assertState("    foo\n$c\n    bar")
  }

  @Test
  fun `test moving to another line before escape still empties the opened line`() {
    configureByText("    ${c}foo\n    bar")
    typeText("o<Up><Esc>")
    assertState("   $c foo\n\n    bar")
  }

  @Test
  fun `test cc and moving to another line before escape keeps the indent of that line`() {
    configureByText("    foo\n    ${c}bar")
    typeText("cc<Up><Esc>")
    assertState("   $c foo\n")
  }

  @Test
  fun `test enter in the middle of a line keeps the indent before the text`() {
    configureByText("    ${c}foo\n    bar")
    typeText("i<CR><Esc>")
    assertState("    \n   $c foo\n    bar")
  }

  @Test
  fun `test repeating o and immediate escape leaves an empty line`() {
    configureByText("    ${c}foo\n    bar")
    typeText("o<Esc>j.")
    assertState("    foo\n\n    bar\n$c")
  }
}
