/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.ex.implementation.commands

import com.intellij.openapi.application.ApplicationManager
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimSplitWindowTestCase
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

@TestWithoutNeovim(
  reason = SkipNeovimReason.SEE_DESCRIPTION,
  description = "Needs several IDE splits, which the Neovim comparison does not drive",
)
class ExitCommandSplitsTest : VimSplitWindowTestCase() {
  @Test
  fun `test qa closes all splits`() {
    val first = configureByText("lorem ipsum")
    val second = openSplitWindow(first)
    selectWindow(second)
    val third = openSplitWindow(second)
    selectWindow(third)
    val fourth = openSplitWindow(third)
    selectWindow(fourth)

    enterCommand("qa")

    ApplicationManager.getApplication().invokeAndWait {
      assertEquals(0, fileEditorManager.openFiles.size)
      assertEquals(0, fileEditorManager.windows.sumOf { it.allComposites.size })
    }
  }
}
