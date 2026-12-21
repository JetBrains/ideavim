/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.ex.implementation.commands

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.vfs.VirtualFile
import com.maddyhome.idea.vim.VimPlugin
import org.jetbrains.plugins.ideavim.VimSplitWindowTestCase
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class SplitDirectoryTest : VimSplitWindowTestCase() {
  @Test
  fun `test vsplit with a directory does not open an empty split`() {
    configureByText("lorem ipsum")
    val directory = createDirectory("src")

    enterCommand("vsplit ${directory.path}")

    assertEquals(1, fileEditorManager.windows.size)
    assertEquals("\"${directory.path}\" is a directory", VimPlugin.getMessage())
  }

  @Test
  fun `test split with a directory does not open an empty split`() {
    configureByText("lorem ipsum")
    val directory = createDirectory("src")

    enterCommand("split ${directory.path}")

    assertEquals(1, fileEditorManager.windows.size)
    assertEquals("\"${directory.path}\" is a directory", VimPlugin.getMessage())
  }

  @Test
  fun `test vsplit with a trailing backslash does not open an empty split`() {
    configureByText("lorem ipsum")

    enterCommand("vs\\")

    assertEquals(1, fileEditorManager.windows.size)
    assertEquals("\"\\\" is a directory", VimPlugin.getMessage())
  }

  @Test
  fun `test split with a trailing backslash does not open an empty split`() {
    configureByText("lorem ipsum")

    enterCommand("sp\\")

    assertEquals(1, fileEditorManager.windows.size)
    assertEquals("\"\\\" is a directory", VimPlugin.getMessage())
  }

  private fun createDirectory(name: String): VirtualFile {
    var directory: VirtualFile? = null
    ApplicationManager.getApplication().invokeAndWait {
      directory = fixture.tempDirFixture.findOrCreateDir(name)
    }
    return directory!!
  }
}
