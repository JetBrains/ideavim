/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.motion.mark

import com.intellij.idea.TestFor
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test

/**
 * Tests for the tag stack, see "h tag-stack"
 *
 * Step 1 of VIM-1370: `<C-T>` is its own command, not an alias of `<C-O>`. It walks the tag stack, and with an empty
 * stack it fails with E73 instead of falling back to the jump list.
 */
class TagStackTest : VimTestCase() {
  private val text = """
        I found ${c}it in a legendary land
        all rocks and lavender and tufted grass,
        where it was settled on some sodden sand
        hard by the torrent of a mountain pass.
  """.trimIndent()

  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test ctrl-t follows the tag origin after inserting a line above it`() {
    configureByText(text)
    typeText("2G<C-]>")
    typeText("ggOheader<Esc>")

    typeText("<C-T>")

    assertPosition(2, 0)
  }

  @TestFor(issues = ["VIM-1919"])
  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test ctrl-t returns to the start of the origin line broken by enter`() {
    configureByText(text)
    typeText("2G<C-]>")
    typeText("2G0i<CR><Esc>gg")

    typeText("<C-T>")

    assertPosition(1, 0)
  }

  @TestFor(issues = ["VIM-1919"])
  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test ctrl-t follows the tag origin after putting a line right above it`() {
    configureByText(text)
    typeText("2G<C-]>")
    typeText("2GyyPgg")

    typeText("<C-T>")

    assertPosition(2, 0)
  }

  @TestFor(issues = ["VIM-1919"])
  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test ctrl-t stays on the origin line after a characterwise put breaks it`() {
    configureByText(text)
    typeText("2G<C-]>")
    typeText("gglvjy2G0Pgg")

    typeText("<C-T>")

    assertPosition(1, 0)
  }

  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test deleting lines preserves both tag entries at the same position`() {
    configureByText(text)
    typeText("2G<C-]>")
    typeText("j<C-]>")
    typeText("2GddG")

    typeText("<C-T>")
    assertPosition(1, 0)
    typeText("<C-T>")

    assertPluginError(false)
    assertPosition(1, 0)
  }

  @TestWithoutNeovim(SkipNeovimReason.PLUGIN_ERROR)
  @Test
  fun `test ctrl-t with empty tag stack reports error`() {
    configureByText(text)
    typeText("<C-T>")
    assertPluginError(true)
    assertPluginErrorMessage("E73: Tag stack empty")
  }

  @TestWithoutNeovim(SkipNeovimReason.PLUGIN_ERROR)
  @Test
  fun `test ctrl-t with count and empty tag stack reports error`() {
    configureByText(text)
    typeText("2<C-T>")
    assertPluginError(true)
    assertPluginErrorMessage("E73: Tag stack empty")
  }

  @TestWithoutNeovim(SkipNeovimReason.PLUGIN_ERROR)
  @Test
  fun `test ctrl-t with empty tag stack does not move caret`() {
    configureByText(text)
    enterSearch("sodden")
    assertPosition(2, 29)

    typeText("<C-T>")

    // The jump list holds the position we searched from, but the tag stack is empty - <C-T> must not use it
    assertPosition(2, 29)
  }

  @TestWithoutNeovim(SkipNeovimReason.PLUGIN_ERROR)
  @Test
  fun `test ctrl-t with empty tag stack does not consume the jump list`() {
    configureByText(text)
    enterSearch("sodden")
    enterSearch("torrent")
    assertPosition(3, 12)

    typeText("<C-T>")
    typeText("<C-O>")

    // The failed <C-T> must not have advanced the jump list, so this is the first step back, not the second
    assertPosition(2, 29)
  }

  @Test
  fun `test ctrl-o still walks the jump list`() {
    configureByText(text)
    enterSearch("sodden")

    typeText("<C-O>")

    assertPosition(0, 8)
  }

  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test ctrl-bracket records the position it was made from`() {
    configureByText(text)
    typeText("<C-]>")

    // Not a tag jump, so the stack is untouched by it
    typeText("G")

    typeText("<C-T>")
    assertPluginError(false)
    assertPosition(0, 8)
  }

  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test ctrl-t walks back through several tag jumps`() {
    configureByText(text)
    typeText("<C-]>")
    typeText("j0")
    typeText("<C-]>")
    typeText("G")

    typeText("<C-T>")
    assertPosition(1, 0)

    typeText("<C-T>")
    assertPosition(0, 8)
  }

  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test two tag jumps from the same place are both on the stack`() {
    configureByText(text)

    // Same place, same tag - still two separate tag jumps, the stack does not merge them
    typeText("<C-]>")
    typeText("<C-]>")
    typeText("G")

    typeText("<C-T>")
    assertPluginError(false)
    assertPosition(0, 8)

    typeText("G")
    typeText("<C-T>")
    assertPluginError(false)
    assertPosition(0, 8)
  }

  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test ctrl-t at the bottom of the tag stack reports error`() {
    configureByText(text)
    typeText("<C-]>")
    typeText("G")

    typeText("<C-T>")
    assertPluginError(false)

    typeText("<C-T>")
    assertPluginError(true)
    assertPluginErrorMessage("E555: At bottom of tag stack")
  }

  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test ctrl-bracket also adds to the jump list`() {
    configureByText(text)
    typeText("<C-]>")

    // A plain motion, so <C-O> can only work if <C-]> recorded a jump of its own
    typeText("j")

    typeText("<C-O>")
    assertPosition(0, 8)
  }

  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test ctrl-bracket with no identifier on the line does not push`() {
    configureByText(
      """
        ${c}
        all rocks and lavender and tufted grass,
      """.trimIndent(),
    )
    typeText("<C-]>")
    typeText("G")

    typeText("<C-T>")
    assertPluginError(true)
    assertPluginErrorMessage("E73: Tag stack empty")
  }

  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test ctrl-t with count walks several entries back`() {
    configureByText(text)
    typeText("<C-]>")
    typeText("j0")
    typeText("<C-]>")
    typeText("j0")
    typeText("<C-]>")
    typeText("G")

    typeText("2<C-T>")

    assertPluginError(false)
    assertPosition(1, 0)
  }

  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test ctrl-t with count past the bottom reports error`() {
    configureByText(text)
    typeText("<C-]>")
    typeText("G")

    typeText("3<C-T>")

    assertPluginError(true)
    assertPluginErrorMessage("E555: At bottom of tag stack")
  }

  /**
   * Leaves three entries on the stack, jumped from (0, 8), (1, 0) and (2, 0)
   */
  private fun configureWithThreeTagJumps() {
    configureByText(text)
    typeText("<C-]>")
    typeText("j0")
    typeText("<C-]>")
    typeText("j0")
    typeText("<C-]>")
  }

  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test a new tag jump drops the entries walked back past`() {
    configureWithThreeTagJumps()
    typeText("2<C-T>")

    typeText("<C-]>")

    enterCommand("tags")
    assertExOutput(
      """  # TO tag         FROM line  in file/text
        |  1  1 it                  1  I found it in a legendary land
        |  2  1 all                 2  all rocks and lavender and tufted grass,
        |>
      """.trimMargin(),
    )
  }

  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test walking back cannot reach a dropped entry`() {
    configureWithThreeTagJumps()
    typeText("2<C-T>")
    typeText("<C-]>")
    typeText("G")

    typeText("<C-T>")
    assertPosition(1, 0)

    typeText("<C-T>")
    assertPosition(0, 8)

    typeText("<C-T>")
    assertPluginError(true)
    assertPluginErrorMessage("E555: At bottom of tag stack")
  }

  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test a tag jump from the bottom of the stack drops everything above it`() {
    configureWithThreeTagJumps()
    typeText("3<C-T>")

    typeText("<C-]>")

    enterCommand("tags")
    assertExOutput(
      """  # TO tag         FROM line  in file/text
        |  1  1 it                  1  I found it in a legendary land
        |>
      """.trimMargin(),
    )
  }

