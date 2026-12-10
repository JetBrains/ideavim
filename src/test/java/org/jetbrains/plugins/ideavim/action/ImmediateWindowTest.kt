/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action

import com.intellij.execution.console.BaseConsoleExecuteActionHandler
import com.intellij.execution.console.ConsoleExecuteAction
import com.intellij.execution.console.LanguageConsoleImpl
import com.intellij.execution.console.LanguageConsoleView
import com.intellij.execution.ui.ConsoleView
import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.ActionPlaces
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.DataKey
import com.intellij.openapi.actionSystem.LangDataKeys
import com.intellij.openapi.actionSystem.PlatformCoreDataKeys
import com.intellij.openapi.actionSystem.impl.SimpleDataContext
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.fileTypes.PlainTextLanguage
import com.intellij.openapi.util.Disposer
import com.intellij.testFramework.LightVirtualFile
import com.maddyhome.idea.vim.KeyHandler
import com.maddyhome.idea.vim.action.VimShortcutKeyAction
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.helper.isIdeaVimDisabledHere
import com.maddyhome.idea.vim.newapi.vim
import com.maddyhome.idea.vim.state.mode.Mode
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInfo
import java.awt.event.KeyEvent
import javax.swing.KeyStroke
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ImmediateWindowTest : VimTestCase() {
  private lateinit var console: LanguageConsoleImpl
  private val evaluated = mutableListOf<String>()

  private val enter = KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0)
  private val escape = KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0)

  @Suppress("UNCHECKED_CAST", "DEPRECATION")
  private val consoleViewKey = LangDataKeys.CONSOLE_VIEW as DataKey<ConsoleView>

  @BeforeEach
  override fun setUp(testInfo: TestInfo) {
    super.setUp(testInfo)
    configureByText("")
    ApplicationManager.getApplication().invokeAndWait {
      val file = LightVirtualFile("Immediate Window", PlainTextLanguage.INSTANCE, "")
      console = LanguageConsoleImpl(LanguageConsoleImpl.Helper(fixture.project, file))
      Disposer.register(fixture.testRootDisposable, console)
      val handler = object : BaseConsoleExecuteActionHandler(false) {
        override fun runExecuteAction(consoleView: LanguageConsoleView) {
          evaluated.add(consoleView.consoleEditor.document.text)
        }
      }
      val executeAction = ConsoleExecuteAction(console, handler, handler.emptyExecuteAction, null)
      executeAction.registerCustomShortcutSet(executeAction.shortcutSet, console.consoleEditor.component)
    }
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `Vim is enabled in the Immediate window`() {
    assertFalse(console.consoleEditor.isIdeaVimDisabledHere)
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `Vim is disabled in the Immediate window when ideaeditor does not list it`() {
    enterCommand("set ideaeditor-=debug")
    assertTrue(console.consoleEditor.isIdeaVimDisabledHere)
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `Enter evaluates the whole expression in Normal mode with the caret at line start`() {
    setInput("value + 1")
    pressKey(enter)
    assertEquals(listOf("value + 1"), evaluated)
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `Enter evaluates the expression in Insert mode instead of breaking the line`() {
    setInput("value")
    typeInConsole("A")
    pressKey(enter)
    assertEquals(listOf("value"), evaluated)
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `Esc leaves Insert mode in the Immediate window`() {
    setInput("value")
    typeInConsole("A")
    pressKey(escape)
    ApplicationManager.getApplication().invokeAndWait {
      assertEquals(Mode.NORMAL(), console.consoleEditor.vim.mode)
    }
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `Up and Down are left to the Immediate window history`() {
    setInput("value")
    assertFalse(isEnabledFor(KeyStroke.getKeyStroke(KeyEvent.VK_UP, 0)))
    assertFalse(isEnabledFor(KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, 0)))
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `count of the last command in another editor does not repeat text typed after focusing the Immediate window`() {
    configureByText("one\ntwo\nthree\n")
    typeText("3G")
    ApplicationManager.getApplication().invokeAndWait {
      injector.listenersNotifier.notifyEditorFocusGained(console.consoleEditor.vim)
    }
    typeInConsole("ab<Esc>")
    ApplicationManager.getApplication().invokeAndWait {
      assertEquals("ab", console.consoleEditor.document.text)
    }
  }

  private fun typeInConsole(keys: String) {
    ApplicationManager.getApplication().invokeAndWait {
      val editor = console.consoleEditor
      val context = SimpleDataContext.builder()
        .add(CommonDataKeys.PROJECT, fixture.project)
        .add(CommonDataKeys.EDITOR, editor)
        .build()
        .vim
      injector.actionExecutor.executeCommand(editor.vim, {
        injector.parser.parseKeys(keys).forEach { KeyHandler.getInstance().handleUserKey(editor.vim, it, context) }
      }, null, null)
    }
  }

  private fun setInput(text: String) {
    ApplicationManager.getApplication().invokeAndWait {
      val editor = console.consoleEditor
      WriteCommandAction.runWriteCommandAction(fixture.project) { editor.document.setText(text) }
      editor.caretModel.moveToOffset(0)
    }
  }

  private fun isEnabledFor(keyStroke: KeyStroke): Boolean {
    var enabled = false
    ApplicationManager.getApplication().invokeAndWait {
      val event = createEvent(keyStroke)
      VimShortcutKeyAction.instance.update(event)
      enabled = event.presentation.isEnabled
    }
    return enabled
  }

  private fun pressKey(keyStroke: KeyStroke) {
    ApplicationManager.getApplication().invokeAndWait {
      val event = createEvent(keyStroke)
      val action = VimShortcutKeyAction.instance
      action.update(event)
      if (event.presentation.isEnabled) action.actionPerformed(event)
    }
  }

  private fun createEvent(keyStroke: KeyStroke): AnActionEvent {
    val editor = console.consoleEditor
    val component = editor.contentComponent
    val keyEvent = KeyEvent(
      component,
      KeyEvent.KEY_PRESSED,
      System.currentTimeMillis(),
      keyStroke.modifiers,
      keyStroke.keyCode,
      KeyEvent.CHAR_UNDEFINED,
    )
    val dataContext = SimpleDataContext.builder()
      .add(CommonDataKeys.PROJECT, fixture.project)
      .add(CommonDataKeys.EDITOR, editor)
      .add(PlatformCoreDataKeys.CONTEXT_COMPONENT, component)
      .add(consoleViewKey, console)
      .build()
    return AnActionEvent(
      keyEvent,
      dataContext,
      ActionPlaces.KEYBOARD_SHORTCUT,
      VimShortcutKeyAction.instance.templatePresentation.clone(),
      ActionManager.getInstance(),
      0,
    )
  }
}
