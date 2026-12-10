/*
 * Copyright 2003-2023 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */
package org.jetbrains.plugins.ideavim.action

import com.intellij.idea.TestFor
import com.intellij.testFramework.LoggedErrorProcessor
import com.maddyhome.idea.vim.KeyHandler
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.api.keys
import com.maddyhome.idea.vim.command.MappingMode
import com.maddyhome.idea.vim.newapi.vim
import com.maddyhome.idea.vim.state.mode.Mode
import org.jetbrains.plugins.ideavim.ExceptionHandler
import org.jetbrains.plugins.ideavim.OnlyThrowLoggedErrorProcessor
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.jetbrains.plugins.ideavim.exceptionMappingOwner
import org.jetbrains.plugins.ideavim.rangeOf
import org.jetbrains.plugins.ideavim.waitAndAssert
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * @author vlan
 */
class MacroActionTest : VimTestCase() {

  @AfterEach
  fun tearDown() {
    injector.keyGroup.removeKeyMapping(exceptionMappingOwner)
  }

  // |q|
  @Test
  fun testRecordMacro() {
    typeTextInFile(injector.parser.parseKeys("qa" + "3l" + "q"), "on<caret>e two three\n")
    kotlin.test.assertFalse(injector.registerGroup.isRecording)
    assertRegister('a', "3l")
  }

  @Test
  fun testRecordMacroDoesNotExpandMap() {
    configureByText("")
    enterCommand("imap pp hello")
    typeText(injector.parser.parseKeys("qa" + "i" + "pp<Esc>" + "q"))
    assertRegister('a', "ipp^[")
  }

  @Test
  @TestWithoutNeovim(reason = SkipNeovimReason.ACTION_COMMAND)
  fun testMacroWithIdeAction() {
    configureByText(
      """One
      |Two
      |Three
      |Four""".trimMargin()
    )
    enterCommand("map j <Action>(EditorDown)")
    typeText(injector.parser.parseKeys("qa" + "j" + "q"))
    typeText(injector.parser.parseKeys("@a"))
    assertState(
      """One
      |Two
      |${c}Three
      |Four""".trimMargin()
    )
  }

  @Test
  fun testRecordMacroWithDigraph() {
    typeTextInFile(injector.parser.parseKeys("qa" + "i" + "<C-K>OK<Esc>" + "q"), "")
    val vimEditor = fixture.editor.vim
    val context = injector.executionContextManager.getEditorExecutionContext(vimEditor)
    val registerService = injector.registerGroup
    val register = registerService.getRegister(vimEditor, context, 'a')
    assertNotNull<Any>(register)
    assertRegister('a', "i^KOK^[")
  }

  @Test
  fun `test macro with search`() {
    val content = """
            Lorem Ipsum

            ${c}Lorem ipsum dolor sit amet,
            consectetur adipiscing elit
            Sed in orci mauris.
            Cras id tellus in ex imperdiet egestas.
    """.trimIndent()
    configureByText(content)
    typeText(injector.parser.parseKeys("qa" + "/consectetur<CR>" + "q" + "gg" + "@a"))

    val startOffset = content.rangeOf("consectetur").startOffset

    waitAndAssert {
      startOffset == fixture.editor.caretModel.offset
    }
  }

  @Test
  fun `test macro with command`() {
    val content = """
            Lorem Ipsum

            ${c}Lorem ipsum dolor sit amet,
            consectetur adipiscing elit
            Sed in orci mauris.
            Cras id tellus in ex imperdiet egestas.
    """.trimIndent()
    configureByText(content)
    typeText(injector.parser.parseKeys("qa" + ":map x y<CR>" + "q"))

    val vimEditor = fixture.editor.vim
    val context = injector.executionContextManager.getEditorExecutionContext(vimEditor)
    val registerService = injector.registerGroup
    val register = registerService.getRegister(vimEditor, context, 'a')
    val registerSize = register!!.keys.size
    assertEquals(9, registerSize)
  }

