/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.motion.mark

import com.intellij.idea.TestFor
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.fileEditor.TextEditor
import com.intellij.openapi.vfs.VirtualFile
import com.maddyhome.idea.vim.api.addJump
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.newapi.vim
import org.jetbrains.plugins.ideavim.VimSplitWindowTestCase
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class MotionJumpActionTest : VimSplitWindowTestCase() {
  private val text = """
    |line 1
    |line 2
    |line 3
    |line 4
    |line 5
  """.trimMargin()

  @Test
  fun `test control-O follows a line after inserting above it`() {
    configureByText(text)
    typeText("4G", "gg", "Oimport sys<Esc>", "<C-O>")

    assertState("import sys\n" + text.replace("line 4", "${c}line 4"))
  }

  @TestFor(issues = ["VIM-1919"])
  @Test
  fun `test control-O returns to the start of a line broken by enter`() {
    configureByText(text)
    typeText("4G", "gg", "4Gi<CR><Esc>", "gg", "<C-O>", "<C-O>")

    assertState(text.replace("line 4", "${c}\nline 4"))
  }

  @TestFor(issues = ["VIM-1919"])
  @Test
  fun `test control-O follows a line after putting a line right above it`() {
    configureByText(text)
    typeText("4G", "gg", "yy3Gp", "gg", "<C-O>", "<C-O>")

    assertState(text.replace("line 4", "line 1\n${c}line 4"))
  }

  @TestFor(issues = ["VIM-1919"])
  @Test
  fun `test control-O follows a line after undoing a deletion right above it`() {
    configureByText(text)
    typeText("4G", "3G", "dd", "u", "gg", "<C-O>", "<C-O>")

    assertState(text.replace("line 4", "${c}line 4"))
  }

  @Test
  fun `test control-O follows a line after deleting above it`() {
    configureByText(text)
    typeText("4G", "gg", "2dd", "<C-O>")

    assertState(text.substringAfter("line 2\n").replace("line 4", "${c}line 4"))
  }

  @Test
  fun `test control-O skips jumps brought to the same line by a deletion`() {
    configureByText(text)
    typeText("5G", "4G", "3G", "gg", "j", "2dd", "k", "<C-O>", "<C-O>")

    assertState("line 1\nline 4\n${c}line 5")
  }

  @Test
  fun `test control-O keeps the first line of a multiline replacement`() {
    val editor = configureByText(text)
    typeText("2G", "gg")
    ApplicationManager.getApplication().invokeAndWait {
      WriteCommandAction.runWriteCommandAction(fixture.project) {
        editor.document.replaceString(text.indexOf("line 2"), text.indexOf("line 4"), "TWO\nextra\nTHREE\n")
      }
    }

    typeText("<C-O>")

    assertState("line 1\n${c}TWO\nextra\nTHREE\nline 4\nline 5")
  }

  @Test
  fun `test control-O does not stay where the caret already is`() {
    configureByText(text)
    typeText("4G")
    // The IDE records the place of the caret too, e.g. when the focus comes back from a tool window
    recordJumpAtCaret()

    typeText("<C-O>")

    assertState(text.replace("line 1", "${c}line 1"))
  }

  @Test
  fun `test control-I comes back to the place control-O left, when the IDE recorded it too`() {
    configureByText(text)
    typeText("4G")
    recordJumpAtCaret()

    typeText("<C-O>", "<C-I>")

    assertState(text.replace("line 4", "${c}line 4"))
  }

  @Test
  fun `test the place control-O left is in the jump list once`() {
    configureByText(text)
    typeText("4G")
    recordJumpAtCaret()

    typeText("<C-O>")

    assertCommandOutput(
      "jumps",
      """ jump line  col file/text
        |>  0     1    0 line 1
        |   1     4    0 line 4
      """.trimMargin(),
    )
  }

  @Test
  fun `test control-O to another file is not an error`() {
    val main = configureByText(text)
    enterCommand("set noideaunifyjumps")
    typeText("4G")
    recordJumpAtCaret()
    val other = openNewBufferWindow("Other.txt", "other text")
    selectWindow(other)

    typeText("<C-O>")

    var selected: VirtualFile? = null
    ApplicationManager.getApplication().invokeAndWait { selected = fileEditorManager.selectedEditor?.file }
    assertEquals(main.virtualFile, selected, "<C-O> should go to the other file")
    assertPluginError(false)
  }

  @Test
  fun `test control-O reopens a file whose editor was closed`() {
    val main = configureByText(text)
    enterCommand("set noideaunifyjumps")
    typeText("4G")
    recordJumpAtCaret()
    val mainFile = main.virtualFile
    val other = openNewBufferWindow("Other.txt", "other text")
    closeWindow(main)
    selectWindow(other)

    typeText("<C-O>")

    var selected: Editor? = null
    ApplicationManager.getApplication().invokeAndWait {
      selected = (fileEditorManager.selectedEditor as? TextEditor)?.editor
    }
    assertEquals(mainFile, selected?.virtualFile, "<C-O> should reopen the closed file")
    assertEquals(false, selected?.isDisposed)
    assertEquals(3, selected?.caretModel?.logicalPosition?.line)
    assertPluginError(false)
  }

  private fun recordJumpAtCaret() {
    ApplicationManager.getApplication().invokeAndWait {
      injector.jumpService.addJump(fixture.editor.vim, reset = true)
    }
  }
}
