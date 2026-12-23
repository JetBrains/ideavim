/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.ui

import com.intellij.openapi.application.ApplicationManager
import com.maddyhome.idea.vim.ui.OutputPanel
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull

@TestWithoutNeovim(reason = SkipNeovimReason.IDEAVIM_API_USED)
class OutputPanelThemeTest : VimTestCase() {
  @Test
  fun `theme change does not reposition a closed output panel`() {
    configureByText("text")
    enterCommand("set all")
    ApplicationManager.getApplication().invokeAndWait {
      val panel = assertNotNull(OutputPanel.tryGetInstance(fixture.editor))
      panel.close()
      assertFalse(panel.active)
      val bounds = panel.bounds
      panel.updateUI()
      assertEquals(bounds, panel.bounds)
    }
  }
}