  @Test
  fun `test last command`() {
    val content = "${c}0\n1\n2\n3\n"
    configureByText(content)
    typeText(injector.parser.parseKeys(":d<CR>" + "@:"))
    assertState("2\n3\n")
  }

  @Test
  fun `test last command with count`() {
    val content = "${c}0\n1\n2\n3\n4\n5\n"
    configureByText(content)
    typeText(injector.parser.parseKeys(":d<CR>" + "4@:"))
    assertState("5\n")
  }

  @Test
  fun `test last command as last macro with count`() {
    val content = "${c}0\n1\n2\n3\n4\n5\n"
    configureByText(content)
    typeText(injector.parser.parseKeys(":d<CR>" + "@:" + "3@@"))
    assertState("5\n")
  }

  @Test
  fun `test last command as last macro multiple times`() {
    val content = "${c}0\n1\n2\n3\n4\n5\n"
    configureByText(content)
    typeText(injector.parser.parseKeys(":d<CR>" + "@:" + "@@" + "@@"))
    assertState("4\n5\n")
  }

  @Test
  fun `test macro with macro`() {
    val content = """
            Lorem Ipsum

            ${c}Lorem ipsum dolor sit amet,
            consectetur adipiscing elit
            Sed in orci mauris.
            Cras id tellus in ex imperdiet egestas.
    """.trimIndent()
    configureByText(content)
    typeText(
      injector.parser.parseKeys(
        "qa" + "l" + "q" +
          "qb" + "6@a" + "q" +
          "^" + "3@b"
      )
    )

    assertRegister('b', "6@a")
    assertState(
      """
            Lorem Ipsum

            Lorem ipsum dolor ${c}sit amet,
            consectetur adipiscing elit
            Sed in orci mauris.
            Cras id tellus in ex imperdiet egestas.
    """.trimIndent()
    )
  }

  @Test
  fun `test macro with macro with macro`() {
    val content = """
            Lorem Ipsum

            ${c}Lorem ipsum dolor sit amet,
            consectetur adipiscing elit
            Sed in orci mauris.
            Cras id tellus in ex imperdiet egestas.
    """.trimIndent()
    configureByText(content)
    typeText(
      injector.parser.parseKeys(
        "qa" + "l" + "q" +
          "qb" + "3@a" + "q" +
          "qc" + "2@b" + "q" +
          "^" + "3@c"
      )
    )

    assertRegister('b', "3@a")
    assertRegister('c', "2@b")
    assertState(
      """
            Lorem Ipsum

            Lorem ipsum dolor ${c}sit amet,
            consectetur adipiscing elit
            Sed in orci mauris.
            Cras id tellus in ex imperdiet egestas.
    """.trimIndent()
    )
  }

  @Test
  fun `test macro with count`() {
    configureByText("${c}0\n1\n2\n3\n4\n5\n")
    typeText(injector.parser.parseKeys("qajq" + "4@a"))
    assertState("0\n1\n2\n3\n4\n${c}5\n")
  }

  @TestWithoutNeovim(reason = SkipNeovimReason.DIFFERENT, "Reports differences in 'a register")
  @Test
  fun `test stop on error`() {
    val content = """
            Lorem Ipsum

            ${c}Lorem ipsum dolor sit amet,
            consectetur adipiscing elit
            Sed in orci mauris.
            Cras id tellus in ex imperdiet egestas.
    """.trimIndent()
    configureByText(content)
    typeText(injector.parser.parseKeys("qa" + "i1<esc>j" + "q" + "gg" + "10@a"))

    assertState(
      """
            1Lorem Ipsum
            1
            11Lorem ipsum dolor sit amet,
            1consectetur adipiscing elit
            1Sed in orci mauris.
            ${c}1Cras id tellus in ex imperdiet egestas.
      """.trimIndent(),
    )
  }

