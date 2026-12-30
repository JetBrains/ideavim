/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */
package org.jetbrains.plugins.ideavim.ex.implementation.commands

import com.intellij.idea.TestFor
import com.intellij.testFramework.LoggedErrorProcessor
import com.maddyhome.idea.vim.KeyHandler
import com.maddyhome.idea.vim.api.globalOptions
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.api.keys
import com.maddyhome.idea.vim.command.MappingMode
import com.maddyhome.idea.vim.history.VimHistory
import com.maddyhome.idea.vim.state.mode.Mode
import com.maddyhome.idea.vim.state.mode.SelectionType
import org.jetbrains.plugins.ideavim.ExceptionHandler
import org.jetbrains.plugins.ideavim.OnlyThrowLoggedErrorProcessor
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.jetbrains.plugins.ideavim.exceptionMappingOwner
import org.jetbrains.plugins.ideavim.waitAndAssert
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * @author vlan
 */
@Suppress("SpellCheckingInspection")
class MapCommandTest : VimTestCase() {

  @AfterEach
  fun tearDown() {
    injector.keyGroup.removeKeyMapping(exceptionMappingOwner)
  }

  @TestWithoutNeovim(reason = SkipNeovimReason.UNCLEAR)
  @Test
  fun testMapKtoJ() {
    configureByText(
      """
  ${c}foo
  bar
  
      """.trimIndent(),
    )
    enterCommand("nmap k j")
    assertPluginError(false)
    assertOffset(0)
    typeText("k")
    assertOffset(4)
  }

  @TestWithoutNeovim(reason = SkipNeovimReason.DIFFERENT)
  @Test
  fun testInsertMapJKtoEsc() {
    configureByText("${c}World!\n")
    enterCommand("imap jk <Esc>")
    assertPluginError(false)
    typeText("i" + "Hello, " + "jk")
    assertState("Hello, World!\n")
    assertMode(Mode.NORMAL())
    assertOffset(6)
  }

