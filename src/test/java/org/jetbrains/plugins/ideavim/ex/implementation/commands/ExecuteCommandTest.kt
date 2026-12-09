/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.ex.implementation.commands

import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test

class ExecuteCommandTest : VimTestCase() {

  @Test
  fun `test execute with one expression`() {
    configureByText("\n")
    typeText(commandToKeys("execute 'echo 42'"))
    assertExOutput("42")
  }

  @Test
  fun `test execute with range`() {
    configureByText("\n")
    typeText(commandToKeys("1,2execute 'echo 42'"))
    assertPluginError(true)
  }

  @Test
  fun `test execute multiple expressions`() {
    configureByText("\n")
    typeText(commandToKeys("execute 'echo' 4 + 2 * 3"))
    assertExOutput("10")
  }

  @Test
  fun `test execute adds space between expressions if missing`() {
    configureByText("\n")
    typeText(commandToKeys("execute 'echo ' . \"'result =\"4+2*3.\"'\""))
    assertExOutput("result = 10")
  }

  @Test
  fun `test execute without spaces`() {
    configureByText("\n")
    typeText(commandToKeys("execute('echo '.42)"))
    assertExOutput("42")
  }

  @Test
  fun `test line feed separates commands`() {
    configureByText("\n")
    typeText(commandToKeys("execute \"echo 1\\necho 2\""))
    assertExOutput("1\n2")
  }

  @Test
  fun `test line feed separates commands other than the first`() {
    configureByText("${c}Lorem ipsum")
    typeText(commandToKeys("execute \"echo 1\\nnormal! x\""))
    assertExOutput("1")
    assertState("${c}orem ipsum")
  }

  @Test
  fun `test execute normal with special keys`() {
    configureByText("${c}a(b)c")
    typeText(commandToKeys("execute \"normal \\<Right>x\\<End>\\<BS>\""))
    assertState("ab${c})c")
  }
}
