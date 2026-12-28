/*
 * Copyright 2003-2024 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.group.search

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.util.DocumentUtil
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Search highlights are asserted as `«…»` for a normal match ([com.intellij.openapi.editor.colors.EditorColors.TEXT_SEARCH_RESULT_ATTRIBUTES])
 * and `‷…‴` for the current match (the same attributes plus a box, IdeaVim's equivalent of Vim's `hl-CurSearch`).
 *
 * IdeaVim only draws the box while `'incsearch'` is previewing the pattern being typed - see VIM-4308. Once the search
 * is accepted, every match looks the same again, and `n`, `N`, caret movement, document edits, toggling `'hlsearch'`
 * and switching windows all leave it that way. So no test in this class expects `‷…‴`; the ones that do live in
 * [IncsearchTests] and friends, where the command line is still open.
 *
 * Vim's own mechanism is different - `CurSearch` is applied to the match under each window's cursor whenever the
 * highlights are visible, and it follows the cursor. It is invisible in practice, because Vim's default colour scheme
 * links `CurSearch` to `Search`, so the two are drawn identically unless the user defines `CurSearch` themselves.
 * Neovim's default scheme does define it, which is why the box shows up there. IdeaVim has no colour scheme key for the
 * current match - the box is hardcoded and cannot be turned off - so it follows what a stock Vim looks like rather than
 * what Vim's internals do. Verified against Vim 9.1 (patches 1-1752) and Neovim 0.12.
 */
