/*
 * Copyright 2003-2023 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */
package org.jetbrains.plugins.ideavim.action

import com.google.common.collect.Lists
import com.intellij.idea.TestFor
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.api.VimMarkService
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.newapi.IjVimEditor
import com.maddyhome.idea.vim.state.mode.Mode
import com.maddyhome.idea.vim.state.mode.SelectionType
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimBehaviorDiffers
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test
import kotlin.test.assertNotNull

@Suppress("SpellCheckingInspection")
class MarkTest : VimTestCase() {
  @Test
  fun `test mappings return to the saved position after opening a line`() {
    configureByText("first line\nseco<caret>nd line\nthird line\n")
    enterCommand("nnoremap - m`o<Esc>``")
    enterCommand("nnoremap _ m`O<Esc>``")

    typeText("-")
    assertState("first line\nseco<caret>nd line\n\nthird line\n")
    assertState(Mode.NORMAL())

    typeText("_")
    assertState("first line\n\nseco<caret>nd line\n\nthird line\n")
    assertState(Mode.NORMAL())
  }

  // |m|
  @Test
  fun testLocalMark() {
    typeTextInFile(
      injector.parser.parseKeys("ma"),
      """    foo
    ba<caret>r
    baz
""",
    )
    val vimEditor: VimEditor = IjVimEditor(fixture.editor)
    val mark = getMark(vimEditor.primaryCaret(), 'a')
    assertNotNull<Any>(mark)
    kotlin.test.assertEquals(1, mark.line)
    kotlin.test.assertEquals(6, mark.col)
  }

  // |m|
  @Test
  fun testGlobalMark() {
    typeTextInFile(
      injector.parser.parseKeys("mG"),
      """    foo
    ba<caret>r
    baz
""",
    )
    val vimEditor: VimEditor = IjVimEditor(fixture.editor)
    val mark = getMark(vimEditor.primaryCaret(), 'G')
    assertNotNull<Any>(mark)
    kotlin.test.assertEquals(1, mark.line)
    kotlin.test.assertEquals(6, mark.col)
  }

  // |m|
  @Test
  fun testMarkIsDeletedWhenLineIsDeleted() {
    typeTextInFile(
      injector.parser.parseKeys("mx" + "dd"),
      """    foo
    ba<caret>r
    baz
""",
    )
    val vimEditor: VimEditor = IjVimEditor(fixture.editor)
    val mark = getMark(vimEditor.primaryCaret(), 'x')
    kotlin.test.assertNull(mark)
  }

  // |m|
  @Test
  fun testMarkIsNotDeletedWhenLineIsOneCharAndReplaced() {
    typeTextInFile(
      injector.parser.parseKeys("ma" + "r1"),
      """
     foo
     <caret>0
     bar
     
      """.trimIndent(),
    )
    val vimEditor: VimEditor = IjVimEditor(fixture.editor)
    val mark = getMark(vimEditor.primaryCaret(), 'a')
    assertNotNull<Any>(mark)
  }

  // |m|
  @Test
  fun testMarkIsNotDeletedWhenLineIsChanged() {
    typeTextInFile(
      injector.parser.parseKeys("ma" + "cc"),
      """    foo
    ba<caret>r
    baz
""",
    )
    val vimEditor: VimEditor = IjVimEditor(fixture.editor)
    val mark = getMark(vimEditor.primaryCaret(), 'a')
    assertNotNull<Any>(mark)
  }

  // |m|
  @Test
  fun testMarkIsMovedUpWhenLinesArePartiallyDeletedAbove() {
    typeTextInFile(
      injector.parser.parseKeys("mx" + "2k" + "dd" + "0dw"),
      """    foo
    bar
    ba<caret>z
""",
    )
    val vimEditor: VimEditor = IjVimEditor(fixture.editor)
    val mark = getMark(vimEditor.primaryCaret(), 'x')
    assertNotNull<Any>(mark)
    kotlin.test.assertEquals(1, mark.line)
    kotlin.test.assertEquals(6, mark.col)
  }

  // |m|
  @Test
  fun testMarkIsMovedUpWhenLinesAreDeletedAbove() {
    typeTextInFile(
      injector.parser.parseKeys("mx" + "2k" + "2dd"),
      """    foo
    bar
    ba<caret>z
""",
    )
    val vimEditor: VimEditor = IjVimEditor(fixture.editor)
    val mark = getMark(vimEditor.primaryCaret(), 'x')
    assertNotNull<Any>(mark)
    kotlin.test.assertEquals(0, mark.line)
    kotlin.test.assertEquals(6, mark.col)
  }

