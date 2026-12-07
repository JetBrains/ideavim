/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.ex

import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.IdeActions
import com.intellij.openapi.actionSystem.PlatformCoreDataKeys
import com.intellij.openapi.actionSystem.impl.SimpleDataContext
import com.intellij.openapi.application.ApplicationManager
import com.intellij.testFramework.TestActionEvent
import org.junit.jupiter.api.Test
import kotlin.test.assertTrue

class PasteFromHistoryInCommandLineTest : VimExTestCase() {
  @Test
  fun `test paste from history is enabled in search command line`() {
    typeText("/")

    val action = ActionManager.getInstance().getAction(IdeActions.ACTION_EDITOR_PASTE_FROM_HISTORY)
    ApplicationManager.getApplication().invokeAndWait {
      val context = SimpleDataContext.getSimpleContext(PlatformCoreDataKeys.CONTEXT_COMPONENT, exEntryPanel.entry)
      val event = TestActionEvent.createTestEvent(action, context)
      action.update(event)

      assertTrue(event.presentation.isEnabled)
    }
  }
}
