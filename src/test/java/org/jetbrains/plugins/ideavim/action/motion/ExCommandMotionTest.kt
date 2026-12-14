/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.motion

import com.maddyhome.idea.vim.state.mode.Mode
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test

class ExCommandMotionTest : VimTestCase() {
  @Test
  fun `test change with operator-pending mapping that selects text with normal command`() {
    configureByText("${c}test_func(\"123\")")
    enterCommand("onoremap in\" :<C-U>normal! f\"vi\"<CR>")
    typeText("cin\"")
    assertState("test_func(\"${c}\")")
    assertMode(Mode.INSERT)
  }

  @Test
  fun `test yank with operator-pending mapping that selects text with normal command`() {
    configureByText("${c}test_func(\"123\")")
    enterCommand("onoremap in( :<C-U>normal! f(vi(<CR>")
    typeText("yin(")
    assertState("test_func(${c}\"123\")")
    assertMode(Mode.NORMAL())
    assertRegister('0', "\"123\"")
  }

  @Test
  fun `test delete with operator-pending mapping that selects lines with normal command`() {
    configureByText(
      """
        |${c}one
        |two
        |three
        |four
      """.trimMargin()
    )
    enterCommand("onoremap il :<C-U>normal! jVj<CR>")
    typeText("dil")
    assertState(
      """
        |one
        |${c}four
      """.trimMargin()
    )
    assertMode(Mode.NORMAL())
  }

  @Test
  fun `test delete with ex command motion`() {
    configureByText("${c}alpha bravo charlie")
    typeText("d:normal! 6l<CR>")
    assertState("${c}bravo charlie")
    assertMode(Mode.NORMAL())
  }

  @Test
  fun `test yank into named register with operator-pending mapping that selects text with normal command`() {
    configureByText("${c}test_func(\"123\")")
    enterCommand("onoremap in\" :<C-U>normal! f\"vi\"<CR>")
    typeText("\"ayin\"")
    assertRegister('a', "123")
  }

  @Test
  fun `test repeat change with operator-pending mapping that selects text with normal command`() {
    configureByText(
      """
        |${c}first("123")
        |second("456")
      """.trimMargin()
    )
    enterCommand("onoremap in\" :<C-U>normal! f\"vi\"<CR>")
    typeText("cin\"new<Esc>j0.")
    assertState(
      """
        |first("new")
        |second("ne${c}w")
      """.trimMargin()
    )
  }

  @Test
  fun `test repeat delete with ex command motion`() {
    configureByText("${c}alpha bravo charlie")
    typeText("d:normal! 6l<CR>.")
    assertState("${c}charlie")
  }

  // VIM-3509
  @Test
  fun `test delete lines with normal command as motion`() {
    configureByText(
      """
        |${c}1
        |2
        |3
        |4
        |5
        |6
        |7
      """.trimMargin()
    )
    typeText("d:normal5j<CR>")
    assertState(
      """
        |${c}6
        |7
      """.trimMargin()
    )
  }

  // VIM-3509
  @Test
  fun `test delete with operator-pending mapping that selects a paragraph linewise`() {
    configureByText(
      """
        |one
        |
        |${c}two
        |three
        |
        |four
      """.trimMargin()
    )
    enterCommand("omap ap2 :normal Vip<CR>")
    typeText("dap2")
    assertState(
      """
        |one
        |
        |${c}
        |four
      """.trimMargin()
    )
  }
}