  // |m|
  @Test
  fun testMarkIsMovedDownWhenLinesAreInsertedAbove() {
    typeTextInFile(
      injector.parser.parseKeys("mY" + "Obiff"),
      """
     foo
     ba<caret>r
     baz
     
      """.trimIndent(),
    )
    val vimEditor: VimEditor = IjVimEditor(fixture.editor)
    val mark = getMark(vimEditor.primaryCaret(), 'Y')
    assertNotNull<Any>(mark)
    kotlin.test.assertEquals(2, mark.line)

    // Currently broken, needs investigation
    // Because of some reason system mark is recreated. As we're on a different column at this moment, this breaks test
//      assertEquals(2, mark.col)
  }

  // |m|
  @Test
  fun testMarkIsMovedDownWhenLinesAreInsertedAboveWithIndentation() {
    typeTextInFile(
      injector.parser.parseKeys("mY" + "Obiff"),
      """    foo
    ba<caret>r
    baz
""",
    )
    val vimEditor: VimEditor = IjVimEditor(fixture.editor)
    val mark = getMark(vimEditor.primaryCaret(), 'Y')
    assertNotNull<Any>(mark)
    kotlin.test.assertEquals(2, mark.line)

    // Currently broken, needs investigation
    // Because of some reason system mark is recreated. As we're on a different column at this moment, this breaks test
//      assertEquals(6, mark.col)
  }

  // |m| |`|
  @Test
  fun testMarkAndJumpToMark() {
    typeTextInFile(
      injector.parser.parseKeys("6l" + "mZ" + "G$" + "`Z"),
      """    foo
    bar
    baz
""",
    )
    assertOffset(6)
  }

  // |m| |'|
  @Test
  fun testMarkAndJumpToMarkLeadingSpace() {
    typeTextInFile(
      injector.parser.parseKeys("6l" + "mb" + "G$" + "'b"),
      """    foo
    bar
    baz
""",
    )
    assertOffset(4)
  }

  // |m| |`|
  @Test
  fun testDeleteBacktickMotionIsCharacterWise() {
    typeTextInFile(
      injector.parser.parseKeys("mk" + "kh" + "d`k"),
      """    abcd
    efgh
    ij<caret>kl
    mnop
""",
    )
    assertState(
      """    abcd
    ekl
    mnop
""",
    )
  }

  // |m| |`|
  @Test
  fun testDeleteSingleQuoteMotionIsLineWise() {
    typeTextInFile(
      injector.parser.parseKeys("mk" + "kh" + "d'k"),
      """    abcd
    efgh
    ij<caret>kl
    mnop
""",
    )
    assertState(
      """    abcd
    mnop
""",
    )
  }

  // VIM-43 |i| |`.|
  @TestWithoutNeovim(reason = SkipNeovimReason.UNCLEAR)
  @Test
  fun testGotoLastChangePosition() {
    typeTextInFile(
      injector.parser.parseKeys("i" + "hello " + "<Esc>" + "gg" + "`."),
      """
                one two
                <caret>hello world
                three four
                
      """.trimIndent(),
    )
    assertOffset(13)
  }

  // VIM-43 |p| |`.|
  @Test
  fun testGotoLastPutPosition() {
    typeTextInFile(
      injector.parser.parseKeys("yy" + "p" + "gg" + "`."),
      """
     one two
     <caret>three
     four five
     
      """.trimIndent(),
    )
    assertOffset(14)
  }

  // VIM-3731 |m| |[`|
  @Test
  fun testGotoPreviousMark() {
    typeTextInFile(
      injector.parser.parseKeys("ma" + "jmb" + "wmc" + "[`"),
      """
      one two
      <caret>three
      four five
     
      """.trimIndent(),
    )
    assertOffset(14)
  }

  // VIM-3731 |m| |[`|
  @Test
  fun testGotoPreviousMarkIgnoresPlacingOrder() {
    typeTextInFile(
      injector.parser.parseKeys("mb" + "kma" + "jwmc" + "[`"),
      """
      one two
      three
      <caret>four five
     
      """.trimIndent(),
    )
    assertOffset(14)
  }

