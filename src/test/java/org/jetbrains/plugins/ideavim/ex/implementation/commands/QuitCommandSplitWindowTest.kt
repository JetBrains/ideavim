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
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimSplitWindowTestCase
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

@TestWithoutNeovim(
  reason = SkipNeovimReason.SEE_DESCRIPTION,
  description = "These tests need more than one window. Neovim testing drives a single editor.",
)
class QuitCommandSplitWindowTest : VimSplitWindowTestCase() {
  @Test
  fun `test quit closes only the current split with a different file`() {
    var firstEditor: Editor? = null
    ApplicationManager.getApplication().invokeAndWait {
      firstEditor = configureByText("first file")
    }
    val secondFile = fixture.createFile("second.txt", "second file")
    val secondEditor = openSplitWindow(firstEditor!!, secondFile)
    selectWindow(secondEditor)

    enterCommand("quit")

    assertEquals(1, fileEditorManager.windows.size)
    assertEquals(listOf(firstEditor!!.virtualFile), fileEditorManager.openFiles.toList())
  }
}
