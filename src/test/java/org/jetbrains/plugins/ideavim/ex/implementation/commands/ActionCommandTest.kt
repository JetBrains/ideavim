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
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.IdeActions
import com.intellij.openapi.actionSystem.impl.SimpleDataContext
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.vcs.ui.CommitMessage
import com.maddyhome.idea.vim.state.mode.Mode
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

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

  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `normal mapping runs every action in the chain`() {
    configureByText("<caret>foo\n")
    val manager = ActionManager.getInstance()
    val actionIds = listOf("VimTestBuild", "VimTestRunTests", "VimTestReformat")
    val performed = mutableListOf<String>()
    for (id in actionIds) {
      manager.registerAction(id, object : AnAction() {
        override fun actionPerformed(e: AnActionEvent) {
          performed.add(id)
        }
      })
    }
    try {
      val reversedTail = listOf(actionIds[0], actionIds[2], actionIds[1])
      enterCommand("nmap ,a " + actionIds.joinToString("") { ":action $it<CR>" })
      enterCommand("nmap ,b " + reversedTail.joinToString("") { ":action $it<CR>" })

      typeText(",a")
      typeText(",b")

      assertEquals(actionIds + reversedTail, performed)
    } finally {
      actionIds.forEach(manager::unregisterAction)
    }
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

  // VIM-998
  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `action command is performed in the commit message field`() {
    configureByText("<caret>foo\n")
    val commitMessage = CommitMessage(fixture.project)
    lateinit var commitEditor: Editor
    ApplicationManager.getApplication().invokeAndWait {
      commitMessage.editorField.addNotify()
      commitEditor = checkNotNull(commitMessage.editorField.getEditor(true))
    }
    var performed = false
    val action = object : AnAction() {
      override fun actionPerformed(e: AnActionEvent) {
        performed = true
      }
    }
    val actionId = "VimTestCommitMessageAction"
    ActionManager.getInstance().registerAction(actionId, action)
    try {
      ApplicationManager.getApplication().invokeAndWait {
        typeText(commitEditor, commandToKeys("action $actionId"))
      }
      assertTrue(performed)
    } finally {
      ActionManager.getInstance().unregisterAction(actionId)
      ApplicationManager.getApplication().invokeAndWait {
        commitMessage.editorField.removeNotify()
        Disposer.dispose(commitMessage)
      }
    }
  }

  // VIM-4153
  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `action command performs ShowSettings when it is disabled for input events`() {
    configureByText("<caret>foo\n")
    var performed = false
    // The platform's ShowSettings action has the same check, but only on macOS
    val actionDisabledByInputEvent = object : AnAction() {
      override fun getActionUpdateThread() = ActionUpdateThread.BGT

      override fun update(e: AnActionEvent) {
        e.presentation.isEnabledAndVisible = e.inputEvent == null
      }

      override fun actionPerformed(e: AnActionEvent) {
        performed = true
      }
    }
    val manager = ActionManager.getInstance()
    val originalShowSettings = manager.getAction(IdeActions.ACTION_SHOW_SETTINGS)
    manager.replaceAction(IdeActions.ACTION_SHOW_SETTINGS, actionDisabledByInputEvent)
    try {
      enterCommand("action ShowSettings")
    } finally {
      manager.replaceAction(IdeActions.ACTION_SHOW_SETTINGS, originalShowSettings)
    }
    assertTrue(performed)
  }

  // VIM-4153
  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `action command shows an error when the action is disabled`() {
    configureByText("<caret>foo\n")
    withDisabledAction { actionId ->
      enterCommand("action $actionId")
      assertPluginError(true)
      assertPluginErrorMessage("Cannot run $actionId: action is disabled (early check)")
    }
  }

  // VIM-4153
  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `action mapping shows an error when the action is disabled`() {
    configureByText("<caret>foo\n")
    withDisabledAction { actionId ->
      enterCommand("nmap ,a <Action>($actionId)")
      typeText(",a")
      assertPluginError(true)
      assertPluginErrorMessage("Cannot run $actionId: action is disabled (early check)")
    }
  }

  // VIM-4153
  @TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
  @Test
  fun `action mapping shows an error when the action does not exist`() {
    configureByText("<caret>foo\n")
    enterCommand("nmap ,a <Action>(VimTestNoSuchAction)")
    typeText(",a")
    assertPluginError(true)
    assertPluginErrorMessage("Action not found: VimTestNoSuchAction")
  }

  private fun withDisabledAction(block: (actionId: String) -> Unit) {
    val actionId = "VimTestDisabledAction"
    val action = object : AnAction() {
      override fun getActionUpdateThread() = ActionUpdateThread.BGT

      override fun update(e: AnActionEvent) {
        e.presentation.isEnabled = false
      }

      override fun actionPerformed(e: AnActionEvent) = Unit
    }
    ActionManager.getInstance().registerAction(actionId, action)
    try {
      block(actionId)
    } finally {
      ActionManager.getInstance().unregisterAction(actionId)
    }
  }
}
