/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.motion.visual

import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.vfs.WritingAccessProvider
import com.maddyhome.idea.vim.state.mode.Mode
import com.maddyhome.idea.vim.state.mode.SelectionType
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class VisualModeReadOnlyFileTest : VimTestCase() {
  private var writeRequests = 0

  private fun countWriteRequests() {
    val provider = object : WritingAccessProvider() {
      override fun requestWriting(files: Collection<VirtualFile>): Collection<VirtualFile> {
        writeRequests++
        return emptyList()
      }
    }
    WritingAccessProvider.EP.getPoint(fixture.project).registerExtension(provider, fixture.testRootDisposable)
  }

  @Test
  fun `test change command requests write access`() {
    configureByText("12${c}3")
    countWriteRequests()

    typeText("x")

    assertEquals(1, writeRequests)
  }

  @Test
  fun `test entering and leaving linewise visual mode does not request write access`() {
    configureByText("12${c}3")
    countWriteRequests()

    typeText("V")
    assertMode(Mode.VISUAL(SelectionType.LINE_WISE))
    typeText("<Esc>")

    assertEquals(0, writeRequests)
  }

  @Test
  fun `test entering and leaving characterwise visual mode does not request write access`() {
    configureByText("12${c}3")
    countWriteRequests()

    typeText("v")
    assertMode(Mode.VISUAL(SelectionType.CHARACTER_WISE))
    typeText("<Esc>")

    assertEquals(0, writeRequests)
  }

  @Test
  fun `test entering and leaving blockwise visual mode does not request write access`() {
    configureByText("12${c}3")
    countWriteRequests()

    typeText("<C-V>")
    assertMode(Mode.VISUAL(SelectionType.BLOCK_WISE))
    typeText("<Esc>")

    assertEquals(0, writeRequests)
  }

  @Test
  fun `test yanking a visual selection does not request write access`() {
    configureByText("${c}123\n456")
    countWriteRequests()

    typeText("Vjy")

    assertEquals(0, writeRequests)
  }
}
