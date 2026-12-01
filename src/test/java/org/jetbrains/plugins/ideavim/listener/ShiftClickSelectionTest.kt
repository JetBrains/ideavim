/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.listener

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.editor.VisualPosition
import com.intellij.openapi.editor.ex.util.EditorUtil
import com.intellij.openapi.editor.impl.EditorImpl
import com.intellij.testFramework.fixtures.EditorMouseFixture
import com.maddyhome.idea.vim.api.VimCaret
import com.maddyhome.idea.vim.newapi.vim
import com.maddyhome.idea.vim.state.mode.Mode
import com.maddyhome.idea.vim.state.mode.SelectionType
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.jetbrains.plugins.ideavim.waitUntilSelectionUpdated
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

@TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
class ShiftClickSelectionTest : VimTestCase() {
  private companion object {
    val LINES = listOf("alpha bravo charlie delta echo", "second line of text here", "third line foxtrot golf")
    val TEXT = LINES.joinToString("\n")

    fun offset(line: Int, column: Int) = LINES.take(line).sumOf { it.length + 1 } + column
    fun offsetOf(word: String) = TEXT.indexOf(word)
    fun endOf(word: String) = offsetOf(word) + word.length - 1
  }

  @Test
  fun `shift-click after a backward selection keeps its start`() {
    configureWithShiftClick()
    typeText("3wvbb")

    shiftClickAt(2, 4)

    assertMode(Mode.VISUAL(SelectionType.CHARACTER_WISE))
    assertVisualArea(anchor = offsetOf("bravo"), caret = offset(2, 4))
  }

  @Test
  fun `shift-click after a forward selection keeps its start`() {
    configureWithShiftClick()
    typeText("wve")

    shiftClickAt(2, 4)

    assertMode(Mode.VISUAL(SelectionType.CHARACTER_WISE))
    assertVisualArea(anchor = offsetOf("bravo"), caret = offset(2, 4))
  }

  @Test
  fun `shift-click before a forward selection keeps its end`() {
    configureWithShiftClick()
    typeText("wvee")

    shiftClickAt(0, 0)

    assertMode(Mode.VISUAL(SelectionType.CHARACTER_WISE))
    assertVisualArea(anchor = endOf("charlie"), caret = 0)
  }

  @Test
  fun `shift-click before a backward selection keeps its end`() {
    configureWithShiftClick()
    typeText("3wvb")

    shiftClickAt(0, 0)

    assertMode(Mode.VISUAL(SelectionType.CHARACTER_WISE))
    assertVisualArea(anchor = offsetOf("delta"), caret = 0)
  }

  @Test
  fun `shift-click inside a selection on one line moves the closer end`() {
    configureWithShiftClick()
    typeText("vee")

    shiftClickAt(0, 8)

    assertMode(Mode.VISUAL(SelectionType.CHARACTER_WISE))
    assertVisualArea(anchor = 0, caret = offset(0, 8))
  }

  @Test
  fun `shift-click inside a multiline selection moves the end on the closer line`() {
    configureWithShiftClick()
    typeText("wvjjw")

    shiftClickAt(0, 20)

    assertMode(Mode.VISUAL(SelectionType.CHARACTER_WISE))
    assertVisualArea(anchor = offsetOf("foxtrot"), caret = offset(0, 20))
  }

  @Test
  fun `shift-click in Visual line mode keeps the start position`() {
    configureWithShiftClick()
    typeText("wV")

    shiftClickAt(2, 4)

    assertMode(Mode.VISUAL(SelectionType.LINE_WISE))
    assertVisualArea(anchor = offsetOf("bravo"), caret = offset(2, 4))
  }

  @Test
  fun `drag backward then shift-click after it keeps the start of the drag selection`() {
    configureWithShiftClick()
    drag(fromColumn = 20, toColumn = 6)
    val dragStart = vimCaret { it.offset }

    shiftClickAt(2, 4)

    assertMode(Mode.VISUAL(SelectionType.CHARACTER_WISE))
    assertVisualArea(anchor = dragStart, caret = offset(2, 4))
  }

