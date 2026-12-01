/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action

import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.keymap.ex.KeymapManagerEx
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class VimPluginToggleActionTest : VimTestCase() {

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `VimPluginToggle has no default shortcut so IdeaVim can't be switched off by accident`() {
    assertNotNull(ActionManager.getInstance().getAction("VimPluginToggle"))
    for (keymap in KeymapManagerEx.getInstanceEx().allKeymaps) {
      val shortcuts = keymap.getShortcuts("VimPluginToggle")
      assertTrue(shortcuts.isEmpty(), "${keymap.name} binds VimPluginToggle to ${shortcuts.toList()}")
    }
  }
}
