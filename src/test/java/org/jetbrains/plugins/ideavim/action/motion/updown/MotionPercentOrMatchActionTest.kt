/*
 * Copyright 2003-2023 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.motion.updown

import com.intellij.idea.TestFor
import com.maddyhome.idea.vim.state.mode.Mode
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test

/**
 * @author Alex Plate
 */
class MotionPercentOrMatchActionTest : VimTestCase() {
  @Test
  fun `test percent match simple`() {
    typeTextInFile(
      "%",
      "foo(b${c}ar)\n",
    )
    assertOffset(3)
  }

  @Test
  fun `test percent match multi line`() {
    typeTextInFile(
      "%",
      """
        |foo(bar,
        |baz,
        |${c}quux)
      """.trimMargin(),
    )
    assertOffset(3)
  }

  @Test
  fun `test percent visual mode match multi line end of line`() {
    typeTextInFile(
      "v$%",
      """
        |${c}foo(
        |bar)
      """.trimMargin(),
    )
    assertOffset(8)
  }

  @Test
  fun `test percent visual mode match from start multi line end of line`() {
    typeTextInFile(
      "v$%",
      """
        |$c(
        |bar)
      """.trimMargin(),
    )
    assertOffset(5)
  }

  @Test
  fun `test percent visual mode find brackets on the end of line`() {
    typeTextInFile(
      "v$%",
      """foo(${c}bar)""",
    )
    assertOffset(3)
  }

  @Test
  fun `test percent twice visual mode find brackets on the end of line`() {
    typeTextInFile(
      "v$%%",
      """foo(${c}bar)""",
    )
    assertOffset(7)
  }