  @Test
  fun `drag forward then shift-click before it keeps the end of the drag selection`() {
    configureWithShiftClick()
    drag(fromColumn = 6, toColumn = 20)
    val dragEnd = vimCaret { it.offset }

    shiftClickAt(0, 0)

    assertMode(Mode.VISUAL(SelectionType.CHARACTER_WISE))
    assertVisualArea(anchor = dragEnd, caret = 0)
  }

  @Test
  fun `shift-drag after a forward selection keeps its start`() {
    configureWithShiftClick()
    typeText("wve")

    ApplicationManager.getApplication().invokeAndWait {
      val start = middleOfCell(2, 4)
      val end = middleOfCell(2, 12)
      EditorMouseFixture(fixture.editor as EditorImpl).shift()
        .pressAtXY(start.first, start.second)
        .dragToXY(end.first, end.second)
        .release()
        .noModifiers()
    }
    waitUntilSelectionUpdated(fixture.editor)

    assertEquals(offsetOf("bravo"), vimCaret { it.vimSelectionStart })
  }

  @Test
  fun `without ideashiftclick shift-click keeps the IDE behaviour`() {
    configureByText(TEXT)
    drag(fromColumn = 20, toColumn = 6)
    val dragStart = vimCaret { it.offset }

    shiftClickAt(2, 4)

    assertNotEquals(dragStart, vimCaret { it.vimSelectionStart })
  }

  @Test
  fun `shift-click in Normal mode keeps the selection from the caret`() {
    configureByText(TEXT)
    typeText("w")

    shiftClickAt(2, 4)

    assertMode(Mode.VISUAL(SelectionType.CHARACTER_WISE))
    assertVisualArea(anchor = offsetOf("bravo"), caret = offset(2, 3))
    assertSelection(TEXT.substring(offsetOf("bravo"), offset(2, 4)))
  }

  private fun configureWithShiftClick() {
    configureByText(TEXT)
    enterCommand("set ideashiftclick")
  }

  private fun drag(fromColumn: Int, toColumn: Int) {
    ApplicationManager.getApplication().invokeAndWait {
      // A drag has to send more than one event to select what it covers, see MouseDragSelectionTest
      EditorMouseFixture(fixture.editor as EditorImpl)
        .pressAt(0, fromColumn)
        .dragTo(0, (fromColumn + toColumn) / 2)
        .dragTo(0, toColumn)
        .release()
    }
    waitUntilSelectionUpdated(fixture.editor)
  }

  /**
   * Clicking the left edge of a cell would put a block caret on the previous character
   */
  private fun shiftClickAt(line: Int, column: Int) {
    ApplicationManager.getApplication().invokeAndWait {
      val (x, y) = middleOfCell(line, column)
      EditorMouseFixture(fixture.editor as EditorImpl).shift().clickAtXY(x, y).noModifiers()
    }
    waitUntilSelectionUpdated(fixture.editor)
  }

  private fun middleOfCell(line: Int, column: Int): Pair<Int, Int> {
    val editor = fixture.editor as EditorImpl
    val cell = editor.visualPositionToXY(VisualPosition(line, column))
    return cell.x + EditorUtil.getPlainSpaceWidth(editor) / 2 to cell.y
  }

  private fun assertVisualArea(anchor: Int, caret: Int) {
    assertEquals(anchor to caret, vimCaret { it.vimSelectionStart to it.offset })
  }

  private fun <T> vimCaret(read: (VimCaret) -> T): T {
    var result: T? = null
    ApplicationManager.getApplication().invokeAndWait {
      result = read(fixture.editor.vim.primaryCaret())
    }
    @Suppress("UNCHECKED_CAST")
    return result as T
  }
}