  // VIM-3731 |m| |[`|
  @Test
  fun testGotoPreviousMarkMultipleMarksOnSamePosition() {
    typeTextInFile(
      injector.parser.parseKeys("mb" + "kma" + "jwmcmd" + "[`"),
      """
      one two
      three
      <caret>four five
     
      """.trimIndent(),
    )
    assertOffset(14)
  }

  // VIM-3731 |m| |[`|
  @Test
  fun testGotoPreviousMarkWithCount() {
    typeTextInFile(
      injector.parser.parseKeys("ma" + "jmb" + "wmc" + "2[`"),
      """
      one two
      <caret>three
      four five
     
      """.trimIndent(),
    )
    assertOffset(8)
  }

  // VIM-3731 |m| |[`|
  @Test
  fun testGotoPreviousMarkWithExcessiveCount() {
    typeTextInFile(
      injector.parser.parseKeys("ma" + "jmb" + "wmc" + "5[`"),
      """
      one two
      <caret>three
      four five
     
      """.trimIndent(),
    )
    assertOffset(8)
  }

  // VIM-3731 |m| |[`|
  @Test
  fun testGotoPreviousMarkBeforeFirstMarkDoesNothing() {
    typeTextInFile(
      injector.parser.parseKeys("ma" + "jmb" + "wmc" + "ggw"+ "[`"),
      """
      one two
      <caret>three
      four five
     
      """.trimIndent(),
    )
    assertOffset(4)
  }

  // VIM-3731 |m| |]`|
  @Test
  fun testGotoNextMark() {
    typeTextInFile(
      injector.parser.parseKeys("ma" + "jmb" + "wmc" + "gg" + "]`"),
      """
      one two
      <caret>three
      four five
     
      """.trimIndent(),
    )
    assertOffset(8)
  }

  // VIM-3731 |m| |]`|
  @Test
  fun testGotoNextMarkIgnoresPlacingOrder() {
    typeTextInFile(
      injector.parser.parseKeys("mb" + "kma" + "jwmc" + "gg" + "]`"),
      """
      one two
      three
      <caret>four five
     
      """.trimIndent(),
    )
    assertOffset(8)
  }

  // VIM-3731 |m| |]`|
  @Test
  fun testGotoNextMarkMultipleMarksOnSamePosition() {
    typeTextInFile(
      injector.parser.parseKeys("mbmd" + "kma" + "jwmc" + "ggjj" + "]`"),
      """
      one two
      three
      <caret>four five
     
      """.trimIndent(),
    )
    assertOffset(19)
  }

  // VIM-3731 |m| |]`|
  @Test
  fun testGotoNextMarkWithCount() {
    typeTextInFile(
      injector.parser.parseKeys("ma" + "jmb" + "wmc" + "gg" + "2]`"),
      """
      one two
      <caret>three
      four five
     
      """.trimIndent(),
    )
    assertOffset(14)
  }

  // VIM-3731 |m| |]`|
  @Test
  fun testGotoNextMarkWithExcessiveCount() {
    typeTextInFile(
      injector.parser.parseKeys("ma" + "jmb" + "wmc" + "gg" + "5]`"),
      """
      one two
      <caret>three
      four five
     
      """.trimIndent(),
    )
    assertOffset(19)
  }

  // VIM-3731 |m| |]`|
  @Test
  fun testGotoNextMarkAfterLastMarkDoesNothing() {
    typeTextInFile(
      injector.parser.parseKeys("ma" + "jmb" + "wmc" + "ll"+ "]`"),
      """
      one two
      <caret>three
      four five
     
      """.trimIndent(),
    )
    assertOffset(21)
  }

