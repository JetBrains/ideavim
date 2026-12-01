/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.ex.implementation.commands

import com.intellij.idea.TestFor
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimBehaviorDiffers
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test

/**
 * @author Alex Plate
 */
class SubstituteCommandTest : VimTestCase() {
  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test one letter`() {
    doTest(
      exCommand("s/a/b/"),
      """
        |a${c}baba
        |ab
      """.trimMargin(),
      """
        |bbaba
        |ab
      """.trimMargin(),
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test one letter multi per line`() {
    doTest(
      exCommand("s/a/b/g"),
      """
        |a${c}baba
        |ab
      """.trimMargin(),
      """
        |bbbbb
        |ab
      """.trimMargin(),
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test one letter multi per line whole file`() {
    doTest(
      exCommand("%s/a/b/g"),
      """
        |a${c}baba
        |ab
      """.trimMargin(),
      """
        |bbbbb
        |bb
      """.trimMargin(),
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test range from line 0 works like from line 1`() {
    doTest(
      exCommand("0,\$s/a/b/g"),
      """
        |a${c}baba
        |ab
      """.trimMargin(),
      """
        |bbbbb
        |bb
      """.trimMargin(),
    )
  }

  // VIM-3428

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substitute pattern ends with backslash`() {
    doTest(
      exCommand("""s/#/b\\\\/g"""), // :s/#/b\\/g
      "#a#",
      """b\ab\"""
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substitute pattern contains escaped backslash`() {
    doTest(
      exCommand("""s/#/b\\\\c/g"""), // :s/#/b\\c/g
      "#a#",
      """b\cab\c"""
    )
  }

  // VIM-146

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test eoLto quote`() {
    doTest(
      exCommand("s/$/'/g"),
      """
        |${c}one
        |two
      """.trimMargin(),
      """
        |one'
        |two
      """.trimMargin(),
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test soLto quote`() {
    doTest(
      exCommand("s/^/'/g"),
      """
        |${c}one
        |two
      """.trimMargin(),
      """
        |'one
        |two
      """.trimMargin(),
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test dot to nul`() {
    doTest(
      exCommand("s/\\./\\n/g"),
      "${c}one.two.three\n",
      "one\u0000two\u0000three\n",
    )
  }

  // VIM-528

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test groups`() {
    doTest(
      exCommand("s/\\(a\\|b\\)/z\\1/g"),
      "${c}abcdefg",
      "zazbcdefg",
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test ampersand group`() {
    doTest(
      exCommand("s/a\\|b/z&/g"),
      "${c}abcdefg",
      "zazbcdefg",
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test missing group`() {
    doTest(
      exCommand("s/b/<\\7>/"),
      "${c}abc",
      "a<>c",
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test to nl`() {
    doTest(
      exCommand("s/\\./\\r/g"),
      "${c}one.two.three\n",
      "one\ntwo\nthree\n",
    )
  }

  // VIM-289

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test dot to nlDot`() {
    doTest(
      exCommand("s/\\./\\r\\./g"),
      "${c}one.two.three\n",
      "one\n.two\n.three\n",
    )
  }

  // VIM-702

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test end of line to nl`() {
    doTest(
      exCommand("%s/$/\\r/g"),
      """
        ${c}one
        two
        three
        
      """.trimIndent(),
      """
        one
        
        two
        
        three
        
        
        
      """.trimIndent(),
    )
  }

  // VIM-702

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test start of line to nl`() {
    doTest(
      exCommand("%s/^/\\r/g"),
      """
        ${c}one
        two
        three
        
      """.trimIndent(),
      """
        
        one
        
        two
        
        three
        
        
      """.trimIndent(),
    )
  }

  // Tests two things. Firstly, VIM-698, which was a bug in the old regex engine that would skip lines when substituting
  // with newlines and secondly to test the special case of '\n' matching end of file

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substitute newlines`() {
    // Note that this is correct Vim behaviour. AIUI, Vim (and the old regex engine) use '\0' to delimit lines while
    // matching patterns, so when checking for '\n' checks against NULL. This also matches the end of the file, so with
    // this pattern, we get an additional line
    doTest(
      exCommand("%s/\\n/,\\r/"),
      """
          |1
          |2
          |3
          |4
        |""".trimMargin(),
      """
          |1,
          |2,
          |3,
          |4,
          |,
        |""".trimMargin()
    )
  }

  // VIM-2141

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substitute with multiline regex`() {
    doTest(
      exCommand("""%s/<div>\(\_.\{-}\)<\/div>/<h1>\1<\/h1>/"""),
      """
        |<div>
        |    <p>Para1</p>
        |    <p>Para2</p>
        |</div>
        |<div>
        |    <p>Para3
        |           is two lines.</p>
        |    <p>Para4</p>
        |</div>
        |""".trimMargin(),
      """
        |<h1>
        |    <p>Para1</p>
        |    <p>Para2</p>
        |</h1>
        |<h1>
        |    <p>Para3
        |           is two lines.</p>
        |    <p>Para4</p>
        |</h1>
        |""".trimMargin()
    )
  }

  // VIM-2141

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substitute with multiline regex 2`() {
    doTest(
      exCommand("""%s/<div>\(\_.\{-}\)<\/div>/Gone with the div/"""),
      """
        |<div>
        |    <p>Para1</p>
        |    <p>Para2</p>
        |</div>
        |<div>
        |    <p>Para3
        |           is two lines.</p>
        |    <p>Para4</p>
        |</div>
        |""".trimMargin(),
      """
        |Gone with the div
        |Gone with the div
        |""".trimMargin()
    )
  }

  // VIM-2141

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substitute with multiline regex 3`() {
    doTest(
      exCommand("""%s/<p>\(\_.\{-}\)<\/p>/<span>\1<\/span>/"""),
      """
        |<div>
        |    <p>Para1</p>
        |    <p>Para2</p>
        |</div>
        |<div>
        |    <p>Para3
        |           is two lines.</p>
        |    <p>Para4</p>
        |</div>
        |""".trimMargin(),
      """
        |<div>
        |    <span>Para1</span>
        |    <span>Para2</span>
        |</div>
        |<div>
        |    <span>Para3
        |           is two lines.</span>
        |    <span>Para4</span>
        |</div>
        |""".trimMargin()
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test beginning of file atom`() {
    doTest(
      exCommand("""%s/\%^one/three"""),
      """
        one
        ${c}two
        one
        two
      """.trimIndent(),
      """
        three
        two
        one
        two
      """.trimIndent()
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test end of file atom`() {
    doTest(
      exCommand("""%s/two\%$/three"""),
      """
        one
        two
        one
        two
      """.trimIndent(),
      """
        one
        two
        one
        three
      """.trimIndent()
    )
  }


  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test ignorecase option`() {
    doTest(
      exCommand("%s/foo/bar/g"),
      "foo Foo foo\nFoo FOO foo",
      "bar bar bar\nbar bar bar",
    ) {
      enterCommand("set ignorecase")
    }
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test smartcase option`() {
    // smartcase does nothing if ignorecase is not set
    doTest(
      exCommand("%s/foo/bar/g"),
      "foo Foo foo\nFoo FOO foo",
      "bar Foo bar\nFoo FOO bar",
    ) {
      enterCommand("set smartcase")
    }
    doTest(
      exCommand("%s/Foo/bar/g"),
      "foo Foo foo\nFoo FOO foo",
      "foo bar foo\nbar FOO foo",
    ) {
      enterCommand("set smartcase")
    }

    doTest(
      exCommand("%s/foo/bar/g"),
      "foo Foo foo\nFoo FOO foo",
      "bar bar bar\nbar bar bar",
    ) {
      enterCommand("set ignorecase")
    }
    doTest(
      exCommand("%s/Foo/bar/g"),
      "foo Foo foo\nFoo FOO foo",
      "foo bar foo\nbar FOO foo",
    ) {
      enterCommand("set ignorecase")
    }
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test force ignore case flag`() {
    doTest(
      exCommand("%s/foo/bar/gi"),
      "foo Foo foo\nFoo FOO foo",
      "bar bar bar\nbar bar bar",
    )

    doTest(
      exCommand("%s/foo/bar/gi"),
      "foo Foo foo\nFoo FOO foo",
      "bar bar bar\nbar bar bar",
    ) {
      enterCommand("set ignorecase")
    }

    doTest(
      exCommand("%s/foo/bar/gi"),
      "foo Foo foo\nFoo FOO foo",
      "bar bar bar\nbar bar bar",
    ) {
      enterCommand("set smartcase")
    }
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test force match case flag`() {
    doTest(
      exCommand("%s/foo/bar/gI"),
      "foo Foo foo\nFoo FOO foo",
      "bar Foo bar\nFoo FOO bar",
    )

    enterCommand("set ignorecase")
    doTest(
      exCommand("%s/foo/bar/gI"),
      "foo Foo foo\nFoo FOO foo",
      "bar Foo bar\nFoo FOO bar",
    )

    enterCommand("set smartcase")
    doTest(
      exCommand("%s/Foo/bar/gI"),
      "foo Foo foo\nFoo FOO foo",
      "foo bar foo\nbar FOO foo",
    )
  }

  // VIM-864

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test visual substitute doesnt change visual marks`() {
    configureByText("foo\nbar\nbaz\n")
    typeText("V", "j", ":'<,'>s/foo/fuu/<Enter>", "gv", "~")
    assertState("FUU\nBAR\nbaz\n")
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test offset range`() {
    doTest(
      exCommand(".,+2s/a/b/g"),
      "aaa\naa${c}a\naaa\naaa\naaa\n",
      "aaa\nbbb\nbbb\nbbb\naaa\n",
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test with tabs`() {
    doTest(exCommand("s/foo/bar"), "\tfoo", "\tbar")
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test confirm all replaces all in range`() {
    // Make sure the "a" is added as part of the same injector.parser.parseKeys as the <Enter>, as it needs to be available while the
    // <Enter> is processed
    doTest(
      listOf(exCommand(".,\$s/and/AND/gc"), "a"),
      """I found it in a legendary land
        |${c}all rocks and lavender and tufted grass,
        |where it was settled on some sodden sand
        |hard by the torrent of a mountain pass.
      """.trimMargin(),
      """I found it in a legendary land
        |all rocks AND lavender AND tufted grass,
        |${c}where it was settled on some sodden sAND
        |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test confirm all replaces all in rest of range`() {
    // Make sure the "a" is added as part of the same injector.parser.parseKeys as the <Enter>, as it needs to be available while the
    // <Enter> is processed
    doTest(
      listOf(exCommand("%s/and/AND/gc"), "n", "n", "a"),
      """I found it in a legendary land
        |${c}all rocks and lavender and tufted grass,
        |where it was settled on some sodden sand
        |hard by the torrent of a mountain pass.
      """.trimMargin(),
      """I found it in a legendary land
        |all rocks and lavender AND tufted grass,
        |${c}where it was settled on some sodden sAND
        |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test confirm options`() {
    // Make sure the "a" is added as part of the same injector.parser.parseKeys as the <Enter>, as it needs to be available while the
    // <Enter> is processed
    doTest(
      listOf(exCommand("%s/and/AND/gc"), "y", "n", "l"),
      """I found it in a legendary land
        |${c}all rocks and lavender and tufted grass,
        |where it was settled on some sodden sand
        |hard by the torrent of a mountain pass.
      """.trimMargin(),
      """I found it in a legendary lAND
        |${c}all rocks and lavender AND tufted grass,
        |where it was settled on some sodden sand
        |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test confirm options with quit`() {
    // Make sure the "a" is added as part of the same injector.parser.parseKeys as the <Enter>, as it needs to be available while the
    // <Enter> is processed
    doTest(
      listOf(exCommand("%s/and/AND/gc"), "y", "n", "q"),
      """I found it in a legendary land
        |${c}all rocks and lavender and tufted grass,
        |where it was settled on some sodden sand
        |hard by the torrent of a mountain pass.
      """.trimMargin(),
      """I found it in a legendary lAND
        |all rocks and lavender ${c}and tufted grass,
        |where it was settled on some sodden sand
        |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test confirm moves caret to first match`() {
    configureByText(
      """I found it in a legendary land
        |${c}all rocks and lavender and tufted grass,
        |where it was settled on some sodden sand
        |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )

    enterCommand("%s/and/or/gc")
    assertPosition(0, 27)
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test confirm moves caret to next match`() {
    configureByText(
      """I found it in a legendary land
        |${c}all rocks and lavender and tufted grass,
        |where it was settled on some sodden sand
        |hard by the torrent of a mountain pass.
      """.trimMargin(),
    )

    typeText(exCommand("%s/and/or/gc"), "n")
    assertPosition(1, 10)
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test alternative range format`() {
    configureByText(
      """One
        |${c}One
        |One
        |One
        |One
        |One
      """.trimMargin(),
    )

    enterCommand(",+3s/One/Two/g")
    assertState(
      """One
        |Two
        |Two
        |Two
        |${c}Two
        |One
      """.trimMargin(),
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test alternative range format with second dot`() {
    configureByText(
      """One
        |${c}One
        |One
        |One
        |One
        |One
      """.trimMargin(),
    )

    enterCommand(",.+3s/One/Two/g") // todo empty left range!
    assertState(
      """One
        |Two
        |Two
        |Two
        |${c}Two
        |One
      """.trimMargin(),
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substitute pattern becomes last used pattern for search next`() {
    val before = """
       I found it in a legendary land
       ${c}all rocks and lavender and tufted grass,
       where it was settled on some sodden sand
       hard by the torrent of a mountain pass.
    """.trimIndent()
    val after = """
       I found it in a legendary land
       all rocks or lavender ${c}and tufted grass,
       where it was settled on some sodden sand
       hard by the torrent of a mountain pass.
    """.trimIndent()

    doTest(listOf(exCommand("s/and/or"), "n"), before, after)
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test colon-s repeats last substitution`() {
    val before = """
       ${c}I found it in a legendary land
       all rocks and lavender and tufted grass,
       where it was settled on some sodden sand
       hard by the torrent of a mountain pass.
    """.trimIndent()
    val after = """
       I found it in a legendary lor
       ${c}all rocks or lavender and tufted grass,
       where it was settled on some sodden sand
       hard by the torrent of a mountain pass.
    """.trimIndent()

    doTest(listOf(exCommand("s/and/or"), "j", exCommand("s")), before, after)
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test colon-s repeats last substitution without range`() {
    val before = """
       I found it in a legendary land
       ${c}all rocks and lavender and tufted grass,
       where it was settled on some sodden sand
       hard by the torrent of a mountain pass.
    """.trimIndent()
    val after = """
       I founz it in a legendary land
       ${c}all rocks anz lavenzer and tufted grass,
       where it was settled on some sodden sand
       hard by the torrent of a mountain pass.
    """.trimIndent()

    // Convert the first occurrence of d to z in the first two lines. :s will repeat the substitution on the current line
    doTest(listOf(exCommand("1,2s/d/z"), exCommand("s")), before, after)
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test colon-ampersand repeats last substitution without range`() {
    val before = """
       I found it in a legendary land
       ${c}all rocks and lavender and tufted grass,
       where it was settled on some sodden sand
       hard by the torrent of a mountain pass.
    """.trimIndent()
    val after = """
       I founz it in a legendary land
       ${c}all rocks anz lavenzer and tufted grass,
       where it was settled on some sodden sand
       hard by the torrent of a mountain pass.
    """.trimIndent()

    // Convert the first occurrence of d to z in the first two lines. :s will repeat the substitution on the current line
    doTest(listOf(exCommand("1,2s/d/z"), exCommand("&")), before, after)
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test colon-s repeats last substitution with new range`() {
    val before = """
       I found it in a legendary land
       ${c}all rocks and lavender and tufted grass,
       where it was settled on some sodden sand
       hard by the torrent of a mountain pass.
    """.trimIndent()
    val after = """
       I founz it in a legenzary land
       all rocks anz lavenzer and tufted grass,
       where it was settlez on some sodden sand
       ${c}harz by the torrent of a mountain pass.
    """.trimIndent()

    // Convert the first occurrence of d to z in the first two lines. :1,4s will repeat the substitution for all lines
    doTest(listOf(exCommand("1,2s/d/z"), exCommand("1,4s")), before, after)
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test colon-ampersand repeats last substitution with new range`() {
    val before = """
       I found it in a legendary land
       ${c}all rocks and lavender and tufted grass,
       where it was settled on some sodden sand
       hard by the torrent of a mountain pass.
    """.trimIndent()
    val after = """
       I founz it in a legenzary land
       all rocks anz lavenzer and tufted grass,
       where it was settlez on some sodden sand
       ${c}harz by the torrent of a mountain pass.
    """.trimIndent()

    // Convert the first occurrence of d to z in the first two lines. :1,4s will repeat the substitution for all lines
    doTest(listOf(exCommand("1,2s/d/z"), exCommand("1,4&")), before, after)
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test colon-s repeats last substitution with reset flags`() {
    val before = "${c}I found it in a legendary land"
    val after = "${c}z found it in a legendary land"

    // Help :&& - "Note that :s and :& don't keep the flags"
    // Change the first I, ignoring case. :s does not keep the 'i' flag, so there is no match for `I`
    doTest(listOf(exCommand("s/I/z/i"), exCommand("s")), before, after)
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test colon-ampersand repeats last substitution with reset flags`() {
    val before = "${c}I found it in a legendary land"
    val after = "${c}z found it in a legendary land"

    // Help :&& - "Note that :s and :& don't keep the flags"
    // Change the first I, ignoring case. :s does not keep the 'i' flag, so there is no match for `I`
    doTest(listOf(exCommand("s/I/z/i"), exCommand("&")), before, after)
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test colon-s repeats last substitution with new flags`() {
    val before = "${c}I found it in a legendary land"
    val after = "${c}z found zt in a legendary land"

    // Substitute lowercase `i`, then repeat ignoring case, replacing the initial uppercase `I`
    doTest(listOf(exCommand("s/i/z"), exCommand("s i")), before, after)
  }

  @VimBehaviorDiffers(
    description = "Vim supports :s[flags] but IdeaVim's command parser does not handle this." +
      "It tries to find a command called e.g. 'si'",
  )
  @Test
  @Disabled
  fun `test colon-s repeats last substitution with new flags (no spaces)`() {
    val before = "${c}I found it in a legendary land"
    val after = "${c}z found zt in a legendary land"

    doTest(listOf(exCommand("s/i/z"), exCommand("si")), before, after)
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test colon-ampersand repeats last substitution with new flags`() {
    val before = "${c}I found it in a legendary land"
    val after = "${c}z found zt in a legendary land"

    // Substitute lowercase `i`, then repeat ignoring case, replacing the initial uppercase `I`
    doTest(listOf(exCommand("s/i/z"), exCommand("& i")), before, after)
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test colon-s ampersand does NOT repeat last substitution`() {
    // :s [flag] - & means use previous flags
    // See :h :& - "Note that after :substitute the '&' flag can't be used, it's recognized as a separator"
    val before = "${c}I found it in a legendary land"
    val after = "${c}z found it in a legendary land"

    // Help :&& - "Note that :s and :& don't keep the flags"
    // Change the first I, ignoring case. `:s &` *does not keep flags* (:s/P/z/& would)
    doTest(listOf(exCommand("s/I/z/i"), exCommand("s &")), before, after)
    assertPluginErrorMessage("E486: Pattern not found: I")
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test colon-ampersand-ampersand repeats last substitution with previous flags`() {
    // :s [flag] - & means use previous flags
    // See :h :& - "Note that after :substitute the '&' flag can't be used, it's recognized as a separator"
    val before = "${c}I found it in a legendary land"
    val after = "${c}z found zt in a legendary land"

    // Help :&& - "Note that :s and :& don't keep the flags"
    // Change the first I, ignoring case. `:s &` *does not keep flags* (:s/P/z/& would)
    doTest(listOf(exCommand("s/I/z/i"), exCommand("&&")), before, after)
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test colon-s repeats last substitution with count acts like line range`() {
    val before = """
       ${c}I found it in a legendary land
       all rocks and lavender and tufted grass,
       where it was settled on some sodden sand
       hard by the torrent of a mountain pass.
    """.trimIndent()
    val after = """
       I fouzd it iz a legendary land
       all rocks azd lavender and tufted grass,
       ${c}where it was settled oz some sodden sand
       hard by the torrent of a mountain pass.
    """.trimIndent()

    // Change the first `n` to `z`. Then repeat 3 times - i.e. first occurrence on 3 lines
    doTest(listOf(exCommand("s/n/z"), exCommand("s 3")), before, after)
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test colon-s repeats last substitution after search`() {
    val before = "${c}I found it in a legendary land"
    val after = "${c}I found zt zn a legendary land"

    // Change the first `i`. Search for `d`. Repeat substitution to change second `i` (not the `d`!)
    doTest(listOf(exCommand("s/i/z"), searchCommand("/d"), exCommand("s")), before, after)
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test colon-tilde repeats last substitution with last search pattern`() {
    val before = "${c}I found it in a legendary land"
    val after = "${c}I founz zt in a legendary land"

    // Change the first `i`. Search for `d`. Repeat substitution with the last search pattern (same as `s/d/z/`)
    doTest(listOf(exCommand("s/i/z"), searchCommand("/d"), exCommand("~")), before, after)
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test colon-ampersand r repeats last substitution with last search pattern`() {
    val before = "${c}I found it in a legendary land"
    val after = "${c}I founz zt in a legendary land"

    // Change the first `i`. Search for `d`. Repeat substitution with the last search pattern (same as `s/d/z/`)
    doTest(listOf(exCommand("s/i/z"), searchCommand("/d"), exCommand("&r")), before, after)
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test new substitution using previous flags`() {
    val before = "${c}I found it in a legendary land"
    val after = "${c}I fouxd zt zx a legexdary laxd"

    // Change all `i`. Change all `n`, by reusing the `g` flag from the previous substitution
    doTest(listOf(exCommand("s/i/z/g"), exCommand("s/n/x/&")), before, after)
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test replace tilde with last replace string`() {
    val before = "${c}I found it in a legendary land"
    val after = "${c}I found zzzt in a zzzegendary zzzand"

    // Change `i` to `zzz`. Use `~` to change `l` to `zzz`
    doTest(listOf(exCommand("s/i/zzz"), exCommand("s/l/~"), exCommand("s/l/~")), before, after)
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test replace tilde with last replace string 2`() {
    val before = "${c}I found it in a legendary land"
    val after = "${c}I found zzzt in a aazzzbbzzzegendary land"

    // Change `i` to `zzz`. Use `~` to change `l` to `zzz`
    doTest(listOf(exCommand("s/i/zzz"), exCommand("s/l/aa~bb~")), before, after)
  }

  // VIM-2409

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test inline comment is a part of substitute command`() {
    doTest(
      exCommand("s/'/\"/g"),
      "'quoted string'",
      "\"quoted string\"",
    )
  }

  // VIM-2417

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test bar in subsitute command`() {
    doTest(
      exCommand("%s/|/\\&"),
      "true | true = true",
      "true & true = true",
    )
  }

  // Incsearch highlights handled by SearchGroupTest

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test underscore as delimiter`() {
    doTest(
      exCommand("s_1_2"),
      "1 + 2 = 4",
      "2 + 2 = 4",
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test simple expression`() {
    configureByText(
      """
      val s1 = "oh"
      val s2 = "hi"
      val s3 = "Mark"
      """.trimIndent(),
    )
    enterCommand("%s/\\d/\\=21*2")
    assertState(
      """
      val s42 = "oh"
      val s42 = "hi"
      val s42 = "Mark"
      """.trimIndent(),
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test line-dependent expression`() {
    configureByText(
      """
      0. Milk (1 l.)
      0. Bread
      0. Coke (2 l.)
      """.trimIndent(),
    )
    enterCommand("%s/\\d\\+/\\=line('.')")
    assertState(
      """
      1. Milk (1 l.)
      2. Bread
      3. Coke (2 l.)
      """.trimIndent(),
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substitute with submatch function`() {
    configureByText(
      """
      val ch1 = tree.getChild(0)
      ${c}val ch1 = tree.getChild(0)
      """.trimIndent(),
    )
    enterCommand("s/\\d\\+/\\=submatch(0)+1/g")
    assertState(
      """
      val ch1 = tree.getChild(0)
      val ch2 = tree.getChild(1)
      """.trimIndent(),
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substitute with submatch function2`() {
    configureByText(
      """
      val ch1 = tree.getChild(0)
      val ch1 = tree.getChild(0)
      val ch1 = tree.getChild(0)
      val ch1 = tree.getChild(0)
      """.trimIndent(),
    )
    executeVimscript(
      """
      function! IncrementWholeLine() range|
        execute ":" .. a:firstline .. "," .. a:lastline .. "s/\\d\\+/\\=submatch(0)+line('.')-a:firstline+1/g"|
      endfunction
      """.trimIndent(),
    )
    enterCommand("2,4call IncrementWholeLine()")
    assertState(
      """
      val ch1 = tree.getChild(0)
      val ch2 = tree.getChild(1)
      val ch3 = tree.getChild(2)
      val ch4 = tree.getChild(3)
      """.trimIndent(),
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test exception during expression evaluation`() {
    configureByText(
      """
      val str = "first"
      16128
      16132
      16136
      16140
      val str2 = "second"
      """.trimIndent(),
    )
    enterCommand("%s/\\d\\+/\\=printf('0x%04x', submatch(0))")
    assertPluginError(true)
    assertPluginErrorMessage("E117: Unknown function: printf")
    assertState(
      """
      val str = "first"
      
      
      
      
      val str = "second"
      """.trimIndent(),
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test invalid expression`() {
    configureByText(
      """
      val str = "first"
      16128
      16132
      16136
      16140
      val str2 = "second"
      """.trimIndent(),
    )
    enterCommand("%s/\\d\\+/\\=*&(")
    assertPluginError(true)
    assertPluginErrorMessage("E15: Invalid expression: \"*&(\"")
    assertState(
      """
      val str = "first"
      
      
      
      
      val str = "second"
      """.trimIndent(),
    )
  }

  // VIM-2553

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test removing consecutive matches`() {
    doTest(
      exCommand("%s/[*/]//g"),
      "/* comment */",
      " comment ",
    )
  }

  // VIM-3510

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test replace action U`() {
    doTest(
      exCommand("s/\\(foo\\)/\\U\\1bar/"),
      "${c}a foo",
      "a FOOBAR",
    )
  }

  // VIM-3510

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test replace action U and E`() {
    doTest(
      exCommand("s/\\(foo\\)/\\U\\1\\ebar/"),
      "${c}a foo",
      "a FOObar",
    )
  }

  // VIM-3510

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test replace action u`() {
    doTest(
      exCommand("s/\\(foo\\)/\\u\\1bar/"),
      "${c}a foo",
      "a Foobar",
    )
  }

  // VIM-3510

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test replace action u and empty group`() {
    doTest(
      exCommand("s/a foo\\(\\)/a foo\\u\\1bar/"),
      "${c}a foo",
      "a fooBar",
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substitute and undo`() {
    configureByText(
      """
      |Hello ${c}world
      |Hello world
      |Hello world
      """.trimMargin()
    )

    typeText(commandToKeys("s/world/universe/"))
    assertState(
      """
      |${c}Hello universe
      |Hello world
      |Hello world
      """.trimMargin()
    )

    typeText("u")
    assertState(
      """
      |Hello ${c}world
      |Hello world
      |Hello world
      """.trimMargin()
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substitute global and undo`() {
    configureByText(
      """
      |${c}Hello world world world
      |Hello world
      """.trimMargin()
    )

    typeText(commandToKeys("s/world/universe/g"))
    assertState(
      """
      |${c}Hello universe universe universe
      |Hello world
      """.trimMargin()
    )

    typeText("u")
    assertState(
      """
      |${c}Hello world world world
      |Hello world
      """.trimMargin()
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substitute with range and undo`() {
    configureByText(
      """
      |First line
      |${c}Hello world
      |Hello world
      |Hello world
      |Last line
      """.trimMargin()
    )

    typeText(commandToKeys("2,4s/world/universe/"))
    assertState(
      """
      |First line
      |Hello universe
      |Hello universe
      |${c}Hello universe
      |Last line
      """.trimMargin()
    )

    typeText("u")
    assertState(
      """
      |First line
      |${c}Hello world
      |Hello world
      |Hello world
      |Last line
      """.trimMargin()
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substitute all lines and undo`() {
    configureByText(
      """
      |${c}Hello world
      |Hello world
      |Hello world
      """.trimMargin()
    )

    typeText(commandToKeys("%s/world/universe/"))
    assertState(
      """
      |Hello universe
      |Hello universe
      |${c}Hello universe
      """.trimMargin()
    )

    typeText("u")
    assertState(
      """
      |${c}Hello world
      |Hello world
      |Hello world
      """.trimMargin()
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substitute and undo with ideaoldundo`() {
    configureByText(
      """
      |Hello ${c}world
      |Hello world
      |Hello world
      """.trimMargin()
    )

    try {
      enterCommand("set ideaoldundo")
      typeText(commandToKeys("s/world/universe/"))
      assertState(
        """
      |${c}Hello universe
      |Hello world
      |Hello world
      """.trimMargin()
      )

      typeText("u")
      assertState(
        """
      |Hello ${c}world
      |Hello world
      |Hello world
      """.trimMargin()
      )
    } finally {
      enterCommand("set noideaoldundo")
    }
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substitute global and undo with ideaoldundo`() {
    configureByText(
      """
      |${c}Hello world world world
      |Hello world
      """.trimMargin()
    )

    try {
      enterCommand("set ideaoldundo")
      typeText(commandToKeys("s/world/universe/g"))
      assertState(
        """
      |${c}Hello universe universe universe
      |Hello world
      """.trimMargin()
      )

      typeText("u")
      assertState(
        """
      |${c}Hello world world world
      |Hello world
      """.trimMargin()
      )
    } finally {
      enterCommand("set noideaoldundo")
    }
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substitute with range and undo with ideaoldundo`() {
    configureByText(
      """
      |First line
      |${c}Hello world
      |Hello world
      |Hello world
      |Last line
      """.trimMargin()
    )

    try {
      enterCommand("set ideaoldundo")
      typeText(commandToKeys("2,4s/world/universe/"))
      assertState(
        """
      |First line
      |Hello universe
      |Hello universe
      |${c}Hello universe
      |Last line
      """.trimMargin()
      )

      typeText("u")
      assertState(
        """
      |First line
      |${c}Hello world
      |Hello world
      |Hello world
      |Last line
      """.trimMargin()
      )
    } finally {
      enterCommand("set noideaoldundo")
    }
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substitute all lines and undo with ideaoldundo`() {
    configureByText(
      """
      |${c}Hello world
      |Hello world
      |Hello world
      """.trimMargin()
    )

    try {
      enterCommand("set ideaoldundo")
      typeText(commandToKeys("%s/world/universe/"))
      assertState(
        """
      |Hello universe
      |Hello universe
      |${c}Hello universe
      """.trimMargin()
      )

      typeText("u")
      assertState(
        """
      |${c}Hello world
      |Hello world
      |Hello world
      """.trimMargin()
      )
    } finally {
      enterCommand("set noideaoldundo")
    }
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substitute with e flag suppresses pattern not found error`() {
    configureByText("${c}Hello world\n")
    enterCommand("s/missing//e")
    assertPluginError(false)
    assertStatusLineCleared()
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substitute without e flag reports pattern not found error`() {
    configureByText("${c}Hello world\n")
    enterCommand("s/missing//")
    assertPluginError(true)
    assertPluginErrorMessage("E486: Pattern not found: missing")
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substitute with e flag and trailing whitespace pattern`() {
    // The classic autocmd use case: %s/\s\+$//e should not produce errors when there is no trailing whitespace
    configureByText("${c}Hello world\n")
    enterCommand("%s/\\s\\+$//e")
    assertPluginError(false)
    assertStatusLineCleared()
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substitute with e flag combined with g flag`() {
    configureByText("${c}Hello world\n")
    enterCommand("s/missing//ge")
    assertPluginError(false)
    assertStatusLineCleared()
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substitute with e flag still performs substitution when pattern matches`() {
    doTest(
      exCommand("s/world/universe/e"),
      "${c}Hello world\n",
      "${c}Hello universe\n",
    )
    assertPluginError(false)
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substitute e flag does not persist to next substitute`() {
    // :h :&& - flags are not kept between substitute commands
    configureByText("${c}Hello world\n")
    enterCommand("s/missing//e")
    assertPluginError(false)
    enterCommand("s/missing//")
    assertPluginError(true)
    assertPluginErrorMessage("E486: Pattern not found: missing")
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substitute all occurrences on tab-indented line with g flag`() {
    // Regression test: matches after the first must not be skipped on tab-indented lines. The bug was that the resume
    // position came from a tab-expanded logical column but was reused as a raw character offset by the next search.
    configureByText(
      "public class TestMapper\n" +
        "{\n" +
        "\tpublic static Cinema ToCinema(this CinemaEntity cinemaEntity)\n" +
        "\t{\n" +
        "\t\treturn new Cinema(new Cinema.CinemaConstructModel\n" +
        "\t}\n" +
        "}\n",
    )
    enterCommand("%s/Cinema/Other/g")
    assertState(
      "public class TestMapper\n" +
        "{\n" +
        "\tpublic static Other ToOther(this OtherEntity cinemaEntity)\n" +
        "\t{\n" +
        "\t\treturn new Other(new Other.OtherConstructModel\n" +
        "\t}\n" +
        "}\n",
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test backslash delimiter reuses the last search pattern`() {
    configureByText("${c}foo and bar")
    enterSearch("and")
    enterCommand("""s\/or/""")
    assertPluginError(false)
    assertState("${c}foo or bar")
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test backslash ampersand delimiter reuses the last substitute pattern`() {
    configureByText("${c}foo and and bar")
    enterCommand("s/and/or/")
    enterCommand("""s\&maybe&""")
    assertPluginError(false)
    assertState("${c}foo or maybe bar")
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test backslash delimiter without a previous search reports E35`() {
    configureByText("${c}foo and bar")
    enterCommand("""s\/or/""")
    assertPluginErrorMessage("E35: No previous regular expression")
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test n flag reports the number of matches without substituting`() {
    configureByText("${c}axa\naxa\n")
    enterCommand("%s/a/b/n")
    assertPluginError(false)
    assertState("${c}axa\naxa\n")
    assertStatusLineMessageContains("2 matches on 2 lines")
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test n flag with g flag counts every match on a line`() {
    configureByText("${c}axa\naxa\n")
    enterCommand("%s/a/b/gn")
    assertPluginError(false)
    assertState("${c}axa\naxa\n")
    assertStatusLineMessageContains("4 matches on 2 lines")
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test n flag uses the singular form for a single match`() {
    configureByText("${c}axa\nbbb\n")
    enterCommand("%s/x/y/n")
    assertPluginError(false)
    assertState("${c}axa\nbbb\n")
    assertStatusLineMessageContains("1 match on 1 line")
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test n flag reports pattern not found`() {
    configureByText("${c}axa\n")
    enterCommand("%s/zzz/y/n")
    assertStatusLineMessageContains("E486: Pattern not found: zzz")
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test g flag replaces all hyphens on every line of visual selection`() {
    configureByText(
      "log := fh.log.With(\n" +
        "    ${c}zap.String(\"foo1-bar1-baz1-buzz1-\", x),\n" +
        "    zap.String(\"foo2-bar2-baz2-buzz2-\", y),\n" +
        "    zap.String(\"foo3-bar3-baz3-buzz3-\", z),\n" +
        ")\n",
    )
    typeText("V", "jj", ":'<,'>s/-/_/g<Enter>")
    assertPluginError(false)
    assertState(
      "log := fh.log.With(\n" +
        "    zap.String(\"foo1_bar1_baz1_buzz1_\", x),\n" +
        "    zap.String(\"foo2_bar2_baz2_buzz2_\", y),\n" +
        "    ${c}zap.String(\"foo3_bar3_baz3_buzz3_\", z),\n" +
        ")\n",
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test g flag replaces all hyphens on every line of numeric range`() {
    configureByText(
      "${c}log := fh.log.With(\n" +
        "    zap.String(\"foo1-bar1-baz1-buzz1-\", x),\n" +
        "    zap.String(\"foo2-bar2-baz2-buzz2-\", y),\n" +
        "    zap.String(\"foo3-bar3-baz3-buzz3-\", z),\n" +
        ")\n",
    )
    enterCommand("2,4s/-/_/g")
    assertPluginError(false)
    assertState(
      "log := fh.log.With(\n" +
        "    zap.String(\"foo1_bar1_baz1_buzz1_\", x),\n" +
        "    zap.String(\"foo2_bar2_baz2_buzz2_\", y),\n" +
        "    ${c}zap.String(\"foo3_bar3_baz3_buzz3_\", z),\n" +
        ")\n",
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test g flag removes only leading spaces anchored to line start`() {
    configureByText("${c}  a  b\n  c  d\n  e  f\n")
    enterCommand("%s/^  //g")
    assertState("a  b\nc  d\n${c}e  f\n")
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test visual line substitute with g flag does not touch the following line`() {
    configureByText(
      "\t\t\t${c}makeProperty(\"age\", { b, v -> (b as? Ageable)?.age = v }),\n" +
        "\t\t\tmakeProperty(\"age\", { b, v -> (b as? Ageable)?.age = v }),\n",
    )
    typeText("V", ":'<,'>s/age/a/g<Enter>")
    assertState(
      "\t\t\t${c}makeProperty(\"a\", { b, v -> (b as? Ageable)?.a = v }),\n" +
        "\t\t\tmakeProperty(\"age\", { b, v -> (b as? Ageable)?.age = v }),\n",
    )
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test lowercase escape in replacement lowercases first letter on each line in visual selection`() {
    configureByText(
      "${c}Country: string\n" +
        "Currency: string\n" +
        "Symbol: string\n",
    )
    typeText("VG", ":'<,'>s/\\([A-Z]\\)/\\l\\1/<Enter>")
    assertState(
      "country: string\n" +
        "currency: string\n" +
        "${c}symbol: string\n",
    )
  }

  @Test
  @TestFor(issues = ["VIM-4110"])
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substituting start of line with g flag removes only first character`() {
    configureByText("${c}abcd\n")
    enterCommand("s/^.//g")
    assertState("${c}bcd\n")
  }

  @Test
  @TestFor(issues = ["VIM-4110"])
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substituting start of line with gdefault removes only first character`() {
    configureByText("${c}abcd\n")
    enterCommand("set gdefault")
    enterCommand("s/^./")
    assertState("${c}bcd\n")
  }

  @Test
  @TestFor(issues = ["VIM-4110"])
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substituting start of line across multiple lines with g flag`() {
    configureByText("${c}abc\ndef\nghi\n")
    enterCommand("%s/^.//g")
    assertState("bc\nef\n${c}hi\n")
  }

  @Test
  @TestFor(issues = ["VIM-4110"])
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substituting leading spaces with g flag removes only one match per line`() {
    configureByText("${c}    a  b\n    c  d\n")
    enterCommand("%s/^  //g")
    assertState("  a  b\n  ${c}c  d\n")
  }

  @Test
  @TestFor(issues = ["VIM-4110"])
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substituting start of line alternation with g flag still matches later on line`() {
    configureByText("${c}abcd\n")
    enterCommand("s/^.\\|c//g")
    assertState("${c}bd\n")
  }

  @Test
  @TestFor(issues = ["VIM-4110"])
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substituting start of line with newline replacement and g flag`() {
    configureByText("${c}abcd\n")
    enterCommand("s/^./\\r/g")
    assertState("${c}\nbcd\n")
  }

  @Test
  @TestFor(issues = ["VIM-4110"])
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substituting word start anchor with g flag removes only first char of each word`() {
    configureByText("${c}abc def\n")
    enterCommand("s/\\<.//g")
    assertState("${c}bc ef\n")
  }

  @Test
  @TestFor(issues = ["VIM-4110"])
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substituting start of line with confirm and g flag only prompts once`() {
    doTest(
      listOf(exCommand("s/^.//gc"), "y", "y", "y"),
      "${c}abcd\n",
      "${c}bcd\n",
    )
  }

  @Test
  @TestFor(issues = ["VIM-4110"])
  @TestWithoutNeovim(reason = SkipNeovimReason.OPTION)
  fun `test substituting multiline start of line pattern with g flag`() {
    configureByText("${c}a\na\nb\n")
    enterCommand("%s/^a\\n/X/g")
    assertState("${c}Xa\nb\n")
  }
}
