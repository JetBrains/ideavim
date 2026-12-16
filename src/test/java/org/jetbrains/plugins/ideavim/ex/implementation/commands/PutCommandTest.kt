/*
 * Copyright 2003-2023 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.ex.implementation.commands

import com.maddyhome.idea.vim.api.injector
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test

/**
 * @author Alex Plate
 */
class PutCommandTest : VimTestCase() {
  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.FOLDING, "Neovim doesn't support arbitrary folds")
  fun `test put on collapsed fold pastes after fold`() {
    configureAndFold(
      """
      [folded line
      second folded line]
      ${c}target
      """.trimIndent(),
      "",
    )
    typeText(injector.parser.parseKeys("yy"))
    enterCommand("1put")
    assertState(
      """
      folded line
      second folded line
      ${c}target
      target
      """.trimIndent()
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.FOLDING, "Neovim doesn't support arbitrary folds")
  fun `test put at line zero with collapsed fold pastes above fold`() {
    configureAndFold(
      """
      [folded line
      second folded line]
      ${c}target
      """.trimIndent(),
      "",
    )
    typeText(injector.parser.parseKeys("yy"))
    enterCommand("0put")
    assertState(
      """
      ${c}target
      folded line
      second folded line
      target
      """.trimIndent()
    )
  }

  // VIM-550 |:put|
  @Test
  fun `test put creates new line`() {
    configureByText("Test\n" + "Hello <caret>World!\n")
    typeText(injector.parser.parseKeys("\"ayw"))
    typeText(commandToKeys("put a"))
    assertState(
      "Test\n" +
        "Hello World!\n" +
        "<caret>World\n",
    )
  }

  // VIM-551 |:put|
  @Test
  fun `test put default`() {
    configureByText("<caret>Hello World!\n")
    typeText(injector.parser.parseKeys("yw"))
    typeText(commandToKeys("put"))
    assertState("Hello World!\n" + "<caret>Hello \n")
  }

  @Test
  fun `test put and undo`() {
    configureByText(
      """
      Line 1
      Line ${c}2
      Line 3
      """.trimIndent()
    )
    typeText(injector.parser.parseKeys("yy"))
    enterCommand("put")
    assertState(
      """
      Line 1
      Line 2
      ${c}Line 2
      Line 3
      """.trimIndent()
    )

    typeText("u")
    assertState(
      """
      Line 1
      Line ${c}2
      Line 3
      """.trimIndent()
    )
  }

  @Test
  fun `test put from register and undo`() {
    configureByText(
      """
      First line
      Second ${c}line
      Third line
      """.trimIndent()
    )
    typeText(injector.parser.parseKeys("\"ayy"))
    enterCommand("put a")
    assertState(
      """
      First line
      Second line
      ${c}Second line
      Third line
      """.trimIndent()
    )

    typeText("u")
    assertState(
      """
      First line
      Second ${c}line
      Third line
      """.trimIndent()
    )
  }

  @Test
  fun `test put from macro with control charachters`() {
    configureByText("")
    typeText(injector.parser.parseKeys("qaiHello<Esc>q"))
    typeText(injector.parser.parseKeys("\"ap"))
    assertState("HelloiHello" + 27.toChar())
  }

  @Test
  fun `test put with line number and undo`() {
    configureByText(
      """
      Line 1
      Line ${c}2
      Line 3
      Line 4
      """.trimIndent()
    )
    typeText(injector.parser.parseKeys("yy"))
    enterCommand("1put")
    assertState(
      """
      Line 1
      ${c}Line 2
      Line 2
      Line 3
      Line 4
      """.trimIndent()
    )

    typeText("u")
    assertState(
      """
      Line 1
      Line ${c}2
      Line 3
      Line 4
      """.trimIndent()
    )
  }

  @Test
  fun `test put and undo with ideaoldundo`() {
    configureByText(
      """
      Line 1
      Line ${c}2
      Line 3
      """.trimIndent()
    )
    typeText(injector.parser.parseKeys("yy"))
    try {
      enterCommand("set ideaoldundo")
      enterCommand("put")
      assertState(
        """
      Line 1
      Line 2
      ${c}Line 2
      Line 3
      """.trimIndent()
      )

      typeText("u")
      assertState(
        """
      Line 1
      Line ${c}2
      Line 3
      """.trimIndent()
      )
    } finally {
      enterCommand("set noideaoldundo")
    }
  }

  @Test
  fun `test put from register and undo with ideaoldundo`() {
    configureByText(
      """
      First line
      Second ${c}line
      Third line
      """.trimIndent()
    )
    typeText(injector.parser.parseKeys("\"ayy"))
    try {
      enterCommand("set ideaoldundo")
      enterCommand("put a")
      assertState(
        """
      First line
      Second line
      ${c}Second line
      Third line
      """.trimIndent()
      )

      typeText("u")
      assertState(
        """
      First line
      Second ${c}line
      Third line
      """.trimIndent()
      )
    } finally {
      enterCommand("set noideaoldundo")
    }
  }

  @Test
  fun `test put with line number and undo with ideaoldundo`() {
    configureByText(
      """
      Line 1
      Line ${c}2
      Line 3
      Line 4
      """.trimIndent()
    )
    typeText(injector.parser.parseKeys("yy"))
    try {
      enterCommand("set ideaoldundo")
      enterCommand("1put")
      assertState(
        """
      Line 1
      ${c}Line 2
      Line 2
      Line 3
      Line 4
      """.trimIndent()
      )

      typeText("u")
      assertState(
        """
      Line 1
      Line ${c}2
      Line 3
      Line 4
      """.trimIndent()
      )
    } finally {
      enterCommand("set noideaoldundo")
    }
  }
}
