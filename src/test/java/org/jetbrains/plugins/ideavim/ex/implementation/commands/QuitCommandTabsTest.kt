/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.ex.implementation.commands

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.fileEditor.FileEditorManager
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

@TestWithoutNeovim(reason = SkipNeovimReason.SEE_DESCRIPTION, description = "Neovim testing drives a single editor.")
class QuitCommandTabsTest : VimTestCase() {
  @Test
  fun `test keys work after repeatedly opening and quitting tabs`() {
    configureByText("first")
    val manager = FileEditorManager.getInstance(fixture.project)
    repeat(3) { i ->
      val file = fixture.createFile("tab$i.txt", "tab $i")
      ApplicationManager.getApplication().invokeAndWait { manager.openFile(file, true) }
      enterCommand("quit")
    }

    assertEquals(1, manager.openFiles.size)
    typeText("x")
    assertState("irst")
  }
}
