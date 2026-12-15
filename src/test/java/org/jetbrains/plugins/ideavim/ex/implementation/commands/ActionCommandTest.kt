/*
 * Copyright 2003-2023 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.ex.implementation.commands

import com.intellij.ide.macro.MacroManager
import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.impl.SimpleDataContext
import com.intellij.openapi.editor.Editor
import com.maddyhome.idea.vim.state.mode.Mode
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame

/**
 * @author Alex Plate
 */

class ActionCommandTest : VimTestCase() {
  // VIM-652 |:action|
  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun testEditorRightAction() {
    configureByText("<caret>foo\n" + "bar\n")
    enterCommand("action EditorRight")
    assertMode(Mode.NORMAL())
    assertState("f<caret>oo\n" + "bar\n")
  }

  // VIM-1578
  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun testProjectFileDirMacroIsExpandedInActionContext() {
    configureByText("<caret>foo\n")
    var expanded: String? = null
    val action = object : AnAction() {
      override fun actionPerformed(e: AnActionEvent) {
        expanded = MacroManager.getInstance().expandMacrosInString("\$ProjectFileDir\$", true, e.dataContext)
      }
    }
    val actionId = "VimTestProjectFileDirAction"
    ActionManager.getInstance().registerAction(actionId, action)
    try {
      enterCommand("action $actionId")
    } finally {
      ActionManager.getInstance().unregisterAction(actionId)
    }
    val projectContext = SimpleDataContext.getProjectContext(fixture.project)
    val expected = MacroManager.getInstance().expandMacrosInString("\$ProjectFileDir\$", true, projectContext)
    assertFalse(expected.isNullOrEmpty())
    assertEquals(expected, expanded)
  }

  // VIM-966
  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun testActionContextHasEditorToAnchorPopup() {
    configureByText("<caret>foo\n")
    var contextEditor: Editor? = null
    val action = object : AnAction() {
      override fun actionPerformed(e: AnActionEvent) {
        contextEditor = e.getData(CommonDataKeys.EDITOR)
      }
    }
    val actionId = "VimTestPopupAnchorAction"
    ActionManager.getInstance().registerAction(actionId, action)
    try {
      enterCommand("action $actionId")
    } finally {
      ActionManager.getInstance().unregisterAction(actionId)
    }
    assertSame(fixture.editor, contextEditor)
  }
}
