/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.change

import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.vfs.WritingAccessProvider
import com.maddyhome.idea.vim.state.mode.Mode
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test

class ChangeInDeniedWriteAccessFileTest : VimTestCase() {
  private fun denyWriting() {
    val provider = object : WritingAccessProvider() {
      override fun requestWriting(files: Collection<VirtualFile>): Collection<VirtualFile> = files
    }
    WritingAccessProvider.EP.getPoint(fixture.project).registerExtension(provider, fixture.testRootDisposable)
  }

  @Test
  fun `test delete to end of line does not change a file with denied write access`() {
    val text = "one t${c}wo three\nfour\n"
    configureByText(text)
    denyWriting()

    typeText("D")

    assertState(text)
  }

  @Test
  fun `test delete to end of file does not change a file with denied write access`() {
    val text = "one t${c}wo three\nfour\n"
    configureByText(text)
    denyWriting()

    typeText("dG")

    assertState(text)
  }

  @Test
  fun `test change word does not change a file with denied write access`() {
    val text = "one t${c}wo three\nfour\n"
    configureByText(text)
    denyWriting()

    typeText("cw")

    assertState(text)
    assertMode(Mode.NORMAL())
  }
}
