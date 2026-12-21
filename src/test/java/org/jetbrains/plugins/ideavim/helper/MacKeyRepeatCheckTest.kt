/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.helper

import com.intellij.openapi.application.ApplicationManager
import com.maddyhome.idea.vim.IjVimPluginActivator
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals

@TestWithoutNeovim(reason = SkipNeovimReason.IDEAVIM_API_USED)
class MacKeyRepeatCheckTest : VimTestCase() {
  @Test
  fun `system key repeat setting is not read on the EDT`() {
    var readOnEdt: Boolean? = null
    val readSystemSetting = {
      readOnEdt = ApplicationManager.getApplication().isDispatchThread
      true
    }

    lateinit var check: Future<*>
    ApplicationManager.getApplication().invokeAndWait {
      check = IjVimPluginActivator().checkMacKeyRepeat(readSystemSetting)
    }
    check.get(10, TimeUnit.SECONDS)

    assertEquals(false, readOnEdt)
  }
}