  @TestWithoutNeovim(SkipNeovimReason.PLUGIN, description = "Matchit plugin affects neovim")
  @Test
  fun `test percent match parens in string`() {
    typeTextInFile(
      "%",
      """foo(bar, "foo(bar", ${c}baz)
               """,
    )
    assertOffset(3)
  }

  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT)
  @Test
  fun `test percent match xml comment start`() {
    configureByXmlText("$c<!-- foo -->")
    typeText("%")
    assertState("<!-- foo --$c>")
  }

  @Test
  fun `test percent doesnt match partial xml comment`() {
    configureByXmlText("<!$c-- ")
    typeText("%")
    assertState("<!$c-- ")
  }

  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT)
  @Test
  fun `test percent match xml comment end`() {
    configureByXmlText("<!-- foo --$c>")
    typeText("%")
    assertState("$c<!-- foo -->")
  }

  @Test
  fun `test motion with quote on the way`() {
    doTest(
      "%",
      """
            for (; c!= cj;c = it.next()) $c{
             if (dsa) {
               if (c == '\\') {
                 dsadsakkk
               }
             }
            }
      """.trimIndent(),
      """
            for (; c!= cj;c = it.next()) {
             if (dsa) {
               if (c == '\\') {
                 dsadsakkk
               }
             }
            $c}
      """.trimIndent(),
      Mode.NORMAL(),
    )
  }

  @Test
  @Disabled("It will work after implementing all of the methods in VimPsiService")
  fun `test motion outside text`() {
    doTest(
      "%",
      """
            (
            ""${'"'}
            ""${'"'} + ${c}title("Display")
            ""${'"'}
            ""${'"'}
            )
      """.trimIndent(),
      """
            (
            ""${'"'}
            ""${'"'} + title("Display"$c)
            ""${'"'}
            ""${'"'}
            )
      """.trimIndent(),
      Mode.NORMAL(),
    )
  }

  @Test
  fun `test motion in text`() {
    doTest(
      "%",
      """ "I found ${c}it in a (legendary) land" """,
      """ "I found it in a (legendary$c) land" """,
      Mode.NORMAL(),
    )
  }

  @Test
  fun `test motion in text with quotes`() {
    doTest(
      "%",
      """ "I found ${c}it in \"a (legendary) land" """,
      """ "I found it in \"a (legendary$c) land" """,
      Mode.NORMAL(),
    )
  }

  @Test
  fun `test motion in text with quotes start before quote`() {
    doTest(
      "%",
      """ $c "I found it in \"a (legendary) land" """,
      """  "I found it in \"a (legendary$c) land" """,
      Mode.NORMAL(),
    )
  }

  @Test
  fun `test motion in text with quotes and double escape`() {
    doTest(
      "%",
      """ "I found ${c}it in \\\"a (legendary) land" """,
      """ "I found it in \\\"a (legendary$c) land" """,
      Mode.NORMAL(),
    )
  }

  @Test
  @TestWithoutNeovim(SkipNeovimReason.BUG_IN_NEOVIM)
  fun `test motion in text with escape (outer forward)`() {
    doTest(
      "%",
      """ debugPrint$c(\(var)) """,
      """ debugPrint(\(var$c)) """,
      Mode.NORMAL(),
    )
  }

  @Test
  @TestWithoutNeovim(SkipNeovimReason.BUG_IN_NEOVIM)
  fun `test motion in text with escape (outer backward)`() {
    doTest(
      "%",
      """ debugPrint(\(var)$c) """,
      """ debugPrint(\(var)$c) """,
      Mode.NORMAL(),
    )
  }

  @Test
  @TestWithoutNeovim(SkipNeovimReason.BUG_IN_NEOVIM)
  fun `test motion in text with escape (inner forward)`() {
    doTest(
      "%",
      """ debugPrint(\$c(var)) """,
      """ debugPrint(\$c(var)) """,
      Mode.NORMAL(),
    )
  }

  @Test
  @TestWithoutNeovim(SkipNeovimReason.BUG_IN_NEOVIM)
  fun `test motion in text with escape (inner backward)`() {
    doTest(
      "%",
      """ debugPrint(\$c(var)) """,
      """ debugPrint(\$c(var)) """,
      Mode.NORMAL(),
    )
  }

  @Test
  fun `test motion in text with quotes and double escape2`() {
    doTest(
      "%",
      """ "I found ${c}it in a \(legendary\) land" """,
      """ "I found it in a \(legendary\$c) land" """,
      Mode.NORMAL(),
    )
  }

  @TestWithoutNeovim(SkipNeovimReason.PLUGIN, description = "Matchit plugin affects neovim")
  @Test
  fun `test deleting with percent motion backward`() {
    doTest("d%", "(foo bar$c)", c, Mode.NORMAL())
  }

  @TestWithoutNeovim(SkipNeovimReason.PLUGIN, description = "Matchit plugin affects neovim")
  @Test
  fun `test deleting with percent motion backward square brackets`() {
    doTest("d%", "Foo[Bar$c]", "Foo", Mode.NORMAL())
  }

  @TestWithoutNeovim(SkipNeovimReason.PLUGIN, description = "Matchit plugin affects neovim")
  @Test
  fun `test operator percent does not inherit linewise type from counted percent`() {
    configureByText("Foo[Bar$c]")
    enterCommand("set nostartofline")
    typeText("25%")
    typeText("d%")
    assertState("Foo")
  }

  @TestWithoutNeovim(SkipNeovimReason.PLUGIN, description = "Matchit plugin affects neovim")
  @Test
  fun `test operator counted percent deletes linewise`() {
    configureByText("one$c\ntwo\nthree\nfour\nfive\nsix\nseven\neight\n")
    typeText("d100%")
    assertState("")
  }

  @TestWithoutNeovim(SkipNeovimReason.PLUGIN, description = "Matchit plugin affects neovim")
  @Test
  fun `test deleting with percent motion backward curly braces`() {
    doTest("d%", "Foo{Bar$c}", "Foo", Mode.NORMAL())
  }

  @TestWithoutNeovim(SkipNeovimReason.PLUGIN, description = "Matchit plugin affects neovim")
  @Test
  fun `test deleting with percent motion`() {
    doTest("d%", "$c(foo bar)", c, Mode.NORMAL())
  }

  @Test
  fun `test count percent moves to line as percentage of file height`() {
    configureByLines(100, "    I found it in a legendary land")
    typeText("25%")
    assertPosition(24, 4)
  }

  @Test
  fun `test count percent moves to line as percentage of file height 2`() {
    configureByLines(50, "    I found it in a legendary land")
    typeText("25%")
    assertPosition(12, 4)
  }

  @Test
  fun `test count percent moves to line as percentage of file height 3`() {
    configureByLines(17, "    I found it in a legendary land")
    typeText("25%")
    assertPosition(4, 4)
  }

  @TestWithoutNeovim(SkipNeovimReason.SCROLL)
  @Test
  fun `test count percent keeps same column with nostartline`() {
    configureByLines(100, "    I found it in a legendary land")
    enterCommand("set nostartofline")
    setPositionAndScroll(0, 0, 14)
    typeText("25%")
    assertPosition(24, 14)
  }

  @TestWithoutNeovim(SkipNeovimReason.OPTION)
  @Test
  fun `test count percent handles shorter line with nostartline`() {
    configureByLines(100, "    I found it in a legendary land")
    enterCommand("set nostartofline")
    typeText("A", " extra text", "<Esc>")
    typeText("25%")
    assertPosition(24, 33)
  }

  @Test
  fun `test percent match with false match in string`() {
    typeTextInFile(
      "%",
      """
        (a = ")")
        ${c}(b = ")")
      """.trimIndent()
    )
    assertOffset(18)
  }

  @Test
  fun `test percent match with false match in string backwards`() {
    typeTextInFile(
      "%",
      """
        (a = ")")
        (b = ")"${c})
      """.trimIndent()
    )
    assertOffset(10)
  }

  @Test
  @TestFor(issues = ["VIM-3294"])
  fun `test matching with braces inside of string`() {
    configureByText(
      """
$c("("")")
    """.trimIndent()
    )
    typeText("%")
    assertState(
      """
("("")"$c)
    """.trimIndent()
    )
  }

  @Test
  @TestFor(issues = ["VIM-3294"])
  fun `test matching with braces inside of string 2`() {
    configureByText(
      """
("("")"$c)
    """.trimIndent()
    )
    typeText("%")
    assertState(
      """
$c("("")")
    """.trimIndent()
    )
  }

  @Test
  @TestFor(issues = ["VIM-3294"])
  fun `test percent match brace between strings`() {
    configureByText("""var s = $"$c{ S(" ") } ";""")
    typeText("%")
    assertState("""var s = $"{ S(" ") $c} ";""")
  }

  @Test
  @TestFor(issues = ["VIM-3294"])
  fun `test percent match brace between strings backwards`() {
    configureByText("""var s = $"{ S(" ") $c} ";""")
    typeText("%")
    assertState("""var s = $"$c{ S(" ") } ";""")
  }

  @Test
  @TestFor(issues = ["VIM-3294"])
  fun `test percent match parens around string inside string`() {
    configureByText("""var s = $"{ S$c(" ") } ";""")
    typeText("%")
    assertState("""var s = $"{ S(" "$c) } ";""")
  }

  @Test
  fun `test percent does not pair quote inside char literal`() {
    configureByText("""'"' "$c(" x)""")
    typeText("%")
    assertState("""'"' "$c(" x)""")
  }

  @Test
  fun `test percent match ignores apostrophes that are not string delimiters`() {
    configureByXmlText("<a>$c(it's) y's</a>")
    typeText("%")
    assertState("<a>(it's$c) y's</a>")
  }

  @Test
  fun `test percent match ignores apostrophes that are not string delimiters backwards`() {
    configureByXmlText("<a>(it's$c) y's</a>")
    typeText("%")
    assertState("<a>$c(it's) y's</a>")
  }

  @Test
  fun `test percent match skips single quoted attribute value`() {
    configureByXmlText("<a>$c(<b c=')'/>)</a>")
    typeText("%")
    assertState("<a>(<b c=')'/>$c)</a>")
  }

  @Test
  fun `test percent in empty document does not crash`() {
    configureByText("")
    typeText("%")
    assertState("")
    assertMode(Mode.NORMAL())
  }

  @Test
  fun `test percent on empty last line does not jump to previous line`() {
    configureByText("foo(bar)\n$c")
    typeText("%")
    assertState("foo(bar)\n$c")
  }

  @Test
  fun `test percent match with opening brace in string`() {
    configureByText(
      """
        void test(int flag, char* buf, const size_t buf_size)
        {
            if (flag)
            {
                snprintf(buf, buf_size, "{");
            $c}
        }
      """.trimIndent()
    )
    typeText("%")
    assertState(
      """
        void test(int flag, char* buf, const size_t buf_size)
        {
            if (flag)
            $c{
                snprintf(buf, buf_size, "{");
            }
        }
      """.trimIndent()
    )
  }

  @Test
  fun `test percent match nested parens in regex text`() {
    configureByText("""('^abc/${c}(?P<user_id>\d+)/$',)""")
    typeText("%")
    assertState("""('^abc/(?P<user_id>\d+$c)/$',)""")
  }

  @Test
  @TestFor(issues = ["VIM-524"])
  fun `test backtick backtick returns to position before percent`() {
    configureByText("x.foreach$c(a, b)")
    typeText("%")
    assertState("x.foreach(a, b$c)")
    typeText("``")
    assertState("x.foreach$c(a, b)")
  }

  @Test
  @TestFor(issues = ["VIM-1701"])
  fun `test percent match on call after multiline string with templates`() {
    configureByText(
      "println(\"\"\"\n" +
        "    \${s}func m\${c}y\${se}Func() {\n" +
        "\"\"\".trimIndent$c())\n",
    )
    typeText("%")
    assertState(
      "println(\"\"\"\n" +
        "    \${s}func m\${c}y\${se}Func() {\n" +
        "\"\"\".trimIndent($c))\n",
    )
    typeText("%")
    assertState(
      "println(\"\"\"\n" +
        "    \${s}func m\${c}y\${se}Func() {\n" +
        "\"\"\".trimIndent$c())\n",
    )
  }
}