  @TestFor(issues = ["VIM-2929"])
  @TestWithoutNeovim(reason = SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `macro to handler with exception`() {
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

    val vimEditor = fixture.editor.vim
    val context = injector.executionContextManager.getEditorExecutionContext(vimEditor)
    injector.registerGroup.storeText(vimEditor, context, 'k', "abc")
    injector.registerGroup.storeText(vimEditor, context, 'q', "x@ky")

    val exception = assertThrows<Throwable> {
      LoggedErrorProcessor.executeWith<Throwable>(OnlyThrowLoggedErrorProcessor) {
        typeText("@q")
      }
    }
    assertEquals(ExceptionHandler.exceptionMessage, exception.cause!!.cause!!.cause!!.message)

    assertTrue(KeyHandler.getInstance().keyStack.isEmpty())
  }

  // Undo tests for macros
  @Test
  fun `test undo after simple macro execution`() {
    configureByText("${c}Hello world")
    typeText(injector.parser.parseKeys("qa" + "dw" + "q"))
    typeText(injector.parser.parseKeys("@a"))
    assertState(c)
    // Single undo should restore the state after a simple macro
    typeText("u")
    assertState("${c}world")
  }

  @Test
  fun `test undo after macro with insert mode`() {
    val initialText = "${c}test"
    configureByText(initialText)
    typeText(injector.parser.parseKeys("qa" + "A" + " added" + "<Esc>" + "q"))
    typeText(injector.parser.parseKeys("@a"))
    assertState("test added adde${c}d")
    // Verify that undo can restore the original state
    var undoCount = 0
    while (fixture.editor.document.text != "test" && undoCount < 10) {
      typeText("u")
      undoCount++
    }
    assertState("test$c")
  }

  @Test
  fun `test undo after executing macro multiple times`() {
    val initialText = "${c}one two three four"
    configureByText(initialText)
    typeText(injector.parser.parseKeys("qa" + "dw" + "q"))
    typeText(injector.parser.parseKeys("3@a"))
    assertState(c)
    // Verify that undo can restore the original state
    var undoCount = 0
    while (fixture.editor.document.text != "one two three four" && undoCount < 10) {
      typeText("u")
      undoCount++
    }
    assertState(initialText)
    // Each replayed keystroke is its own undoable change, as in Vim: 1 for the recorded `dw` plus 3 for `3@a`.
    assertTrue(undoCount == 4, "Expected 4 undos (recording + 3 macro executions), but needed $undoCount")
  }

  @Test
  fun `test undo after nested macro execution`() {
    val initialText = "${c}line1\nline2\nline3"
    configureByText(initialText)
    typeText(injector.parser.parseKeys("qa" + "dd" + "q"))
    typeText(injector.parser.parseKeys("qb" + "j@a" + "q"))
    typeText(injector.parser.parseKeys("@b"))
    assertState("${c}line2")
    // Verify that undo can restore the original state
    var undoCount = 0
    while (fixture.editor.document.text != "line1\nline2\nline3" && undoCount < 10) {
      typeText("u")
      undoCount++
    }
    assertState(initialText)
  }

  @Test
  fun `test undo macro with multiple operations`() {
    val initialText = "${c}foo bar baz"
    configureByText(initialText)
    typeText(injector.parser.parseKeys("qa" + "dw" + "A" + "!" + "<Esc>" + "q"))
    typeText(injector.parser.parseKeys("@a"))
    assertState("bar baz${c}!")
    // Verify that undo can restore the original state
    var undoCount = 0
    while (fixture.editor.document.text != "foo bar baz" && undoCount < 10) {
      typeText("u")
      undoCount++
    }
    assertState(initialText)
    // Verify that multiple undos were needed for the multiple operations in the macro
    assertTrue(undoCount > 1, "Expected multiple undos for macro with multiple operations")
  }

  @Test
  fun `test undo macro with visual mode operations`() {
    val initialText = "${c}select this text"
    configureByText(initialText)
    typeText(injector.parser.parseKeys("qa" + "viw" + "d" + "q"))
    typeText(injector.parser.parseKeys("@a"))
    assertState("${c}this text")
    // Verify that undo can restore the original state
    var undoCount = 0
    while (fixture.editor.document.text != "select this text" && undoCount < 10) {
      typeText("u")
      undoCount++
    }
    assertState(initialText)
  }

  @Test
  fun `test undo macro with change operation`() {
    val initialText = "${c}change(this)"
    configureByText(initialText)
    typeText(injector.parser.parseKeys("qa" + "ci(" + "that" + "<Esc>" + "q"))
    typeText(injector.parser.parseKeys("@a"))
    assertState("change(tha${c}t)")
    // Verify that undo can restore the original state
    var undoCount = 0
    while (fixture.editor.document.text != "change(this)" && undoCount < 10) {
      typeText("u")
      undoCount++
    }
    assertState(initialText)
  }

  @Test
  fun `test undo after repeating last macro`() {
    val initialText = "${c}word1 word2 word3"
    configureByText(initialText)
    typeText(injector.parser.parseKeys("qa" + "dw" + "q"))
    typeText(injector.parser.parseKeys("@a"))
    assertState("${c}word3")
    typeText(injector.parser.parseKeys("@@"))
    assertState(c)
    // Verify that undo can restore the original state
    var undoCount = 0
    while (fixture.editor.document.text != "word1 word2 word3" && undoCount < 10) {
      typeText("u")
      undoCount++
    }
    assertState(initialText)
    // Each macro execution should create its own undo entry
    assertTrue(undoCount == 3, "Expected 3 undos for 3 macro executions, but was $undoCount")
  }

  @Test
  fun `test undo macro with ex command`() {
    val initialText = "${c}line1\nline2\nline3"
    configureByText(initialText)
    typeText(injector.parser.parseKeys("qa" + ":d<CR>" + "q"))
    typeText(injector.parser.parseKeys("@a"))
    assertState("${c}line3")
    // Verify that undo can restore the original state
    var undoCount = 0
    while (fixture.editor.document.text != "line1\nline2\nline3" && undoCount < 10) {
      typeText("u")
      undoCount++
    }
    assertState(initialText)
  }

  @Test
  fun `test undo macro with substitute command`() {
    val initialText = "${c}hello world hello"
    configureByText(initialText)
    typeText(injector.parser.parseKeys("qa" + ":s/hello/goodbye<CR>" + "q"))
    typeText(injector.parser.parseKeys("@a"))
    assertState("${c}goodbye world goodbye")
    // Verify that undo can restore the original state
    var undoCount = 0
    while (fixture.editor.document.text != "hello world hello" && undoCount < 10) {
      typeText("u")
      undoCount++
    }
    assertState(initialText)
  }

  @Test
  fun `test multiple undo after macro`() {
    val initialText = "${c}one two three"
    configureByText(initialText)
    typeText(injector.parser.parseKeys("qa" + "dw" + "i" + "first " + "<Esc>" + "q"))
    typeText(injector.parser.parseKeys("@a"))
    assertState("firstfirst${c} two three")
    typeText(injector.parser.parseKeys("w"))
    typeText(injector.parser.parseKeys("@a"))
    assertState("firstfirst first${c} three")
    // Verify that undo can restore the original state
    var undoCount = 0
    while (fixture.editor.document.text != "one two three" && undoCount < 10) {
      typeText("u")
      undoCount++
    }
    assertState(initialText)
    // Should need multiple undos since we executed the macro twice
    assertTrue(undoCount >= 2, "Expected at least 2 undos for 2 macro executions")
  }

  @Test
  fun `test undo restores cursor position after macro`() {
    val initialText = "${c}start middle end"
    configureByText(initialText)
    typeText(injector.parser.parseKeys("qa" + "w" + "dw" + "q"))
    typeText(injector.parser.parseKeys("@a"))
    // `w` moves to the last character of the file, and `dw` there deletes it (:help word, nv_wordcmd)
    assertState("start e${c}n")
    // Verify that undo can restore both text and cursor position
    var undoCount = 0
    while (fixture.editor.document.text != "start middle end" && undoCount < 10) {
      typeText("u")
      undoCount++
    }
    assertState("start ${c}middle end")
  }

  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT)
  @Test
  fun `test recorded macro with Enter replays correctly`() {
    configureByText("${c}1\n2\n3\n4")
    // The Enter is recorded as VK_ENTER and replayed from the raw keystrokes, so the ":d" command
    // executes on each replay regardless of how the register text would serialize.
    typeText("qa", ":d<CR>", "q")
    assertState("${c}2\n3\n4")
    typeText("@a")
    assertState("${c}3\n4")
  }

  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT)
  @Test
  fun `test putting a recorded macro with Enter inserts a line break`() {
    configureByText("${c}lorem")
    // Record "iX<CR>Y<Esc>".
    typeText("qa", "iX<CR>Y<Esc>", "q")

    // Putting the macro register inserts its stored text. The Enter is stored as a line feed
    // (0x0A), since IntelliJ Documents reject a lone carriage return, so the put stays safe.
    setText("")
    typeText("\"ap")
    assertState("iX\nY" + '\u001B')
  }

  @Test
  fun `test macro from register built with CR replays as Enter`() {
    configureByText("${c}lorem")
    // `\<CR>` is a carriage return (0x0D), which replays as Enter, just like a recorded Enter does
    enterCommand("""let @q = "iX\<CR>Y\<Esc>"""")
    typeText("@q")
    assertState("X\n${c}Ylorem")
  }

  @Test
  fun `should not record y twice when followed by motion`() {
    configureByText("${c}Spider man")
    enterCommand("map ys :echo 'hi'<CR>")
    typeText("qa", "y")
    Thread.sleep(2000)
    typeText("w", "q")
    assertRegister('a', "yw")
  }

  @Test
  fun `should execute undo in macro`() {
    configureByText("${c}Spongebob Squarepants")
    typeText("qa", "dwu", "q")
    typeText("@a")
    assertState("Spongebob Squarepants")
  }

  @Test
  fun `test recording macro keeps typed tabs`() {
    configureByText("$c")
    typeText("qa", "i<Tab><Tab>aaaa<Esc>", "q")
    assertRegister('a', "i^I^Iaaaa^[")
  }

  @Test
  fun `test macro stops when searched pattern is not found`() {
    configureByText("${c}lorem ipsum dolor")
    enterCommand("""let @a = "/zzz\<CR>daw"""")
    typeText("@a")
    assertState("${c}lorem ipsum dolor")
  }

  @TestFor(issues = ["VIM-3094"])
  @Test
  fun `test macro is applied to visual selection`() {
    configureByText("${c}lorem ipsum dolor")
    enterCommand("let @a = 'U'")
    typeText("ve", "@a")
    assertState("${c}LOREM ipsum dolor")
    assertMode(Mode.NORMAL())
  }

  @TestFor(issues = ["VIM-3094"])
  @Test
  fun `test macro recorded in visual mode is applied to another visual selection`() {
    configureByText("${c}lorem ipsum dolor")
    typeText("ve", "qa", "U", "q")
    typeText("w", "ve", "@a")
    assertState("LOREM ${c}IPSUM dolor")
  }

  @TestFor(issues = ["VIM-3094"])
  @Test
  fun `test repeating last macro on visual selection`() {
    configureByText("${c}lorem ipsum dolor")
    enterCommand("let @a = 'U'")
    typeText("ve", "@a")
    typeText("w", "ve", "@@")
    assertState("LOREM ${c}IPSUM dolor")
  }

  @TestFor(issues = ["VIM-3094"])
  @Test
  fun `test repeating last command on visual selection`() {
    configureByText(
      """
        ${c}one
        two
        three
        four
      """.trimIndent()
    )
    enterCommand("s/^/-/")
    typeText("j", "Vj", "@:")
    assertState(
      """
        -one
        -two
        ${c}-three
        four
      """.trimIndent()
    )
    assertMode(Mode.NORMAL())
  }

  @TestFor(issues = ["VIM-3094"])
  @Test
  fun `test repeating last visual range command on another visual selection`() {
    configureByText(
      """
        ${c}one
        two
        three
        four
      """.trimIndent()
    )
    typeText("Vj", ":s/^/-/<CR>")
    typeText("j", "vj", "@:")
    assertState(
      """
        -one
        -two
        -three
        ${c}-four
      """.trimIndent()
    )
  }

  @TestFor(issues = ["VIM-3094"])
  @Test
  fun `test macro is applied to each line of linewise selection`() {
    configureByText(
      """
        123(hello)321
        ${c}456(world)654
        789(again)987
        456(NOT THIS)654
      """.trimIndent()
    )
    enterCommand("let @a = '0x'")
    typeText("Vj", "@a")
    assertState(
      """
        123(hello)321
        56(world)654
        ${c}89(again)987
        456(NOT THIS)654
      """.trimIndent()
    )
    assertMode(Mode.NORMAL())
  }

  @TestFor(issues = ["VIM-3094"])
  @Test
  fun `test macro replacing each line of linewise selection`() {
    configureByText(
      """
        ${c}123(hello)321
        456(world)654
        456(NOT THIS)654
      """.trimIndent()
    )
    enterCommand("let @x = 'yi(VP'")
    typeText("Vj", "@x")
    assertState(
      """
        hello
        ${c}world
        456(NOT THIS)654
      """.trimIndent()
    )
  }

  @TestFor(issues = ["VIM-3094"])
  @Test
  fun `test repeating last macro on each line of linewise selection`() {
    configureByText(
      """
        ${c}one
        two
        three
        four
      """.trimIndent()
    )
    enterCommand("let @a = '0x'")
    typeText("@a")
    typeText("j", "Vj", "@@")
    assertState(
      """
        ne
        wo
        ${c}hree
        four
      """.trimIndent()
    )
  }

  @TestFor(issues = ["VIM-3094"])
  @Test
  fun `test undo of macro applied to each line of linewise selection`() {
    configureByText(
      """
        ${c}one
        two
        three
      """.trimIndent()
    )
    enterCommand("let @a = '0x'")
    typeText("Vj", "@a")
    typeText("u")
    assertState(
      """
        ${c}one
        two
        three
      """.trimIndent()
    )
  }

  @TestFor(issues = ["VIM-3094"])
  @Test
  fun `test macro on linewise selection does not replace last command`() {
    configureByText(
      """
        ${c}one
        two
        three
      """.trimIndent()
    )
    enterCommand("let @a = '0x'")
    typeText("Vj", "@a")
    assertRegister(':', "let @a = '0x'")
  }

  @TestFor(issues = ["VIM-3094"])
  @Test
  fun `test repeating last command on visual selection does not replace last command`() {
    configureByText(
      """
        ${c}one
        two
        three
        four
        five
      """.trimIndent()
    )
    enterCommand("s/^/-/")
    typeText("j", "vj", "@:")
    typeText("jj", "@:")
    assertState(
      """
        -one
        -two
        -three
        four
        ${c}-five
      """.trimIndent()
    )
    assertRegister(':', "s/^/-/")
  }

  @TestFor(issues = ["VIM-3094"])
  @Test
  fun `test macro is applied once to each linewise selection with multiple carets`() {
    configureByText(
      """
        ${c}one
        two
        three
        ${c}four
        five
        six
      """.trimIndent()
    )
    enterCommand("let @a = 'U'")
    typeText("Vj", "@a")
    assertState(
      """
        ${c}ONE
        TWO
        three
        ${c}FOUR
        FIVE
        six
      """.trimIndent()
    )
  }
}
