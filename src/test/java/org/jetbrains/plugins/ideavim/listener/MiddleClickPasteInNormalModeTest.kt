/*
 * Copyright 2003-2027 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.listener

import com.intellij.openapi.actionSystem.DataContext
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.editor.Caret
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.EditorModificationUtil
import com.intellij.openapi.editor.VisualPosition
import com.intellij.openapi.editor.actionSystem.EditorActionHandler
import com.intellij.openapi.editor.impl.EditorImpl
import com.intellij.testFramework.fixtures.EditorMouseFixture
import com.maddyhome.idea.vim.listener.VimPasteFromX11Handler
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/**
 * The platform handler is replaced, because it reads the system selection, which isn't available in headless tests.
 * Separate from [MiddleClickPasteTest], which runs only on X11.
 */
@TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
class MiddleClickPasteInNormalModeTest : VimTestCase() {
  private val handler = VimPasteFromX11Handler(object : EditorActionHandler() {
    override fun doExecute(editor: Editor, caret: Caret?, dataContext: DataContext?) {
      WriteCommandAction.runWriteCommandAction(editor.project) {
        EditorModificationUtil.insertStringAtCaret(editor, "ab")
      }
    }
  })

  @Test
  fun `middle click past line end pastes after last character`() {
    configureByText("${c}ab\ncd\nef")
    middleClickAt(1, 6)
    paste()
    assertText("ab\ncdab\nef")
  }

  @Test
  fun `middle click on last character pastes before it`() {
    configureByText("${c}ab\ncd\nef")
    middleClickAt(1, 1)
    paste()
    assertText("ab\ncabd\nef")
  }

  @Test
  fun `middle click on empty line pastes into it`() {
    configureByText("${c}ab\n\nef")
    middleClickAt(1, 6)
    paste()
    assertText("ab\nab\nef")
  }

  @Test
  fun `paste without middle click ignores earlier left click past line end`() {
    configureByText("${c}ab\ncd\nef")
    leftClickAt(1, 6)
    paste()
    assertText("ab\ncabd\nef")
  }

  @Test
  fun `middle click without paste does not affect paste after caret moved`() {
    configureByText("${c}ab\ncd\nef")
    middleClickAt(1, 6)
    typeText("gg0")
    paste()
    assertText("abab\ncd\nef")
  }

  private fun middleClickAt(line: Int, column: Int) = click(mouse().middle(), line, column)

  private fun leftClickAt(line: Int, column: Int) = click(mouse(), line, column)

  private fun mouse() = EditorMouseFixture(fixture.editor as EditorImpl)

  private fun click(mouse: EditorMouseFixture, line: Int, column: Int) {
    ApplicationManager.getApplication().invokeAndWait {
      // A click exactly on the boundary between two columns goes to the previous one
      val point = fixture.editor.visualPositionToXY(VisualPosition(line, column))
      mouse.clickAtXY(point.x + 1, point.y + 1)
    }
  }

  private fun paste() = ApplicationManager.getApplication().invokeAndWait {
    handler.execute(fixture.editor, null, DataContext.EMPTY_CONTEXT)
  }

  private fun assertText(expected: String) = assertEquals(expected, fixture.editor.document.text)
}