  @Test
  fun testBackslashAtEnd() {
    configureByText("\n")
    enterCommand("imap foo\\ bar")
    assertPluginError(false)
    typeText("ifoo\\")
    assertState("bar\n")
  }

  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT, "bad replace term codes")
  @Test
  fun testUnfinishedSpecialKey() {
    configureByText("\n")
    enterCommand("imap <Esc foo")
    typeText("i<Esc")
    assertState("foo\n")
  }

  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT)
  @Test
  fun testUnknownSpecialKey() {
    configureByText("\n")
    enterCommand("imap <foo> bar")
    typeText("i<foo>")
    assertState("bar\n")
  }

  @Test
  fun testMapTable() {
    configureByText("\n")
    enterCommand("map <C-Down> gt")
    enterCommand("imap foo bar")
    enterCommand("imap bar <Esc>")
    enterCommand("imap <C-Down> <C-O>gt")
    enterCommand("nmap ,f <Plug>Foo")
    enterCommand("nmap <Plug>Foo iHello<Esc>")

    assertCommandOutput("imap",
      """
        |i  <C-Down>      <C-O>gt
        |i  bar           <Esc>
        |i  foo           bar
      """.trimMargin(),
    )

    assertCommandOutput("map",
      """
        |   <C-Down>      gt
        |n  <Plug>Foo     iHello<Esc>
        |n  ,f            <Plug>Foo
        """.trimMargin(),
    )
  }

  private fun addTestMaps() {
    // TODO: Support lmap
    enterCommand("map all foo") // NVO
    enterCommand("nmap normal foo")
    enterCommand("imap insert foo")
    enterCommand("vmap visual+select foo")  // V -> Visual+Select
    enterCommand("smap select foo")
    enterCommand("xmap visual foo")
    enterCommand("omap op-pending foo")
    enterCommand("map! insert+cmdline foo") // IC
    enterCommand("cmap cmdline foo")
//    enterCommand("lmap lang foo")   // TODO: Support lmap
  }

  @Test
  fun `test output of map shows maps for NVO modes`() {
    configureByText("\n")
    addTestMaps()

    // Note that Vim doesn't appear to have an order. Items are kinda sorted, but also not. I.e. `m{something}` are
    // grouped together, but followed later by `g{something}`. We'll sort by {lhs}, so we're at least consistent
    assertCommandOutput("map",
      """
        |   all           foo
        |n  normal        foo
        |o  op-pending    foo
        |s  select        foo
        |x  visual        foo
        |v  visual+select   foo
      """.trimMargin()
    )
  }

  @Test
  fun `test output of nmap shows maps for Normal mode`() {
    configureByText("\n")
    addTestMaps()

    assertCommandOutput("nmap",
      """
        |   all           foo
        |n  normal        foo
      """.trimMargin()
    )
  }

  @Test
  fun `test output of vmap shows maps for Visual and Select modes`() {
    configureByText("\n")
    addTestMaps()

    assertCommandOutput("vmap",
      """
        |   all           foo
        |s  select        foo
        |x  visual        foo
        |v  visual+select   foo
      """.trimMargin()
    )
  }

  @Test
  fun `test output of smap shows maps for Select mode`() {
    configureByText("\n")
    addTestMaps()

    assertCommandOutput("smap",
      """
        |   all           foo
        |s  select        foo
        |v  visual+select   foo
      """.trimMargin()
    )
  }

  @Test
  fun `test output of xmap shows maps for Visual mode`() {
    configureByText("\n")
    addTestMaps()

    assertCommandOutput("xmap",
      """
        |   all           foo
        |x  visual        foo
        |v  visual+select   foo
      """.trimMargin()
    )
  }

  @Test
  fun `test output of omap shows maps for Op-pending mode`() {
    configureByText("\n")
    addTestMaps()

    assertCommandOutput("omap",
      """
        |   all           foo
        |o  op-pending    foo
      """.trimMargin()
    )
  }

  @Test
  fun `test output of map! shows maps for Insert and Cmdline modes`() {
    configureByText("\n")
    addTestMaps()

    assertCommandOutput("map!",
      """
        |c  cmdline       foo
        |i  insert        foo
        |!  insert+cmdline   foo
      """.trimMargin()
    )
  }

  @Test
  fun `test bang modifier reports error except for map!`() {
    configureByText("\n")
    enterCommand("vmap!")

    assertPluginError(true)
    assertPluginErrorMessage("E477: No ! allowed")
  }

  @Test
  fun `test output of imap shows maps for Insert mode`() {
    configureByText("\n")
    addTestMaps()

    assertCommandOutput("imap",
      """
        |i  insert        foo
        |!  insert+cmdline   foo
      """.trimMargin()
    )
  }

  @Test
  @Disabled("lmap not yet supported")
  fun `test output of lmap shows maps for Language specific modes`() {
    configureByText("\n")
    addTestMaps()

    assertCommandOutput("lmap",
      """
        |l  lang          foo
      """.trimMargin()
    )
  }

  @Test
  fun `test output of cmap shows maps for Command-line mode`() {
    configureByText("\n")
    addTestMaps()

    assertCommandOutput("cmap",
      """
        |c  cmdline       foo
        |!  insert+cmdline   foo
      """.trimMargin()
    )
  }

  @Test
  fun `test ouptut of map shows correct modes after unmapping a single mode`() {
    configureByText("\n")
    addTestMaps() // Adds a mapping of all for NVO

    enterCommand("sunmap all")  // Removes Select from the NVO mapping for foo

    // Note that the formatting is exactly how Vim shows it. Messy, isn't it?
    assertCommandOutput("map",
      """
        |noxall           foo
        |n  normal        foo
        |o  op-pending    foo
        |s  select        foo
        |x  visual        foo
        |v  visual+select   foo
      """.trimMargin()
    )
  }

  @Test
  fun `test output of map shows correct modes after unmapping multiple modes`() {
    configureByText("\n")
    addTestMaps() // Adds a mapping of all for NVO

    enterCommand("vunmap all")  // Removes Visual+Select from the NVO mapping for foo

    assertCommandOutput("map",
      """
        |no all           foo
        |n  normal        foo
        |o  op-pending    foo
        |s  select        foo
        |x  visual        foo
        |v  visual+select   foo
      """.trimMargin()
    )
  }

  @TestWithoutNeovim(reason = SkipNeovimReason.SELECT_MODE)
  @Test
  fun `test mapping for Visual mode is executed in Select mode as if Visual mode was used`() {
    // See `:help Select-mode-mapping`. A mapping defined for Visual mode (`:map`, `:vmap`) also applies in Select
    // mode, but its right-hand side is executed as if Visual mode was used. Select mode is restored afterwards.
    // The right-hand side must NOT be treated as printable characters replacing the selection.
    configureByText("Lorem ${c}ipsum dolor ipsum amet")
    enterCommand("noremap j nzz")
    enterSearch("ipsum")  // Set the last search pattern, so `n` has something to jump to
    typeText("0w")

    typeText("ve", "<C-G>")
    assertState("Lorem ${s}ipsum$se$c dolor ipsum amet")
    assertMode(Mode.SELECT(SelectionType.CHARACTER_WISE))

    // `n` is executed as a Visual mode motion, extending the selection to the start of the next match. `zz` scrolls.
    // Select mode is restored afterwards.
    typeText("j")
    assertState("Lorem ${s}ipsum dolor i$se${c}psum amet")
    assertMode(Mode.SELECT(SelectionType.CHARACTER_WISE))
  }

  @TestWithoutNeovim(reason = SkipNeovimReason.SELECT_MODE)
  @Test
  fun `test mapping that ends the selection in Select mode returns to Normal mode`() {
    // The right-hand side is executed as a Visual mode command, so `d` deletes the selection. Because the selection is
    // gone, Select mode is not restored. See `:help Select-mode-mapping`
    configureByText("Lorem ${c}ipsum dolor ipsum amet")
    enterCommand("noremap j d")

    typeText("ve", "<C-G>")
    assertMode(Mode.SELECT(SelectionType.CHARACTER_WISE))

    typeText("j")
    assertState("Lorem $c dolor ipsum amet")
    assertMode(Mode.NORMAL())
  }

  @Test
  fun `test output of map shows correct modes after unmapping from vmap and map`() {
    configureByText("\n")
    enterCommand("map foo bar") // Normal, Visual, Select, Op-pending
    enterCommand("vmap foo baz")  // Visual, Select

    // Just to be sure we're set up correctly
    assertCommandOutput("map",
      """
        |no foo           bar
        |v  foo           baz
      """.trimMargin()
    )

    enterCommand("sunmap foo")
    enterCommand("ounmap foo")

    assertCommandOutput("map",
      """
        |n  foo           bar
        |x  foo           baz
      """.trimMargin()
    )
  }

  @Test
  fun `test output of map shows maps with matching prefixes`() {
    configureByText("\n")
    enterCommand("map foo bar")
    enterCommand("imap faa baz")
    enterCommand("nmap fee bap")
    enterCommand("nmap zzz ppp")

    assertCommandOutput("map f",
      """
        |n  fee           bap
        |   foo           bar
      """.trimMargin()
    )
  }

  @Test
  fun `test map reports when no mappings match prefix`() {
    configureByText("\n")
    assertCommandOutput("map foo", "No mapping found")
  }

  @Test
  fun `test map reports when no existing mappings match prefix`() {
    configureByText("\n")
    enterCommand("map quux bar")
    enterCommand("map fop bop")
    assertCommandOutput("map foo", "No mapping found")
  }

  @Test
  fun `test map outputs mappings that are a prefix to arg and that have arg as a prefix`() {
    configureByText("\n")
    // Vim matches mappings that are a prefix to arg (e.g. mapping "f" matches arg "foo"),
    // and it matches mappings that have arg as a prefix (e.g., mapping "food" matches arg "foo").
    // I find this surprising
    enterCommand("map f bar")
    enterCommand("map food baz")
    assertCommandOutput("map foo",
      """
        |   f             bar
        |   food          baz
      """.trimMargin()
    )
  }

  @Test
  fun `test map outputs prefix and exact match mappings`() {
    configureByText("\n")
    enterCommand("map f bar")
    enterCommand("map foo quux")
    enterCommand("map food baz")
    assertCommandOutput("map foo",
      """
        |   f             bar
        |   foo           quux
        |   food          baz
      """.trimMargin()
    )
  }

  @Test
  fun `test map outputs prefix and exact match mappings when only used in single mode`() {
    configureByText("\n")
    // The implementation takes a simpler path if asking for the maps for a single mode. Verify this path too
    enterCommand("nmap f bar")
    enterCommand("nmap foo quux")
    enterCommand("nmap food baz")
    assertCommandOutput("nmap foo",
      """
        |n  f             bar
        |n  foo           quux
        |n  food          baz
      """.trimMargin()
    )
  }

  @Test
  fun `test map with only trailing spaces treated as no arguments`() {
    configureByText("\n")
    enterCommand("map foo bar")

    assertCommandOutput("map     ",
      """
        |   foo           bar
      """.trimMargin()
    )
  }

  @Test
  fun `test map with prefix ignores trailing spaces`() {
    configureByText("\n")
    enterCommand("imap foo bar")

    assertCommandOutput("imap f    ",
      """
        |i  foo           bar
      """.trimMargin()
    )
  }

  @Test
  fun testRecursiveMapping() {
    configureByText("\n")
    enterCommand("imap foo bar")
    enterCommand("imap bar baz")
    enterCommand("imap baz quux")
    typeText("i" + "foo")
    assertState("quux\n")
  }

  @Test
  fun `test dd with mapping starting with d`() {
    configureByText(
      """
      Hello$c 1
      Hello 2
      """.trimIndent(),
    )
    enterCommand("nmap dc k")
    typeText("dd")
    assertState(
      """
      Hello 2
      """.trimIndent(),
    )
  }

  @Test
  fun testNonRecursiveMapping() {
    configureByText("\n")
    enterCommand("inoremap a b")
    assertPluginError(false)
    enterCommand("inoremap b a")
    typeText("i" + "ab")
    assertState("ba\n")
  }

  @Test
  fun testNonRecursiveMapTable() {
    configureByText("\n")
    enterCommand("inoremap jj <Esc>")
    enterCommand("imap foo bar")

    assertCommandOutput("imap",
      """
        |i  foo           bar
        |i  jj          * <Esc>
      """.trimMargin(),
    )
  }

  @TestWithoutNeovim(reason = SkipNeovimReason.DIFFERENT)
  @Test
  fun testNop() {
    configureByText(
      """
  ${c}foo
  bar
  
      """.trimIndent(),
    )
    enterCommand("nnoremap <Right> <nop>")
    assertPluginError(false)
    typeText("l" + "<Right>")
    assertPluginError(false)
    assertState(
      """
  foo
  bar
  
      """.trimIndent(),
    )
    assertOffset(1)
    assertCommandOutput("nmap", "n  <Right>     * <Nop>")
  }

  @Test
  fun testIgnoreModifiers() {
    configureByText("\n")
    enterCommand("nmap <buffer> ,a /a<CR>")
    enterCommand("nmap <nowait> ,b /b<CR>")
    enterCommand("nmap <silent> ,c /c<CR>")
    enterCommand("nmap <special> ,d /d<CR>")
    enterCommand("nmap <script> ,e /e<CR>")
    enterCommand("nmap <expr> ,f '/f<CR>'")
    enterCommand("nmap <unique> ,g /g<CR>")

    assertCommandOutput("nmap",
      """
        |n  ,a            /a<CR>
        |n  ,b            /b<CR>
        |n  ,c            /c<CR>
        |n  ,d            /d<CR>
        |n  ,f            '/f<CR>'
        |n  ,g            /g<CR>
      """.trimMargin(),
    )
  }

  // VIM-645 |:nmap|
  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT, "Bad replace of term codes")
  @Test
  fun testMapSpace() {
    configureByText("foo\n")
    enterCommand("nmap <space> dw")
    typeText(" ")
    assertState("\n")
    typeText("i" + " " + "<Esc>")
    assertState(" \n")
  }

  // VIM-661 |:noremap| |r|
  @Test
  fun testNoMappingInReplaceCharacterArgument() {
    configureByText("${c}foo\n")
    enterCommand("noremap A Z")
    typeText("rA")
    assertState("Aoo\n")
  }

  // VIM-661 |:omap| |d| |t|
  @Test
  fun testNoMappingInNonFirstCharOfOperatorPendingMode() {
    configureByText("${c}foo, bar\n")
    enterCommand("omap , ?")
    typeText("dt,")
    assertState(", bar\n")
  }

  // VIM-666 |:imap|
  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT)
  @Test
  fun testIgnoreEverythingAfterBar() {
    configureByText("${c}foo\n")
    enterCommand("imap a b |c \" Something else")
    typeText("ia")
    assertState("b foo\n")
  }

  // VIM-666 |:imap|
  @Test
  fun testBarEscaped() {
    configureByText("${c}foo\n")
    enterCommand("imap a b \\| c")
    typeText("ia")
    assertState("b | cfoo\n")
  }

  // VIM-666 |:imap|
  @TestWithoutNeovim(reason = SkipNeovimReason.UNCLEAR)
  @Test
  fun testBarEscapedSeveralSpaces() {
    configureByText("${c}foo\n")
    enterCommand("imap a b \\| c    |")
    typeText("ia")
    assertState("b | c    foo\n")
  }

  // VIM-670 |:map|
  @Test
  fun testFirstCharIsNonRecursive() {
    configureByText("\n")
    enterCommand("map ab abcd")
    typeText("ab")
    assertState("bcd\n")
  }

  @Test
  @TestFor(issues = ["VIM-3507"])
  fun `test bar in mapping in search`() {
    configureByText("${c}I found it in a legendary land")
    enterCommand(":map t /4\\\\|a<CR>")
    typeText("t")
    assertState("I found it in ${c}a legendary land")
  }

  @Test
  @TestFor(issues = ["VIM-3569"])
  fun `test bar in mapping`() {
    configureByText("${c}I found it in a legendary land")
    enterCommand("nmap <leader>\\| dw")
    typeText("<leader>|")
    assertState("${c}found it in a legendary land")
  }

  // VIM-676 |:map|
  @TestWithoutNeovim(reason = SkipNeovimReason.VIM_SCRIPT)
  @Test
  fun testBackspaceCharacterInVimRc() {
    configureByText("\n")
    executeVimscript("inoremap # X\u0008#\n")
    typeText("i" + "#" + "<Esc>")
    assertState("#\n")
    assertMode(Mode.NORMAL())

    assertCommandOutput("imap", "i  #           * X<C-H>#")
  }

  // VIM-679 |:map|
  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT)
  @Test
  fun testCancelCharacterInVimRc() {
    configureByText(
      """
  ${c}foo
  bar
  
      """.trimIndent(),
    )
    executeVimscript("map \u0018i dd\n", true)
    typeText("i" + "#" + "<Esc>")
    assertState(
      """
  #foo
  bar
  
      """.trimIndent(),
    )
    assertMode(Mode.NORMAL())
    assertCommandOutput("map", "   <C-X>i        dd")
    typeText("<C-X>i")
    assertState("bar\n")
  }

  // VIM-679 |:map|
  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT)
  @Test
  fun testBarCtrlVEscaped() {
    configureByText("${c}foo\n")
    executeVimscript("imap a b \u0016|\u0016| c |\n")
    typeText("ia")
    assertState("b || c foo\n")
  }

  // VIM-679 |:map|
  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT, "bad term codes")
  @Test
  fun testCtrlMCtrlLAsNewLine() {
    configureByText("${c}foo\n")
    executeVimscript("map A :%s/foo/bar/g\r\u000C\n")
    typeText("A")
    assertState("bar\n")
  }

  // VIM-700 |:map|
  @Test
  fun testRemappingZero() {
    configureByText("x${c}yz\n")
    enterCommand("map 0 ~")
    typeText("0")
    assertState("xYz\n")
  }

  // VIM-700 |:map|
  @TestWithoutNeovim(reason = SkipNeovimReason.VIM_SCRIPT)
  @Test
  fun testRemappingZeroStillAllowsZeroToBeUsedInCount() {
    configureByText("a${c}bcdefghijklmnop\n")
    executeVimscript("map 0 ^")
    typeText("10~")
    assertState("aBCDEFGHIJKlmnop\n")
  }

  // VIM-700 |:map|
  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT, "bad term codes")
  @Test
  fun testRemappingDeleteOverridesRemovingLastDigitFromCount() {
    configureByText("a${c}bcdefghijklmnop\n")
    enterCommand("map <Del> ~")
    typeText("10<Del>")
    assertState("aBCDEFGHIJKlmnop\n")
  }

  // VIM-650 |mapleader|
  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT, "Bad replace of term codes")
  @Test
  fun testMapLeader() {
    configureByText("\n")
    enterCommand("let mapleader = \",\"")
    enterCommand("nmap <Leader>z izzz<Esc>")
    typeText(",z")
    assertState("zzz\n")
  }

  // VIM-650 |mapleader|
  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT, "Bad replace of term codes")
  @Test
  fun testMapLeaderToSpace() {
    configureByText("\n")
    enterCommand("let mapleader = \"\\<SPACE>\"")
    enterCommand("nmap <Leader>z izzz<Esc>")
    typeText(" z")
    assertState("zzz\n")
  }

  // VIM-650 |mapleader|
  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT, "Bad replace of term codes")
  @Test
  fun testMapLeaderToSpaceWithWhitespace() {
    configureByText("\n")
    enterCommand("let mapleader = \" \"")
    enterCommand("nmap <Leader>z izzz<Esc>")
    typeText(" z")
    assertState("zzz\n")
  }

  // VIM-650 |mapleader|
  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT, "Bad replace of term codes")
  @Test
  fun testMapLeaderToCtrlSpace() {
    configureByText("\n")
    enterCommand("let mapleader = \"\\<C-SPACE>\"")
    enterCommand("nmap <Leader>z izzz<Esc>")
    typeText("<C-SPACE>z")
    assertState("zzz\n")
  }

  // VIM-2817
  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT, "Bad replace of term codes")
  @Test
  fun testMapLeaderToEnter() {
    configureByText("\n")
    enterCommand("let mapleader = \"\\<CR>\"")
    enterCommand("nmap <Leader>z izzz<Esc>")
    typeText("<CR>z")
    assertState("zzz\n")
  }

  // VIM-2817
  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT, "Bad replace of term codes")
  @Test
  fun testMapLeaderToBackspace() {
    configureByText("\n")
    enterCommand("let mapleader = \"\\<BS>\"")
    enterCommand("nmap <Leader>z izzz<Esc>")
    typeText("<BS>z")
    assertState("zzz\n")
  }

  // VIM-2817
  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT, "Bad replace of term codes")
  @Test
  fun testMapLeaderToCtrlH() {
    configureByText("\n")
    enterCommand("let mapleader = \"\\<C-H>\"")
    enterCommand("nmap <Leader>z izzz<Esc>")
    typeText("<C-H>z")
    assertState("zzz\n")
  }

  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT, "Bad replace of term codes")
  @Test
  fun testMapLeaderToSingleQuotedSpecialKey() {
    configureByText("\n")
    enterCommand("let mapleader = '\\<C-SPACE>'")
    enterCommand("nmap <Leader>z izzz<Esc>")
    typeText("<C-SPACE>z")
    assertState("zzz\n")
  }

  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT, "bad replace term codes")
  @Test
  fun testAmbiguousMapping() {
    configureByText("\n")
    enterCommand("nmap ,f iHello<Esc>")
    enterCommand("nmap ,fc iBye<Esc>")
    typeText(",fdh")
    assertState("Helo\n")
    typeText("diw")
    assertState("\n")
    typeText(",fch")
    assertState("Bye\n")
  }

  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT, "bad term codes")
  @Test
  fun testLongAmbiguousMapping() {
    configureByText("\n")
    enterCommand("nmap ,foo iHello<Esc>")
    enterCommand("nmap ,fooc iBye<Esc>")
    typeText(",foodh")
    assertState("Helo\n")
    typeText("diw")
    assertState("\n")
    typeText(",fooch")
    assertState("Bye\n")
  }

  @Test
  fun `test map applies longest mapping`() {
    configureByText("\n")
    enterCommand("imap ab AB")
    enterCommand("imap abcd ABCD")
    typeText("i", "abcd", "<Esc>")
    assertState("ABCD\n")
  }

  @Test
  fun `test map falls back to previous longest mapping when abandoned`() {
    configureByText("\n")
    enterCommand("imap abc ABC")
    enterCommand("imap abcd ABCD")
    typeText("i", "abcg", "<Esc>")
    assertState("ABCg\n")
  }

  @Test
  fun `test map falls back to previous longest mapping when abandoned with shorter prefix`() {
    configureByText("\n")
    enterCommand("imap ab AB")
    enterCommand("imap abcd ABCD")
    typeText("i", "abcg", "<Esc>")
    assertState("ABcg\n")
  }

  @Test
  fun `test map falls back to previous longest mapping after timeout`() {
    configureByText("\n")
    enterCommand("imap ab AB")
    enterCommand("imap abcd ABCD")
    enterCommand("set timeoutlen=100")
    typeText("i", "abc")
    waitAndAssert(injector.globalOptions().timeoutlen + 100) {
      fixture.editor.document.text == "ABc\n"
    }
    assertState("ABc\n")
  }

  @Test
  fun `test map falls back to previous longest mapping after timeout with shorter prefix`() {
    configureByText("\n")
    enterCommand("imap ab AB")
    enterCommand("imap abcde ABCDE")
    enterCommand("set timeoutlen=100")
    typeText("i", "abcd")
    waitAndAssert(injector.globalOptions().timeoutlen + 100) {
      fixture.editor.document.text == "ABcd\n"
    }
    assertState("ABcd\n")
  }

  @TestWithoutNeovim(
    reason = SkipNeovimReason.SEE_DESCRIPTION,
    description = "Neovim represents <Plug> as a single character, so the comparison of the `map` states fails"
  )
  @Test
  fun testPlugMapping() {
    configureByText("\n")
    enterCommand("nmap ,f <Plug>Foo")
    enterCommand("nmap <Plug>Foo iHello<Esc>")
    typeText(",fa!<Esc>")
    assertState("Hello!\n")
  }

  @Test
  fun testIntersectingCommands() {
    configureByText("123${c}4567890")
    enterCommand("map ds h")
    enterCommand("map I 3l")
    typeText("dI")
    assertState("123${c}7890")
  }

  @Test
  fun testIntersectingCommands2() {
    configureByText("123${c}4567890")
    enterCommand("map as x")
    typeText("gas")
    assertState("123${c}567890")
  }

  @Test
  fun `test partial Plug mapping`() {
    doTest(
      listOf("i", "Xy"),
      "Lorem $c ipsum dolor sit amet",
      "Lorem Hello ipsum dolor sit amet",
      Mode.INSERT
    ) {
      enterCommand("imap <Plug>xy Hello")
      enterCommand("imap X <Plug>x")
    }
  }

  @Test
  fun `test abandoned Plug mapping replays all keys as text`() {
    // The default Vim behaviour for an abandoned mapping is to replay it, character by character, even if that makes no
    // sense for the mode or mapping, and will move the caret or delete text or whatever. This is also true for <Plug>
    // mappings, even though `<Plug>` is a special char that can't be typed by the user. When used in Insert mode, Vim
    // expands the special char to the string "<Plug>".
    doTest(
      listOf("i", "Xz"),
      "Lorem $c ipsum dolor sit amet",
      "Lorem <Plug>xz ipsum dolor sit amet",
      Mode.INSERT
    ) {
      enterCommand("imap <Plug>xy Hello")
      enterCommand("imap X <Plug>x")
    }
  }

  @Test
  fun `test partial Action mapping`() {
    doTest(
      listOf("i", "X(EditorToggleCase)"),
      "Lorem ${c}ipsum dolor sit amet",
      "Lorem IPSUM dolor sit amet",
      Mode.INSERT
    ) {
      enterCommand("imap X <Action>")
    }
  }

  @Test
  fun `test abandoned Action mapping replays all keys as text`() {
    // The mapping is looking for `<Action>(...)`, so we need to feed it a key that is not part of this mapping. A space
    // char will work
    doTest(
      listOf("i", "X( "),
      "Lorem $c ipsum dolor sit amet",
      "Lorem <Action>(  ipsum dolor sit amet",
      Mode.INSERT
    ) {
      enterCommand("imap X <Action>")
    }
  }

  @Test
  fun `test abandoned Action mapping replays all keys as text 2`() {
    doTest(
      listOf("i", "Xz"),
      "Lorem $c ipsum dolor sit amet",
      "Lorem <Action>z ipsum dolor sit amet",
      Mode.INSERT
    ) {
      enterCommand("imap X <Action>")
    }
  }

  @Test
  fun `test timedout Action mapping replays all keys as text`() {
    configureByText("Lorem $c ipsum dolor sit amet")
    enterCommand("imap X <Action>")
    enterCommand("set timeoutlen=100")
    typeText("i", "X")
    waitAndAssert(injector.globalOptions().timeoutlen + 100) {
      fixture.editor.document.text == "Lorem <Action> ipsum dolor sit amet"
    }
    assertState("Lorem <Action> ipsum dolor sit amet")
  }

  @TestWithoutNeovim(reason = SkipNeovimReason.DIFFERENT)
  @Test
  fun testMapZero() {
    configureByText("A quick ${c}brown fox jumps over the lazy dog")
    enterCommand("nmap 0 w")
    typeText("0")
    assertOffset(14)
  }

  @TestWithoutNeovim(reason = SkipNeovimReason.DIFFERENT)
  @Test
  fun testMapZeroIgnoredInCount() {
    configureByText("A quick ${c}brown fox jumps over the lazy dog. A quick brown fox jumps over the lazy dog")
    enterCommand("nmap 0 w")
    typeText("10w")
    assertOffset(51)
  }

  @TestWithoutNeovim(reason = SkipNeovimReason.DIFFERENT)
  @Test
  fun testMapNonZeroDigit() {
    configureByText("A quick ${c}brown fox jumps over the lazy dog")
    enterCommand("nmap 2 w")
    typeText("2")
    assertOffset(14)
  }

  @TestWithoutNeovim(reason = SkipNeovimReason.DIFFERENT)
  @Test
  fun testMapNonZeroDigitNotIncludedInCount() {
    configureByText("A quick ${c}brown fox jumps over the lazy dog. A quick brown fox jumps over the lazy dog")
    enterCommand("nmap 2 w")
    typeText("92")
    assertOffset(45)
  }

  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT, "Bad replace of term codes")
  @Test
  fun testShiftSpace() {
    configureByText("A quick ${c}brown fox jumps over the lazy dog. A quick brown fox jumps over the lazy dog")
    enterCommand("nmap <S-Space> w")
    typeText("<S-Space>")
    assertState("A quick brown ${c}fox jumps over the lazy dog. A quick brown fox jumps over the lazy dog")
  }

  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT, "Bad replace of term codes")
  @Test
  fun testShiftSpaceAndWorkInInsertMode() {
    configureByText("A quick ${c}brown fox jumps over the lazy dog. A quick brown fox jumps over the lazy dog")
    enterCommand("nmap <S-Space> w")
    typeText("i<S-Space>")
    assertState("A quick  ${c}brown fox jumps over the lazy dog. A quick brown fox jumps over the lazy dog")
  }

  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT, "Bad replace of term codes")
  @Test
  fun testShiftLetter() {
    configureByText("A quick ${c}brown fox jumps over the lazy dog. A quick brown fox jumps over the lazy dog")
    enterCommand("nmap <S-D> w")
    typeText("<S-D>")
    assertState("A quick brown ${c}fox jumps over the lazy dog. A quick brown fox jumps over the lazy dog")
  }

  @Test
  fun testUppercaseLetter() {
    configureByText("A quick ${c}brown fox jumps over the lazy dog. A quick brown fox jumps over the lazy dog")
    enterCommand("nmap D w")
    typeText("D")
    assertState("A quick brown ${c}fox jumps over the lazy dog. A quick brown fox jumps over the lazy dog")
  }

  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT, "Bad replace of term codes")
  @Test
  fun `test shift letter doesn't break insert mode`() {
    configureByText("A quick ${c}brown fox jumps over the lazy dog. A quick brown fox jumps over the lazy dog")
    enterCommand("nmap <S-D> w")
    typeText("<S-D>")
    assertState("A quick brown ${c}fox jumps over the lazy dog. A quick brown fox jumps over the lazy dog")

    typeText("iD<Esc>")
    assertState("A quick brown ${c}Dfox jumps over the lazy dog. A quick brown fox jumps over the lazy dog")
  }

  // todo keyPresses invoked inside a script should have access to the script context
  @TestWithoutNeovim(reason = SkipNeovimReason.PLUGIN_ERROR)
  @Test
  @Disabled
  fun `test map expr context 2`() {
    configureByText("\n")
    typeText(
      commandToKeys(
        """
      let s:var = 'itext'|
      nnoremap <expr> t s:var|
      fun! T()|
        normal t|
      endfun|
        """.trimIndent(),
      ),
    )
    assertState("\n")
    enterCommand("call T()")
    assertPluginError(false)
    assertState("text\n")

    typeText("t")
    assertPluginError(true)
    assertPluginErrorMessage("E121: Undefined variable: s:var")
  }


  @Test
  fun `test rhs with triangle brackets`() {
    configureByText("\n")
    enterCommand("inoremap p <p>")
    typeText("ip")
    assertState("<p>\n")
  }

  @Test
  fun `test pattern in mapping`() {
    configureByText(
      """
      private fun myfun(funArg: String) {
        println(${c}funArg)
      }
      """.trimIndent(),
    )
    enterCommand("nnoremap ,f ?\\<fun\\><CR>")
    typeText(",f")
    assertState(
      """
      private ${c}fun myfun(funArg: String) {
        println(funArg)
      }
      """.trimIndent(),
    )
  }

  @Test
  fun `test autocast to action notation`() {
    configureByText("\n")
    enterCommand("nmap ,a :action Back<CR>")
    enterCommand("nmap ,b :action Back<Cr>")
    enterCommand("nmap ,c :action Back<cr>")
    enterCommand("nmap ,d :action Back<ENTER>")
    enterCommand("nmap ,e :action Back<Enter>")
    enterCommand("nmap ,f :action Back<enter>")
    enterCommand("nmap ,g :action Back<C-M>")
    enterCommand("nmap ,h :action Back<C-m>")
    enterCommand("nmap ,i :action Back<c-m>")

    assertCommandOutput("nmap",
      """
        |n  ,a            <Action>(Back)
        |n  ,b            <Action>(Back)
        |n  ,c            <Action>(Back)
        |n  ,d            <Action>(Back)
        |n  ,e            <Action>(Back)
        |n  ,f            <Action>(Back)
        |n  ,g            <Action>(Back)
        |n  ,h            <Action>(Back)
        |n  ,i            <Action>(Back)
      """.trimMargin(),
    )
  }

  @Test
  fun `test autocast to action notation 2`() {
    configureByText("\n")
    enterCommand("nnoremap ,a :action Back<CR>")
    enterCommand("nnoremap ,b :action Back<Cr>")
    enterCommand("nnoremap ,c :action Back<cr>")
    enterCommand("nnoremap ,d :action Back<ENTER>")
    enterCommand("nnoremap ,e :action Back<Enter>")
    enterCommand("nnoremap ,f :action Back<enter>")
    enterCommand("nnoremap ,g :action Back<C-M>")
    enterCommand("nnoremap ,h :action Back<C-m>")
    enterCommand("nnoremap ,i :action Back<c-m>")

    assertCommandOutput("nnoremap",
      """
        |n  ,a            <Action>(Back)
        |n  ,b            <Action>(Back)
        |n  ,c            <Action>(Back)
        |n  ,d            <Action>(Back)
        |n  ,e            <Action>(Back)
        |n  ,f            <Action>(Back)
        |n  ,g            <Action>(Back)
        |n  ,h            <Action>(Back)
        |n  ,i            <Action>(Back)
      """.trimMargin(),
    )
  }

  @Test
  fun `test command from map isn't added to history`() {
    configureByText("\n")
    enterCommand("map A :echo 42<CR>")
    typeText("A")
    assertExOutput("42")
    assertEquals(
      "map A :echo 42<CR>",
      injector.historyGroup.getEntries(VimHistory.Type.Command, 0, 0).last().entry,
    )
  }

  @TestFor(issues = ["VIM-3103"])
  @TestWithoutNeovim(reason = SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test map enter to action`() {
    configureByText(
      """
     Lorem Ipsum

     Lorem ipsum dolor sit amet,
     ${c}consectetur adipiscing elit
     Sed in orci mauris.
     Cras id tellus in ex imperdiet egestas. 
    """.trimIndent()
    )
    enterCommand("map <Enter> <Action>(EditorSelectWord)")
    typeText("<Enter>")
    assertState(
      """
     Lorem Ipsum

     Lorem ipsum dolor sit amet,
     ${s}${c}consectetur${se} adipiscing elit
     Sed in orci mauris.
     Cras id tellus in ex imperdiet egestas. 
    """.trimIndent()
    )
  }

  @TestWithoutNeovim(reason = SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `test count is applied to action mapping`() {
    configureByText(
      """
     ${c}line0
     line1
     line2
     line3
     line4
     line5
    """.trimIndent()
    )
    enterCommand("map gj :action EditorCloneCaretBelow<CR>")
    typeText("5gj")
    // The count should run the cloning action 5 times, leaving 5 cloned carets plus the original.
    assertState(
      """
     ${c}line0
     ${c}line1
     ${c}line2
     ${c}line3
     ${c}line4
     ${c}line5
    """.trimIndent()
    )
  }

  @TestFor(issues = ["VIM-2929"])
  @TestWithoutNeovim(reason = SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `mapping to handler with exception`() {
    configureByText(
      """
     Lorem Ipsum

     Lorem ipsum dolor sit amet,
     ${c}consectetur adipiscing elit
     Sed in orci mauris.
     Cras id tellus in ex imperdiet egestas. 
    """.trimIndent()
    )
    injector.keyGroup.putKeyMapping(MappingMode.NXO, keys("abc"), exceptionMappingOwner, ExceptionHandler(), false)

    enterCommand("map k abcx")

    val exception = assertThrows<Throwable> {
      LoggedErrorProcessor.executeWith<Throwable>(OnlyThrowLoggedErrorProcessor) {
        typeText("k")
      }
    }
    assertEquals(ExceptionHandler.exceptionMessage, exception.cause!!.cause!!.cause!!.message)

    assertTrue(KeyHandler.getInstance().keyStack.isEmpty())
  }

  @TestFor(issues = ["VIM-3601"])
  @Test
  fun `mapping to something with bars`() {
    configureByText(
      """
     Lorem Ipsum

     Lorem ipsum dolor sit amet,
     ${c}consectetur adipiscing elit
     Sed in orci mauris.
     Cras id tellus in ex imperdiet egestas. 
    """.trimIndent()
    )
    enterCommand("map k :echo 4<CR> \\| :echo 42<CR>")
    typeText("k")
    assertExOutput("4\n42")
  }

  @Test
  fun `test map! parsing`() {
    doTest(
      listOf("i", "foo", "<Esc>"),
      """|
        |Lorem Ipsum
        |
        |Lorem ipsum dolor sit amet,
        |${c}consectetur adipiscing elit
        |Sed in orci mauris.
        |Cras id tellus in ex imperdiet egestas. 
      """.trimMargin(),
      """|
        |Lorem Ipsum
        |
        |Lorem ipsum dolor sit amet,
        |ba${c}rconsectetur adipiscing elit
        |Sed in orci mauris.
        |Cras id tellus in ex imperdiet egestas. 
      """.trimMargin()
    ) {
      enterCommand("map! foo bar")
    }
  }

  @Test
  fun `test map! parsing 2`() {
    doTest(
      "!",
      """|
        |Lorem Ipsum
        |
        |Lorem ipsum dolor sit amet,
        |${c}consectetur adipiscing elit
        |Sed in orci mauris.
        |Cras id tellus in ex imperdiet egestas. 
      """.trimMargin(),
      """|
        |Lorem Ipsum
        |
        |Lorem ipsum dolor sit amet,
        |${c}Sed in orci mauris.
        |Cras id tellus in ex imperdiet egestas. 
      """.trimMargin()
    ) {
      // Make sure we parse `map !` differently to `map!`
      // Remember that `map` is NVO and `map!` is IC. If this is correctly parsed, we have to test it in e.g., Normal
      enterCommand("map ! dd")
    }
  }

  @Test
  fun `test map with trailing spaces`() {
    doTest(
      listOf("i", "b", "<Esc>"),
      "",
      "test    "
    ) {
      enterCommand("imap b test    ")
    }
  }

  @Test
  fun `test map Tab in Normal mode`() {
    doTest(
      listOf("<Tab>"),
      "",
      "hello",
    ) {
      enterCommand("nmap <Tab> ihello<Esc>")
    }
  }

  @TestFor(issues = ["VIM-2331"])
  @Test
  fun `test map Tab in Insert mode`() {
    doTest(
      listOf("i", "<Tab>", "<Esc>"),
      "",
      "hello",
    ) {
      enterCommand("imap <Tab> hello")
    }
  }

  @TestFor(issues = ["https://github.com/JetBrains/ideavim/discussions/938"])
  @Test
  fun `test map Shift+Tab`() {
    doTest(
      listOf("i", "<S-Tab>", "<Esc>"),
      "",
      "hello",
    ) {
      enterCommand("imap <S-Tab> hello")
    }
  }

  @TestFor(issues = ["VIM-4349"])
  @Test
  fun `test map Alt+quote does not take Alt+Right`() {
    configureByText("${c}foo bar\n")
    enterCommand("nmap <A-'> w")
    assertPluginError(false)

    typeText("<A-Right>")
    assertOffset(0)
    typeText("<A-'>")
    assertOffset(4)
    assertCommandOutput("nmap", "n  <A-'>         w")
  }

  @TestFor(issues = ["VIM-4349"])
  @Test
  fun `test map Alt+backquote does not take keypad 0`() {
    configureByText("${c}foo bar\n")
    enterCommand("nmap <A-`> w")
    assertPluginError(false)

    typeText("<A-k0>")
    assertOffset(0)
    typeText("<A-`>")
    assertOffset(4)
  }

  @TestFor(issues = ["VIM-4349"])
  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT, "Vim maps <A-%>, IdeaVim has no key code for it")
  @Test
  fun `test map of shifted punctuation with modifier reports error`() {
    configureByText("${c}foo bar\n")
    enterCommand("nmap <A-%> w")

    assertPluginError(true)
    assertPluginErrorMessage("Cannot map <A-%>: no key types this character, map the key itself, e.g. <A-S-5> instead of <A-%>")
    assertCommandOutput("nmap", "No mapping found")
    typeText("<A-Left>")
    assertOffset(0)
  }

  @TestFor(issues = ["VIM-4349"])
  @Test
  fun `test map of shifted punctuation by its key`() {
    configureByText("${c}foo bar\n")
    enterCommand("nmap <A-S-5> w")
    assertPluginError(false)

    typeText("<A-S-5>")
    assertOffset(4)
  }

  @TestFor(issues = ["VIM-4349"])
  @Test
  fun `test map of control character with caret`() {
    configureByText("${c}foo bar\n")
    enterCommand("nmap <C-^> w")
    assertPluginError(false)

    typeText("<C-^>")
    assertOffset(4)
  }

  @TestFor(issues = ["VIM-2049"])
  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT, "Vim maps <C-_>, IdeaVim has no key code for it")
  @Test
  fun `test map of Ctrl+underscore reports error`() {
    configureByText("${c}foo bar\n")
    enterCommand("noremap <silent> <C-_> :noh<CR><CR>")

    assertPluginError(true)
    assertPluginErrorMessage("Cannot map <C-_>: no key types this character, map the key itself, e.g. <C-S--> instead of <C-_>")
    assertCommandOutput("map", "No mapping found")
  }

  @TestFor(issues = ["VIM-2049"])
  @Test
  fun `test map of Ctrl+underscore by its key`() {
    configureByText("${c}foo bar\n")
    enterCommand("nmap <C-S--> w")
    assertPluginError(false)

    typeText("<C-S-->")
    assertOffset(4)
  }

  @TestFor(issues = ["VIM-1778"])
  @Test
  fun `test map of accented character`() {
    configureByText("alpha b${c}ravo charlie\n")
    enterCommand("nnoremap é viw")
    assertPluginError(false)

    typeText("é")
    assertMode(Mode.VISUAL(SelectionType.CHARACTER_WISE))
    assertSelection("bravo")
  }

  @TestFor(issues = ["VIM-1947"])
  @Test
  fun `test map of guillemets to counts`() {
    configureByText("${c}abcdefghij abcdefghij\n")
    enterCommand("noremap « 2")
    enterCommand("noremap » 3")
    assertPluginError(false)

    typeText("«l")
    assertOffset(2)
    typeText("0»l")
    assertOffset(3)
  }

  @TestFor(issues = ["VIM-3244"])
  @TestWithoutNeovim(reason = SkipNeovimReason.DIFFERENT)
  @Test
  fun `test mapping with quit that closes the last editor`() {
    configureByText("${c}foo\nbar\n")
    enterCommand("nmap X :q<CR>jk")

    typeText("X")

    assertPluginError(false)
  }

  @TestFor(issues = ["VIM-3244"])
  @TestWithoutNeovim(reason = SkipNeovimReason.DIFFERENT)
  @Test
  fun `test expression mapping with quit that closes the last editor`() {
    configureByText("${c}foo\nbar\n")
    enterCommand("nmap <expr> X ':q<CR>jk'")

    typeText("X")

    assertPluginError(false)
  }
}