class SearchHighlightsTest : VimTestCase() {
  @Test
  fun `test highlight search results`() {
    configureByText(
      """I found it in a legendary land
           |${c}all rocks and lavender and tufted grass,
           |where it was settled on some sodden sand
           |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
    enterCommand("set hlsearch")

    val pattern = "and"
    enterSearch(pattern)

    assertSearchHighlights(
      pattern,
      """I found it in a legendary l«and»
           |all rocks «and» lavender «and» tufted grass,
           |where it was settled on some sodden s«and»
           |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
  }

  @Test
  fun `test star search with smartcase highlights case-insensitive matches`() {
    configureByText("${c}Lorem ipsum lorem ipsum")
    enterCommand("set hlsearch")
    enterCommand("set ignorecase")
    enterCommand("set smartcase")

    // `*` ignores smartcase, so the lowercase occurrence must be highlighted too
    typeText("*")

    assertSearchHighlights(
      "\\<Lorem\\>",
      "«Lorem» ipsum «lorem» ipsum",
    )
  }

  @Test
  fun `test search removes previous search highlights`() {
    configureByText(
      """I found it in a legendary land
         |${c}all rocks and lavender and tufted grass,
         |where it was settled on some sodden sand
         |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
    enterCommand("set hlsearch")

    val pattern = "and"
    enterSearch("mountain")
    enterSearch(pattern)

    assertSearchHighlights(
      pattern,
      """I found it in a legendary l«and»
           |all rocks «and» lavender «and» tufted grass,
           |where it was settled on some sodden s«and»
           |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
  }

  @Test
  fun `test no highlights for unmatched search`() {
    configureByText(
      """I found it in a legendary land
         |${c}all rocks and lavender and tufted grass,
         |where it was settled on some sodden sand
         |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
    enterCommand("set hlsearch")
    enterSearch("zzzz")
    assertNoSearchHighlights()
  }

  @Test
  fun `test nohlsearch command removes highlights`() {
    configureByText(
      """I found it in a legendary land
         |${c}all rocks and lavender and tufted grass,
         |where it was settled on some sodden sand
         |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
    enterCommand("set hlsearch")
    enterSearch("and")
    enterCommand("nohlsearch")
    assertNoSearchHighlights()
  }

  @Test
  fun `test set 'hlsearch' option after nohlsearch command shows highlights`() {
    configureByText(
      """I found it in a legendary land
         |${c}all rocks and lavender and tufted grass,
         |where it was settled on some sodden sand
         |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
    enterCommand("set hlsearch")

    val pattern = "and"
    enterSearch(pattern)
    enterCommand("nohlsearch")
    enterCommand("set hlsearch")

    assertSearchHighlights(
      pattern,
      """I found it in a legendary l«and»
           |all rocks «and» lavender «and» tufted grass,
           |where it was settled on some sodden s«and»
           |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
  }

  @Test
  fun `test find next after nohlsearch command shows highlights`() {
    configureByText(
      """I found it in a legendary land
         |${c}all rocks and lavender and tufted grass,
         |where it was settled on some sodden sand
         |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
    enterCommand("set hlsearch")

    val pattern = "and"
    enterSearch(pattern)
    enterCommand("nohlsearch")
    typeText("n")

    assertSearchHighlights(
      pattern,
      """I found it in a legendary l«and»
           |all rocks «and» lavender «and» tufted grass,
           |where it was settled on some sodden s«and»
           |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
  }

  @Test
  fun `test nohlsearch correctly resets incsearch highlights after deleting last occurrence`() {
    // Crazy edge case bug. With incsearch enabled, search for something with only one occurrence, delete it, call
    // :nohlsearch, undo and search next - highlights don't work anymore
    configureByText(
      """I found it in a legendary land
        |${c}all rocks and lavender and tufted grass,
        |where it was settled on some sodden sand
        |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
    enterCommand("set hlsearch incsearch")

    val pattern = "lavender"
    enterSearch(pattern)
    typeText("dd")
    enterCommand("nohlsearch")
    typeText("u", "n")

    assertSearchHighlights(
      pattern,
      """I found it in a legendary land
        |all rocks and «lavender» and tufted grass,
        |where it was settled on some sodden sand
        |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
  }

  @Test
  fun `test nohlsearch option hides search highlights`() {
    configureByText(
      """I found it in a legendary land
         |${c}all rocks and lavender and tufted grass,
         |where it was settled on some sodden sand
         |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
    enterCommand("set hlsearch")
    enterSearch("and")
    enterCommand("set nohlsearch")
    assertNoSearchHighlights()
  }

  @Test
  fun `test setting hlsearch option shows search highlights for last search`() {
    configureByText(
      """I found it in a legendary land
         |${c}all rocks and lavender and tufted grass,
         |where it was settled on some sodden sand
         |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )

    val pattern = "and"
    enterSearch(pattern)
    enterCommand("set hlsearch")

    assertSearchHighlights(
      pattern,
      """I found it in a legendary l«and»
           |all rocks «and» lavender «and» tufted grass,
           |where it was settled on some sodden s«and»
           |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
  }

  @Test
  fun `test deleting text moves search highlights`() {
    configureByText(
      """I found it in a legendary land
         |${c}all rocks and lavender and tufted grass,
         |where it was settled on some sodden sand
         |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
    enterCommand("set hlsearch")

    val pattern = "and"
    enterSearch(pattern)
    typeText("b", "dw") // deletes "rocks "

    assertSearchHighlights(
      pattern,
      """I found it in a legendary l«and»
           |all «and» lavender «and» tufted grass,
           |where it was settled on some sodden s«and»
           |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
  }

  @Test
  fun `test deleting match removes search highlight`() {
    configureByText(
      """I found it in a legendary land
         |${c}all rocks and lavender and tufted grass,
         |where it was settled on some sodden sand
         |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
    enterCommand("set hlsearch")

    val pattern = "and"
    enterSearch(pattern)
    typeText("dw") // deletes first "and " on line 2

    assertSearchHighlights(
      pattern,
      """I found it in a legendary l«and»
           |all rocks lavender «and» tufted grass,
           |where it was settled on some sodden s«and»
           |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
  }

  @Test
  fun `test deleting part of match removes search highlight`() {
    configureByText(
      """I found it in a legendary land
         |${c}all rocks and lavender and tufted grass,
         |where it was settled on some sodden sand
         |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
    enterCommand("set hlsearch")

    val pattern = "and"
    enterSearch(pattern)
    typeText("xx") // deletes "an" from first "and" on line 2

    assertSearchHighlights(
      pattern,
      """I found it in a legendary l«and»
           |all rocks d lavender «and» tufted grass,
           |where it was settled on some sodden s«and»
           |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
  }

  @Test
  fun `test deleting part of match keeps highlight if pattern still matches`() {
    configureByText(
      """I found it in a legendary land
             |${c}all rocks and lavender and tufted grass,
             |where it was settled on some sodden sand
             |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
    enterCommand("set hlsearch")

    val pattern = """\<s\w*d\>""" // Should match "settled" and "sand"
    enterSearch(pattern)
    typeText("l", "xxx") // Change "settled" to "sled"

    assertSearchHighlights(
      pattern,
      """I found it in a legendary land
           |all rocks and lavender and tufted grass,
           |where it was «sled» on some sodden «sand»
           |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
  }

  @Test
  fun `test inserting text moves search highlights`() {
    configureByText(
      """I found it in a legendary land
         |${c}all rocks and lavender and tufted grass,
         |where it was settled on some sodden sand
         |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
    enterCommand("set hlsearch")

    val pattern = "and"
    enterSearch(pattern)
    typeText("h", "i", ", trees") // inserts ", trees" before first "and" on line 2

    assertSearchHighlights(
      pattern,
      """I found it in a legendary l«and»
           |all rocks, trees «and» lavender «and» tufted grass,
           |where it was settled on some sodden s«and»
           |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
  }

  @Test
  fun `test inserting text inside match removes search highlight`() {
    configureByText(
      """I found it in a legendary land
         |${c}all rocks and lavender and tufted grass,
         |where it was settled on some sodden sand
         |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
    enterCommand("set hlsearch")

    val pattern = "and"
    enterSearch(pattern)
    typeText("l", "i", "FOO") // inserts "FOO" inside first "and" - "aFOOnd"

    assertSearchHighlights(
      pattern,
      """I found it in a legendary l«and»
           |all rocks aFOOnd lavender «and» tufted grass,
           |where it was settled on some sodden s«and»
           |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
  }

  @Test
  fun `test inserting text inside match keeps highlight if pattern still matches`() {
    configureByText(
      """I found it in a legendary land
         |${c}all rocks and lavender and tufted grass,
         |where it was settled on some sodden sand
         |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
    enterCommand("set hlsearch")

    val pattern = """\<s\w*d\>""" // Should match "settled" and "sand"
    enterSearch(pattern)
    typeText("l", "i", "FOO", "<Esc>") // Change "settled" to "sFOOettled"

    assertSearchHighlights(
      pattern,
      """I found it in a legendary land
           |all rocks and lavender and tufted grass,
           |where it was «sFOOettled» on some sodden «sand»
           |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
  }

  @Test
  fun `test inserting text shows highlight if it contains matches`() {
    configureByText(
      """I found it in a legendary land
         |${c}all rocks and lavender and tufted grass,
         |where it was settled on some sodden sand
         |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
    enterCommand("set hlsearch")

    val pattern = "and"
    enterSearch(pattern)
    typeText("o", "and then I saw a cat and a dog", "<Esc>")

    assertSearchHighlights(
      pattern,
      """I found it in a legendary l«and»
           |all rocks «and» lavender «and» tufted grass,
           |«and» then I saw a cat «and» a dog
           |where it was settled on some sodden s«and»
           |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
  }

  @Test
  fun `test replacing text moves search highlights`() {
    val pattern = "and"
    configureByText(
      """I found it in a legendary land
           |${c}all rocks and lavender and tufted grass,
           |where it was settled on some sodden sand
           |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
    enterCommand("set hlsearch")

    enterSearch(pattern)
    typeText("b", "cw", "boulders", "<Esc>") // Replaces "rocks" with "boulders" on line 2

    assertSearchHighlights(
      pattern,
      """I found it in a legendary l«and»
           |all boulders «and» lavender «and» tufted grass,
           |where it was settled on some sodden s«and»
           |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
  }

  @Test
  fun `test replacing text inside match removes search highlight`() {
    configureByText(
      """I found it in a legendary land
         |${c}all rocks and lavender and tufted grass,
         |where it was settled on some sodden sand
         |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
    enterCommand("set hlsearch")

    val pattern = "and"
    enterSearch(pattern)
    typeText("l", "cw", "lso", "<Esc>") // replaces "nd" in first "and" with "lso" on line 2

    assertSearchHighlights(
      pattern,
      """I found it in a legendary l«and»
         |all rocks also lavender «and» tufted grass,
         |where it was settled on some sodden s«and»
         |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
  }

  @Test
  fun `test replacing text shows highlight if it contains matches`() {
    configureByText(
      """I found it in a legendary land
          |${c}all rocks and lavender and tufted grass,
          |where it was settled on some sodden sand
          |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
    enterCommand("set hlsearch")

    val pattern = "and"
    enterSearch(pattern)
    typeText("w", "cw", "trees and boulders", "<Esc>")

    assertSearchHighlights(
      pattern,
      """I found it in a legendary l«and»
          |all rocks «and» trees «and» boulders «and» tufted grass,
          |where it was settled on some sodden s«and»
          |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
  }

  @Test
  fun `test replacing text inside match keeps highlight if pattern still matches`() {
    configureByText(
      """I found it in a legendary land
            |${c}all rocks and lavender and tufted grass,
            |where it was settled on some sodden sand
            |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
    enterCommand("set hlsearch")

    val pattern = """\<s\w*d\>""" // Should match "settled" and "sand"
    enterSearch(pattern)
    typeText("l", "ctl", "huff", "<Esc>") // Change "settled" to "shuffled"

    assertSearchHighlights(
      pattern,
      """I found it in a legendary land
            |all rocks and lavender and tufted grass,
            |where it was «shuffled» on some sodden «sand»
            |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
  }

  @Test
  fun `test moving caret does not show or move current match highlight`() {
    configureByText("${c}lorem ipsum lorem ipsum")
    enterCommand("set hlsearch")

    val pattern = "lorem"
    enterSearch(pattern) // Moves the caret to the second occurrence
    assertSearchHighlights(pattern, "«lorem» ipsum «lorem» ipsum")

    typeText("gg0") // Back to the first occurrence
    assertSearchHighlights(pattern, "«lorem» ipsum «lorem» ipsum")
  }

  @Test
  fun `test editing text does not show current match highlight under caret`() {
    configureByText("${c}lorem ipsum XXlorem ipsum")
    enterCommand("set hlsearch")

    val pattern = "lorem"
    enterSearch(pattern) // Moves the caret to the second occurrence
    typeText("hh") // Move to the "XX" before the match
    assertSearchHighlights(pattern, "«lorem» ipsum XX«lorem» ipsum")

    // Deleting "XX" doesn't move the caret, but it does move the match under it
    typeText("2x")
    assertSearchHighlights(pattern, "«lorem» ipsum «lorem» ipsum")
  }

  @Test
  fun `test search highlight with tabs`() {
    configureByText("\tfoo")
    enterCommand("set hlsearch")
    val pattern = "foo"
    enterSearch(pattern)
    assertSearchHighlights(pattern, "\t«foo»")
  }

  @Test
  fun `accepting search should not show current match highlight`() {
    configureByText("${c}lorem ipsum lorem ipsum")
    enterCommand("set hlsearch")

    val pattern = "lorem"
    enterSearch(pattern)

    assertSearchHighlights(pattern, "«lorem» ipsum «lorem» ipsum")
  }

  @Test
  fun `n does not show current match highlight`() {
    configureByText("${c}lorem ipsum lorem ipsum")
    enterCommand("set hlsearch")

    val pattern = "lorem"
    enterSearch(pattern)
    typeText("n")

    assertSearchHighlights(pattern, "«lorem» ipsum «lorem» ipsum")
  }

  @Test
  fun `N does not show current match highlight`() {
    configureByText("lorem ipsum ${c}lorem ipsum")
    enterCommand("set hlsearch")

    val pattern = "lorem"
    enterSearch(pattern)
    typeText("N")

    assertSearchHighlights(pattern, "«lorem» ipsum «lorem» ipsum")
  }

  @Test
  fun `moving caret onto a match does not show current match highlight`() {
    configureByText("${c}lorem ipsum lorem ipsum")
    enterCommand("set hlsearch")

    val pattern = "lorem"
    enterSearch(pattern)
    typeText("gg0")

    assertSearchHighlights(pattern, "«lorem» ipsum «lorem» ipsum")
  }

  @Test
  fun `moving caret off a match does not affect current match highlight`() {
    configureByText("${c}lorem ipsum lorem ipsum")
    enterCommand("set hlsearch")

    val pattern = "lorem"
    enterSearch(pattern)
    typeText("$")

    assertSearchHighlights(pattern, "«lorem» ipsum «lorem» ipsum")
  }

  @Test
  fun `accepting incsearch removes current match highlight`() {
    configureByText("${c}lorem ipsum lorem ipsum")
    enterCommand("set hlsearch incsearch")

    val pattern = "lorem"
    typeText("/$pattern")
    typeText("<CR>")

    assertSearchHighlights(pattern, "«lorem» ipsum «lorem» ipsum")
  }

  /**
   * Vim computes 'hlsearch' during redraw, per screen cell, and keeps no highlight objects at all. IdeaVim has to
   * materialise a RangeHighlighter per match, so it only materialises the ones that could be on screen - see
   * [com.maddyhome.idea.vim.helper.SearchHighlights].
   *
   * The viewport is [screenWidth] x [screenHeight] characters in the test fixture, so 200 lines is several screens.
   */
  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `test search highlights do not cover matches far off screen`() {
    configureByLines(200, "lorem ipsum dolor sit amet,")
    enterCommand("set hlsearch")
    enterSearch("lorem")

    val highlightedLines = highlightedLines()
    assertTrue(0 in highlightedLines, "The top of the file is on screen, so its match should be highlighted")
    assertFalse(
      199 in highlightedLines,
      "The last line is several screens away and should not be highlighted, but lines $highlightedLines are",
    )
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `test star search highlights do not cover matches far off screen`() {
    configureByLines(200, "lorem ipsum dolor sit amet,")
    enterCommand("set hlsearch")

    typeText("*")

    val highlightedLines = highlightedLines()
    assertTrue(0 in highlightedLines, "The top of the file is on screen, so its match should be highlighted")
    assertFalse(
      199 in highlightedLines,
      "The last line is several screens away and should not be highlighted, but lines $highlightedLines are",
    )
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `test scrolling highlights the matches that come into view`() {
    configureByLines(200, "lorem ipsum dolor sit amet,")
    enterCommand("set hlsearch")
    enterSearch("lorem")
    assertFalse(199 in highlightedLines(), "The last line starts off screen")

    // Scroll to the end of the file, putting line 180 at the top of the screen
    typeText("181Gzt")
    assertTrue(199 in highlightedLines(), "The last line is now on screen, so its match should be highlighted")

    // ...and back to the top
    typeText("1G")
    assertTrue(0 in highlightedLines(), "The first line is on screen again, so its match should be highlighted")
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `test pattern that backtracks catastrophically stops being highlighted instead of blocking the editor`() {
    configureByText("${c}ab")
    enterCommand("set hlsearch")
    val pattern = "\\v(a+)+b"
    enterSearch(pattern)
    assertSearchHighlights(pattern, "«ab»")

    // A long run of `a` without a `b` makes every match attempt on that line exponential
    ApplicationManager.getApplication().invokeAndWait {
      WriteCommandAction.runWriteCommandAction(fixture.project) {
        fixture.editor.document.insertString(0, "a".repeat(24) + "\n")
      }
    }

    assertNoSearchHighlights()
  }

  // VIM-4399
  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `test search highlights are refreshed after bulk document update`() {
    configureByText("${c}lorem ipsum lorem ipsum")
    enterCommand("set hlsearch")
    val pattern = "lorem"
    enterSearch(pattern)

    ApplicationManager.getApplication().invokeAndWait {
      WriteCommandAction.runWriteCommandAction(fixture.project) {
        val document = fixture.editor.document
        DocumentUtil.executeInBulk(document) {
          document.insertString(0, "lorem dolor\n")
          val lastMatch = document.text.lastIndexOf(pattern)
          document.deleteString(lastMatch, lastMatch + 1)
        }
      }
    }

    assertSearchHighlights(pattern, "«lorem» dolor\n«lorem» ipsum orem ipsum")
  }

  /** The lines that have a search highlight on them, as the markup model actually has it. */
  private fun highlightedLines(): Set<Int> {
    lateinit var lines: Set<Int>
    ApplicationManager.getApplication().invokeAndWait {
      val editor = fixture.editor
      lines = editor.markupModel.allHighlighters
        .map { editor.offsetToLogicalPosition(it.startOffset).line }
        .toSet()
    }
    return lines
  }
}
