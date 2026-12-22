/*
 * Copyright 2003-2023 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.change.insert

import com.intellij.idea.TestFor
import com.intellij.openapi.actionSystem.IdeActions
import com.intellij.openapi.ide.CopyPasteManager
import com.maddyhome.idea.vim.state.mode.Mode
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test
import java.awt.datatransfer.StringSelection

class InsertBeforeCursorActionTest : VimTestCase() {
  @Test
  fun `test check caret shape`() {
    doTest("i", "123", "123", Mode.INSERT)
    assertCaretsVisualAttributes()
  }

  @TestFor(issues = ["VIM-1515"])
  @Test
  fun `test caret moves in normal mode and inserts in insert mode`() {
    doTest("^i^", "    alpha ${c}bravo", "    ^${c}alpha bravo", Mode.INSERT)
  }

  @TestFor(issues = ["VIM-1603"])
  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `test insert mode after IDE paste in normal mode`() {
    configureByText("alpha ${c}bravo")
    CopyPasteManager.getInstance().setContents(StringSelection("pasted "))
    fixture.performEditorAction(IdeActions.ACTION_PASTE)
    assertMode(Mode.NORMAL())
    typeText("iX")
    assertState("alpha pasted X${c}bravo")
    assertMode(Mode.INSERT)
  }
}