  // |i| |`]|
  @Test
  fun testGotoLastChangePositionEnd() {
    doTest(
      Lists.newArrayList("yiw", "P", "gg", "`]"),
      """
     one two
     <caret>three
     four five
     
      """.trimIndent(),
      """
                one two
                thre<caret>ethree
                four five
                
      """.trimIndent(),
      Mode.NORMAL(),
    )
  }

  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT, "This test freezes")
  @Test
  fun testVisualMarks() {
    configureByText("Oh, <caret>hi Mark")
    typeText(injector.parser.parseKeys("vw<Esc>"))
    typeText(injector.parser.parseKeys("`<"))
    assertOffset(4)
    typeText(injector.parser.parseKeys("`>"))
    assertOffset(7)
  }

  @Test
  fun testVisualMarksForBackwardsSelection() {
    configureByText("Oh, hi <caret>Mark")
    typeText(injector.parser.parseKeys("vb<Esc>"))
    typeText(injector.parser.parseKeys("`<"))
    assertOffset(4)
    typeText(injector.parser.parseKeys("`>"))
    assertOffset(7)
  }

  // we change start mark, but actually the start and end has changed
  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT, "This test freezes")
  @Test
  fun testChangeSelectionStartMarkToBelowPosition() {
    configureByText("lala\nl<caret>alala\nlala\n")
    typeText(injector.parser.parseKeys("v3l<Esc>"))
    typeText(injector.parser.parseKeys("`<"))
    assertOffset(6)
    typeText(injector.parser.parseKeys("`>"))
    assertOffset(9)
    typeText(injector.parser.parseKeys("jhm<"))
    typeText(injector.parser.parseKeys("`<"))
    assertOffset(9)
    typeText(injector.parser.parseKeys("`>"))
    assertOffset(14)
  }

  // we change end mark and only end changes
  @Test
  fun testChangeSelectionEndMarkToBelowPosition() {
    configureByText("lala\nl<caret>alala\nlala\n")
    typeText(injector.parser.parseKeys("v3l<Esc>"))
    typeText(injector.parser.parseKeys("`<"))
    assertOffset(6)
    typeText(injector.parser.parseKeys("`>"))
    assertOffset(9)
    typeText(injector.parser.parseKeys("jhm>"))
    typeText(injector.parser.parseKeys("`<"))
    assertOffset(6)
    typeText(injector.parser.parseKeys("`>"))
    assertOffset(14)
  }

  // we change start mark, but end changes
  @Test
  fun testChangeReversedSelectionStartMarkToBelowPosition() {
    configureByText("lala\nlala<caret>la\nlala\n")
    typeText(injector.parser.parseKeys("v3h<Esc>"))
    typeText(injector.parser.parseKeys("`<"))
    assertOffset(6)
    typeText(injector.parser.parseKeys("`>"))
    assertOffset(9)
    typeText(injector.parser.parseKeys("jhm<"))
    typeText(injector.parser.parseKeys("`<"))
    assertOffset(6)
    typeText(injector.parser.parseKeys("`>"))
    assertOffset(14)
  }

  // we change end mark, but start and end are changed
  @Test
  fun testChangeReversedSelectionEndMarkToBelowPosition() {
    configureByText("lala\nlala<caret>la\nlala\n")
    typeText(injector.parser.parseKeys("v3h<Esc>"))
    typeText(injector.parser.parseKeys("`<"))
    assertOffset(6)
    typeText(injector.parser.parseKeys("`>"))
    assertOffset(9)
    typeText(injector.parser.parseKeys("jhm>"))
    typeText(injector.parser.parseKeys("`<"))
    assertOffset(9)
    typeText(injector.parser.parseKeys("`>"))
    assertOffset(14)
  }

  // we change start mark and only it changes
  @Test
  fun testChangeSelectionStartMarkToUpperPosition() {
    configureByText("lala\nl<caret>alala\nlala\n")
    typeText(injector.parser.parseKeys("v3l<Esc>"))
    typeText(injector.parser.parseKeys("`<"))
    assertOffset(6)
    typeText(injector.parser.parseKeys("`>"))
    assertOffset(9)
    typeText(injector.parser.parseKeys("khhm<"))
    typeText(injector.parser.parseKeys("`<"))
    assertOffset(1)
    typeText(injector.parser.parseKeys("`>"))
    assertOffset(9)
  }

  // we change end mark, but both start and end marks are changed
  @Test
  fun testChangeSelectionEndMarkToUpperPosition() {
    configureByText("lala\nl<caret>alala\nlala\n")
    typeText(injector.parser.parseKeys("v3l<Esc>"))
    typeText(injector.parser.parseKeys("`<"))
    assertOffset(6)
    typeText(injector.parser.parseKeys("`>"))
    assertOffset(9)
    typeText(injector.parser.parseKeys("khhm>"))
    typeText(injector.parser.parseKeys("`<"))
    assertOffset(1)
    typeText(injector.parser.parseKeys("`>"))
    assertOffset(6)
  }

  // we change end mark, but both start and end marks are changed
  @Test
  fun testChangeReversedSelectionStartMarkToUpperPosition() {
    configureByText("lala\nlala<caret>la\nlala\n")
    typeText(injector.parser.parseKeys("v3h<Esc>"))
    typeText(injector.parser.parseKeys("`<"))
    assertOffset(6)
    typeText(injector.parser.parseKeys("`>"))
    assertOffset(9)
    typeText(injector.parser.parseKeys("khhm<"))
    typeText(injector.parser.parseKeys("`<"))
    assertOffset(1)
    typeText(injector.parser.parseKeys("`>"))
    assertOffset(6)
  }

  // we change end mark, but both start and end marks are changed
  @Test
  fun testChangeReversedSelectionEndMarkToUpperPosition() {
    configureByText("lala\nlala<caret>la\nlala\n")
    typeText(injector.parser.parseKeys("v3h<Esc>"))
    typeText(injector.parser.parseKeys("`<"))
    assertOffset(6)
    typeText(injector.parser.parseKeys("`>"))
    assertOffset(9)
    typeText(injector.parser.parseKeys("khhm>"))
    typeText(injector.parser.parseKeys("`<"))
    assertOffset(1)
    typeText(injector.parser.parseKeys("`>"))
    assertOffset(9)
  }

  @Test
  fun testVisualLineSelectionMarks() {
    configureByText(
      """
    My mother taught me this trick:
    if you repeat something <caret>over and over again it loses its meaning.
    For example: homework, homework, homework, homework, homework, homework, homework, homework, homework.
    See, nothing.
    
      """.trimIndent(),
    )
    typeText(injector.parser.parseKeys("Vj<Esc>"))
    typeText(injector.parser.parseKeys("`<"))
    assertOffset(32)
    typeText(injector.parser.parseKeys("`>"))
    assertOffset(199)
  }

  @Test
  fun testReversedVisualLineSelectionMarks() {
    configureByText(
      """
    My mother taught me this trick:
    if you repeat something over and over again it loses its meaning.
    For example: homework, homework, homework, homework, <caret>homework, homework, homework, homework, homework.
    See, nothing.
    
      """.trimIndent(),
    )
    typeText(injector.parser.parseKeys("Vk<Esc>"))
    typeText(injector.parser.parseKeys("`<"))
    assertOffset(32)
    typeText(injector.parser.parseKeys("`>"))
    assertOffset(199)
  }

  @Test
  fun testMulticaretMark() {
    configureByText(
      """
    My mother <caret>taught me this trick:
    if you repeat something <caret>over and over again it loses its meaning.
    For example: homework, homework, homework, homework, <caret>homework, homework, homework, homework, homework.
    See, nothing.
    
      """.trimIndent(),
    )
    typeText("ma$")
    assertState(
      """
    My mother taught me this trick<caret>:
    if you repeat something over and over again it loses its meaning<caret>.
    For example: homework, homework, homework, homework, homework, homework, homework, homework, homework<caret>.
    See, nothing.
    
      """.trimIndent(),
    )
    typeText("`a")
    assertState(
      """
    My mother <caret>taught me this trick:
    if you repeat something <caret>over and over again it loses its meaning.
    For example: homework, homework, homework, homework, <caret>homework, homework, homework, homework, homework.
    See, nothing.
    
      """.trimIndent(),
    )
  }

  @Test
  fun testMulticaretSelectionMarks() {
    configureByText(
      """
    My mother <caret>taught me this trick:
    if you repeat something <caret>over and over again it loses its meaning.
    For example: homework, homework, homework, homework, <caret>homework, homework, homework, homework, homework.
    See, nothing.
    
      """.trimIndent(),
    )
    typeText("vey\$p")
    assertState(
      """
    My mother taught me this trick:taught
    if you repeat something over and over again it loses its meaning.over
    For example: homework, homework, homework, homework, homework, homework, homework, homework, homework.homework
    See, nothing.
    
      """.trimIndent(),
    )
    typeText("gv")
    assertState(
      """
    My mother <selection>taugh<caret>t</selection> me this trick:taught
    if you repeat something <selection>ove<caret>r</selection> and over again it loses its meaning.over
    For example: homework, homework, homework, homework, <selection>homewor<caret>k</selection>, homework, homework, homework, homework.homework
    See, nothing.
    
      """.trimIndent(),
    )
  }

  @Test
  fun testMulticaretPreviousNextMark() {
    configureByText(
      """
    My mother <caret>taught me this trick:
    if you repeat something <caret>over and over again it loses its meaning.
    For example: homework, homework, homework, homework, <caret>homework, homework, homework, homework, homework.
    See, nothing.
    
      """.trimIndent(),
    )
    typeText("mawmbw")
    assertState(
      """
    My mother taught me <caret>this trick:
    if you repeat something over and <caret>over again it loses its meaning.
    For example: homework, homework, homework, homework, homework, <caret>homework, homework, homework, homework.
    See, nothing.
    
      """.trimIndent(),
    )
    typeText("[`")
    assertState(
      """
    My mother taught <caret>me this trick:
    if you repeat something over <caret>and over again it loses its meaning.
    For example: homework, homework, homework, homework, homework<caret>, homework, homework, homework, homework.
    See, nothing.
    
      """.trimIndent(),
    )
    typeText("[`")
    assertState(
      """
    My mother <caret>taught me this trick:
    if you repeat something <caret>over and over again it loses its meaning.
    For example: homework, homework, homework, homework, <caret>homework, homework, homework, homework, homework.
    See, nothing.
    
      """.trimIndent(),
    )
    typeText("[`") // Does nothing on first mark.
    assertState(
      """
    My mother <caret>taught me this trick:
    if you repeat something <caret>over and over again it loses its meaning.
    For example: homework, homework, homework, homework, <caret>homework, homework, homework, homework, homework.
    See, nothing.
    
      """.trimIndent(),
    )
    typeText("5]`") // Excessive count goes to last mark.
    assertState(
      """
    My mother taught <caret>me this trick:
    if you repeat something over <caret>and over again it loses its meaning.
    For example: homework, homework, homework, homework, homework<caret>, homework, homework, homework, homework.
    See, nothing.

      """.trimIndent(),
    )
  }

  // VIM-4107 |[| |]| |u|
  @TestFor(issues = ["VIM-4107"])
  @VimBehaviorDiffers(
    originalVimAfter = "The ${c}quick brown fox jumps",
    description = "Vim/Neovim updates change marks '[' and ']' during undo to point to the restored text. " +
      "IdeaVim keeps them at the original change position.",
    shouldBeFixed = true,
  )
  @Test
  fun `test change marks updated after undo`() {
    // Start with caret at position 4 (before 'quick'), move right 4 chars, delete 3 words, then undo
    configureByText("The ${c}quick brown fox jumps")
    typeText(injector.parser.parseKeys("4ld3wu"))

    val vimEditor: VimEditor = IjVimEditor(fixture.editor)
    val changeMark = getMark(vimEditor.primaryCaret(), '[')
    assertNotNull(changeMark)
    // IdeaVim behavior: marks stay at delete position
    // Vim/Neovim behavior: marks are updated to undo position (column 0)
    kotlin.test.assertEquals(8, changeMark.col)
  }

  @TestFor(issues = ["VIM-735"])
  @Test
  fun `test undo restores mark removed by deleting its line`() {
    doTest(
      "magg" + "d'a" + "u" + "gg'a",
      """
        a
        b
        ${c}c
      """.trimIndent(),
      """
        a
        b
        ${c}c
      """.trimIndent(),
    )
  }

  @TestFor(issues = ["VIM-735"])
  @Test
  fun `test undo restores mark removed by dd`() {
    configureByText("a\n${c}b\nc")
    typeText("ma" + "dd" + "u")

    val mark = markA()
    assertNotNull(mark)
    kotlin.test.assertEquals(1, mark.line)
  }

  @TestFor(issues = ["VIM-735"])
  @Test
  fun `test undo restores mark that the deletion moved`() {
    configureByText("a\nb\nc\n${c}")
    typeText("magg" + "d'a" + "u")

    val mark = markA()
    assertNotNull(mark)
    kotlin.test.assertEquals(3, mark.line)
  }

  @TestFor(issues = ["VIM-735"])
  @Test
  fun `test undo moves mark below the deleted lines back`() {
    configureByText("a\nb\nc\n${c}d")
    typeText("ma" + "gg" + "2dd" + "u")

    val mark = markA()
    assertNotNull(mark)
    kotlin.test.assertEquals(3, mark.line)
  }

  @TestFor(issues = ["VIM-735"])
  @Test
  fun `test redo removes the restored mark again`() {
    configureByText("a\n${c}b\nc")
    typeText("ma" + "dd" + "u" + "<C-R>")

    kotlin.test.assertNull(markA())
  }

  @TestFor(issues = ["VIM-735"])
  @Test
  fun `test undo keeps mark set again after the delete`() {
    configureByText("a\nb\n${c}c\nd")
    typeText("ma" + "dd" + "gg" + "ma" + "u")

    val mark = markA()
    assertNotNull(mark)
    kotlin.test.assertEquals(0, mark.line)
  }

  @TestFor(issues = ["VIM-735"])
  @Test
  fun `test deleting the line of a global mark keeps the mark`() {
    configureByText("a\n${c}b\nc")
    typeText("mA" + "dd")

    val mark = globalMarkA()
    assertNotNull(mark)
    kotlin.test.assertEquals(1, mark.line)
  }

  @TestFor(issues = ["VIM-735"])
  @Test
  fun `test deleting the last line keeps the global mark`() {
    configureByText("a\nb\n${c}c")
    typeText("mA" + "dd")

    val mark = globalMarkA()
    assertNotNull(mark)
    kotlin.test.assertEquals(1, mark.line)
  }

  @TestFor(issues = ["VIM-735"])
  @Test
  fun `test deleting the line of a global mark keeps the bookmark`() {
    configureByText("a\n${c}b\nc")
    enterCommand("set ideamarks")
    typeText("mA" + "dd")

    val mark = globalMarkA()
    assertNotNull(mark)
    kotlin.test.assertEquals(1, mark.line)
  }

  @TestFor(issues = ["VIM-1301"])
  @Test
  fun `test visual start mark follows the selection after putting lines above it`() {
    configureByText(
      """
      ${c}first
      second

      third
      """.trimIndent(),
    )
    typeText("V}yP" + "`<")
    assertState(
      """
      first
      second

      ${c}first
      second

      third
      """.trimIndent(),
    )
  }

  @TestFor(issues = ["VIM-1919"])
  @Test
  fun `test two global marks on one line follow it when a line is opened above`() {
    configureByText("${c}one\ntwo\nthree")
    enterCommand("set ideamarks")
    typeText("mAmB" + "Onew<Esc>")

    kotlin.test.assertEquals(1, markLine('A'))
    kotlin.test.assertEquals(1, markLine('B'))
  }

  @TestFor(issues = ["VIM-1919"])
  @Test
  fun `test two global marks on one line follow it when a line is put above`() {
    configureByText("one\n${c}two\nthree")
    enterCommand("set ideamarks")
    typeText("mAmB" + "yyP")

    kotlin.test.assertEquals(2, markLine('A'))
    kotlin.test.assertEquals(2, markLine('B'))
  }

  @TestFor(issues = ["VIM-1919"])
  @Test
  fun `test local mark follows its line when a line is opened above the first line`() {
    doTest("ma" + "Onew<Esc>" + "'a", "${c}one\ntwo", "new\n${c}one\ntwo")
  }

  @TestFor(issues = ["VIM-1919"])
  @Test
  fun `test local mark stays when its line is broken at the start`() {
    doTest("ma" + "i<CR><Esc>" + "'a", "one\n${c}two", "one\n${c}\ntwo")
  }

  @TestFor(issues = ["VIM-1919"])
  @Test
  fun `test change mark stays on the line restored by undo`() {
    doTest("dd" + "u" + "G" + "'[", "one\n${c}two\nthree", "one\n${c}two\nthree")
  }

  @TestFor(issues = ["VIM-1919"])
  @Test
  fun `test local mark follows its line when a line is opened above the indented first line`() {
    configureByText("  ${c}one\ntwo")
    typeText("ma" + "Onew<Esc>")

    kotlin.test.assertEquals(1, markLine('a'))
  }

  @TestFor(issues = ["VIM-1919"])
  @Test
  fun `test local mark follows its line when a line is put below the previous one`() {
    configureByText("${c}one\ntwo\nthree")
    typeText("jmak" + "yyp")

    kotlin.test.assertEquals(2, markLine('a'))
  }

  @TestFor(issues = ["VIM-1919"])
  @Test
  fun `test local mark on empty line stays when a line is opened below it`() {
    configureByText("${c}one\n\ntwo")
    typeText("jma" + "jOnew<Esc>")

    kotlin.test.assertEquals(1, markLine('a'))
  }

  @TestFor(issues = ["VIM-1919"])
  @Test
  fun `test local mark stays when the first line is changed`() {
    configureByText("${c}one\ntwo")
    typeText("ma" + "ccnew<Esc>")

    kotlin.test.assertEquals(0, markLine('a'))
  }

  @TestFor(issues = ["VIM-1919"])
  @Test
  fun `test local mark stays when text is put characterwise at the start of its line`() {
    configureByText("${c}one\ntwo\nthree")
    typeText("lvjy" + "2G0ma" + "P")

    kotlin.test.assertEquals(1, markLine('a'))
  }

  @TestFor(issues = ["VIM-4154"])
  @Test
  fun `test insert exit mark after repeated insert`() {
    doTest("iab<Esc>j0.", "al${c}pha bravo\nsecond", "alabpha bravo\na${c}bsecond")
    assertInsertExitMark(1, 2)
  }

  @TestFor(issues = ["VIM-4154"])
  @Test
  fun `test insert exit mark after insert with count`() {
    doTest("3iab<Esc>", "al${c}pha bravo", "alababa${c}bpha bravo")
    assertInsertExitMark(0, 8)
  }

  @TestFor(issues = ["VIM-4154"])
  @Test
  fun `test insert exit mark after repeated block insert is on the first line`() {
    doTest(
      listOf("<C-V>jIxy<Esc>", "j0."),
      "al${c}pha\nsecond\nthird",
      "alxypha\n${c}xysexycond\nxythird",
    )
    assertInsertExitMark(1, 2)
  }

  @TestFor(issues = ["VIM-4154"])
  @Test
  fun `test insert exit mark after block insert with count`() {
    doTest("<C-V>j3Ixy<Esc>", "al${c}pha\nsecond", "al${c}xyxyxypha\nsexyxyxycond")
    assertInsertExitMark(0, 8)
  }

  @TestFor(issues = ["VIM-4154"])
  @Test
  fun `test insert exit mark after block append at line end with count`() {
    configureByText("al${c}pha\nsecond line")
    typeText("<C-V>j$2Axy<Esc>")
    assertState("alphaxy${c}xy\nsecond linexyxy")
    assertInsertExitMark(0, 9)
  }

  @TestFor(issues = ["VIM-4154"])
  @Test
  fun `test insert exit mark after auto indent is removed`() {
    doTest("o<Esc>", "    al${c}pha", "    alpha\n${c}")
    assertInsertExitMark(1, 0)
  }

  @TestFor(issues = ["VIM-4154"])
  @Test
  fun `test gi continues after insert with count`() {
    doTest("3iab<Esc>0gi!<Esc>", "al${c}pha bravo", "alababab${c}!pha bravo")
  }

  @TestFor(issues = ["VIM-4154"])
  @Test
  fun `test insert exit mark after replacing character with new line`() {
    doTest("r<CR>", "al${c}pha bravo", "al\n${c}ha bravo")
    assertInsertExitMark(1, 0)
  }

  @TestFor(issues = ["VIM-4154"])
  @Test
  fun `test insert exit mark is after the indent when replacing character with new line`() {
    doTest("r<CR>", "  al${c}pha bravo", "  al\n ${c} ha bravo")
    assertInsertExitMark(1, 2)
  }

  @TestFor(issues = ["VIM-4154"])
  @Test
  fun `test insert exit mark is not set by replacing character`() {
    doTest("rx", "al${c}pha bravo", "al${c}xha bravo")
    kotlin.test.assertNull(insertExitMark())
  }

  @TestFor(issues = ["VIM-4154"])
  @Test
  fun `test insert exit mark is set by ctrl-o`() {
    doTest(
      "i<C-O>v",
      "al${c}pha bravo",
      "al${s}${c}p${se}ha bravo",
      Mode.VISUAL(SelectionType.CHARACTER_WISE, Mode.INSERT),
    )
    assertInsertExitMark(0, 2)
  }

  @TestFor(issues = ["VIM-4154"])
  @Test
  fun `test insert exit mark is set by ctrl-o at line end`() {
    configureByText("al${c}pha")
    typeText("A<C-O>v")
    assertInsertExitMark(0, 5)
  }

  private fun markA() = getMark(IjVimEditor(fixture.editor).primaryCaret(), 'a')

  private fun globalMarkA() = getMark(IjVimEditor(fixture.editor).primaryCaret(), 'A')

  private fun markLine(char: Char) = getMark(IjVimEditor(fixture.editor).primaryCaret(), char)?.line

  private fun assertInsertExitMark(line: Int, column: Int) {
    val mark = insertExitMark()
    kotlin.test.assertEquals(line to column, mark?.let { it.line to it.col })
  }

  private fun insertExitMark() = getMark(IjVimEditor(fixture.editor).primaryCaret(), VimMarkService.INSERT_EXIT_MARK)
}
