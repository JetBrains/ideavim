/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action

import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.AnActionWrapper
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.CustomShortcutSet
import com.intellij.openapi.actionSystem.KeyboardShortcut
import com.intellij.openapi.actionSystem.impl.SimpleDataContext
import com.intellij.openapi.application.ApplicationManager
import com.maddyhome.idea.vim.action.VimShortcutKeyAction
import com.maddyhome.idea.vim.key.VimActionsPromoter
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import javax.swing.KeyStroke

@TestWithoutNeovim(reason = SkipNeovimReason.NOT_VIM_TESTING)
class VimActionsPromoterTest : VimTestCase() {
  @Test
  fun `test vim action wins over two-stroke IDE shortcut with the same first keystroke`() {
    configureByText("${c}foo")

    val debugUnitTests = object : AnAction() {
      override fun actionPerformed(e: AnActionEvent) {}
    }
    debugUnitTests.shortcutSet = CustomShortcutSet(
      KeyboardShortcut(KeyStroke.getKeyStroke("ctrl U"), KeyStroke.getKeyStroke("ctrl D")),
    )
    val vimWrapper = AnActionWrapper(VimShortcutKeyAction())

    val context = SimpleDataContext.builder().add(CommonDataKeys.EDITOR, fixture.editor).build()
    var promoted: List<AnAction>? = null
    ApplicationManager.getApplication().invokeAndWait {
      promoted = VimActionsPromoter().promote(listOf(debugUnitTests, vimWrapper), context)
    }

    assertEquals(listOf(vimWrapper), promoted)
  }

  @Test
  fun `test vim action wins over IDE action on Ctrl+H used by a window mapping`() {
    configureByText("${c}foo")
    enterCommand("nnoremap <C-h> <C-w>h")

    val findInPath = object : AnAction() {
      override fun actionPerformed(e: AnActionEvent) {}
    }
    findInPath.shortcutSet = CustomShortcutSet(KeyboardShortcut(KeyStroke.getKeyStroke("ctrl H"), null))
    val vimWrapper = AnActionWrapper(VimShortcutKeyAction())

    val context = SimpleDataContext.builder().add(CommonDataKeys.EDITOR, fixture.editor).build()
    var promoted: List<AnAction>? = null
    ApplicationManager.getApplication().invokeAndWait {
      promoted = VimActionsPromoter().promote(listOf(findInPath, vimWrapper), context)
    }

    assertEquals(listOf(vimWrapper), promoted)
  }
}
