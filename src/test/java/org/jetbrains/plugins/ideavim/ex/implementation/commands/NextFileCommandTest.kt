/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.ex.implementation.commands

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.fileEditor.TextEditor
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.vimscript.model.commands.NextFileCommand
import org.jetbrains.plugins.ideavim.VimSplitWindowTestCase
import org.junit.jupiter.api.Test
import kotlin.test.assertSame
import kotlin.test.assertTrue

class NextFileCommandTest : VimSplitWindowTestCase() {
  @Test
  fun `command parsing`() {
    val command = injector.vimscriptParser.parseCommand("next")
    assertTrue(command is NextFileCommand)
  }

  @Test
  fun `test next cycles through the tabs of the current split`() {
    val foo = configureByText("foo")
    val bar = openNewBufferWindow("bar.txt")
    openSplitWindow(bar)
    selectWindow(bar)

    enterCommand("next")

    assertSelected(foo)
  }

  @Test
  fun `test next does nothing in a split with a single tab`() {
    configureByText("foo")
    val bar = openNewBufferWindow("bar.txt")
    val splitWindow = openSplitWindow(bar)
    selectWindow(splitWindow)

    enterCommand("next")

    assertSelected(splitWindow)
  }

  private fun assertSelected(editor: Editor) {
    ApplicationManager.getApplication().invokeAndWait {
      val selectedEditor = fileEditorManager.currentWindow?.selectedComposite?.selectedEditor as? TextEditor
      assertSame(editor, selectedEditor?.editor)
    }
  }
}