  /**
   * A line per tag jump, so the stack can be filled past its limit
   */
  private val twentyOneLines = """
        tag01 rocks and lavender
        tag02 rocks and lavender
        tag03 rocks and lavender
        tag04 rocks and lavender
        tag05 rocks and lavender
        tag06 rocks and lavender
        tag07 rocks and lavender
        tag08 rocks and lavender
        tag09 rocks and lavender
        tag10 rocks and lavender
        tag11 rocks and lavender
        tag12 rocks and lavender
        tag13 rocks and lavender
        tag14 rocks and lavender
        tag15 rocks and lavender
        tag16 rocks and lavender
        tag17 rocks and lavender
        tag18 rocks and lavender
        tag19 rocks and lavender
        tag20 rocks and lavender
        tag21 rocks and lavender
  """.trimIndent()

  /**
   * Presses `<C-]>` on every line, leaving one more tag jump than the stack can hold
   */
  private fun fillStackPastItsLimit() {
    configureByText(twentyOneLines)
    typeText("<C-]>")
    repeat(20) {
      typeText("j0")
      typeText("<C-]>")
    }
  }

  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test the stack holds no more than twenty entries`() {
    fillStackPastItsLimit()

    // Twenty steps back reach the bottom, which is the second tag jump - the first one has been dropped
    typeText("20<C-T>")

    assertPluginError(false)
    assertPosition(1, 0)
  }

  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test the oldest entry is dropped once the stack is full`() {
    fillStackPastItsLimit()

    typeText("21<C-T>")

    assertPluginError(true)
    assertPluginErrorMessage("E555: At bottom of tag stack")
  }

  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test the newest entry survives when the stack overflows`() {
    fillStackPastItsLimit()
    typeText("G")

    typeText("<C-T>")

    // The last tag jump was made from the twenty first line
    assertPosition(20, 0)
  }

  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test clearjumps does not clear the tag stack`() {
    configureByText(text)
    typeText("<C-]>")

    enterCommand("clearjumps")

    // The two stacks are separate in Vim, even though we scope them the same way
    enterCommand("tags")
    assertExOutput(
      """  # TO tag         FROM line  in file/text
        |  1  1 it                  1  I found it in a legendary land
        |>
      """.trimMargin(),
    )
  }

  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test ctrl-t records the position it left in the jump list`() {
    configureByText(text)
    typeText("<C-]>")
    typeText("G")

    typeText("<C-T>")
    assertPosition(0, 8)

    // <C-T> is a jump, so <C-O> comes back to where it was pressed
    typeText("<C-O>")
    assertPosition(3, 0)
  }
}
