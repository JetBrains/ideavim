/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.motion.search

import com.maddyhome.idea.vim.state.mode.Mode
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test

class SearchWholeWordForwardActionTest : VimTestCase() {
  @Test
  fun `test with tabs`() {
    val before = """
  .he${c}llo 1
  .hello 2
  .hello 3
    """.trimIndent().dotToTab()
    val keys = "**"
    val after = """
  .hello 1
  .hello 2
  .${c}hello 3
    """.trimIndent().dotToTab()
    doTest(keys, before, after, Mode.NORMAL())
  }

  @Test
  fun `test backward search on empty string`() {
    doTest("*", "", "", Mode.NORMAL())
    assertPluginError(false)
  }

  @Test
  fun `test last dot`() {
    doTest(
      "*",
      """
          I found it in a legendary land
          all rocks and lavender and tufted grass,
          where it was settled on some sodden sand
          hard by the torrent of a mountain pass$c.
      """.trimIndent(),
      """
          I found it in a legendary land
          all rocks and lavender and tufted grass,
          where it was settled on some sodden sand
          hard by the torrent of a mountain pass$c.
      """.trimIndent(),
      Mode.NORMAL(),
    )
  }

  @Test
  fun `test repeated star search wraps around`() {
    configureByText(
      """
      aaa
      abc
      def
      abc
      dfg
      abc
      agg
      abc
      xyz
      """.trimIndent(),
    )
    typeText("5j") // move to line 5, "abc"
    assertPosition(5, 0)

    typeText("*")
    assertPosition(7, 0) // next "abc" forward

    typeText("*")
    assertPosition(1, 0) // wraps to first "abc"

    typeText("*")
    assertPosition(3, 0)

    typeText("*")
    assertPosition(5, 0)

    typeText("*")
    assertPosition(7, 0)

    typeText("*")
    assertPosition(1, 0) // wraps again

    typeText("*")
    assertPosition(3, 0)

    typeText("*")
    assertPosition(5, 0)
  }

  @Test
  fun `test word with asterisk in iskeyword`() {
    configureByText(
      """
      foo
      foo$c*
      foo.
      foo*
      """.trimIndent(),
    )
    enterCommand("set iskeyword+=*,.")
    typeText("*")
    assertPosition(3, 0)
  }

  @Test
  fun `test word with dot in iskeyword`() {
    configureByText(
      """
      foo$c.
      foo
      foo*
      foo.
      """.trimIndent(),
    )
    enterCommand("set iskeyword+=*,.")
    typeText("*")
    assertPosition(3, 0)
  }

  @Test
  fun `test word with tilde in iskeyword`() {
    configureByText(
      """
      ${c}a~b
      ab
      a~b
      """.trimIndent(),
    )
    enterCommand("set iskeyword+=~")
    typeText("*")
    assertPosition(2, 0)
  }

  @Test
  fun `test word with backslash and brackets in iskeyword`() {
    configureByText(
      """
      ${c}a\[b]
      ab
      a\[b]
      """.trimIndent(),
    )
    enterCommand("set iskeyword+=\\,[,]")
    typeText("*")
    assertPosition(2, 0)
  }

  @Test
  fun `test last word`() {
    doTest(
      "*",
      """
          I found it in a legendary land
          all |pass| rocks and lavender and tufted grass,
          where it was settled on some sodden sand
          hard by the torrent of a mountain pas${c}s
      """.trimIndent(),
      """
          I found it in a legendary land
          all |${c}pass| rocks and lavender and tufted grass,
          where it was settled on some sodden sand
          hard by the torrent of a mountain pass
      """.trimIndent(),
      Mode.NORMAL(),
    )
  }
}
