/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action

import com.intellij.execution.console.LanguageConsoleImpl
import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.ActionPlaces
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.PlatformCoreDataKeys
import com.intellij.openapi.actionSystem.impl.SimpleDataContext
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.fileTypes.PlainTextLanguage
import com.intellij.openapi.util.Disposer
import com.intellij.testFramework.LightVirtualFile
import com.maddyhome.idea.vim.KeyHandler
import com.maddyhome.idea.vim.action.VimShortcutKeyAction
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.helper.EditorHelper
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

class PythonConsoleTest : VimTestCase() {
  private lateinit var console: LanguageConsoleImpl

  private val escape = KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0)

  @BeforeEach
  override fun setUp(testInfo: TestInfo) {
    super.setUp(testInfo)
    configureByText("")
    ApplicationManager.getApplication().invokeAndWait {
      val file = LightVirtualFile(EditorHelper.PYTHON_CONSOLE_FILE_NAME, PlainTextLanguage.INSTANCE, "")
      console = LanguageConsoleImpl(LanguageConsoleImpl.Helper(fixture.project, file))
      Disposer.register(fixture.testRootDisposable, console)
    }
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `Vim is enabled in the Python console`() {
    assertFalse(console.consoleEditor.isIdeaVimDisabledHere)
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `Esc leaves Insert mode in the Python console instead of moving focus away`() {
    typeInConsole("ihello")
    ApplicationManager.getApplication().invokeAndWait {
      assertEquals(Mode.INSERT, console.consoleEditor.vim.mode)
    }

    pressEscape()

    ApplicationManager.getApplication().invokeAndWait {
      assertEquals(Mode.NORMAL(), console.consoleEditor.vim.mode)
      assertEquals("hello", console.consoleEditor.document.text)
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

  private fun pressEscape() {
    ApplicationManager.getApplication().invokeAndWait {
      val editor = console.consoleEditor
      val component = editor.contentComponent
      val keyEvent = KeyEvent(
        component,
        KeyEvent.KEY_PRESSED,
        System.currentTimeMillis(),
        escape.modifiers,
        escape.keyCode,
        KeyEvent.CHAR_UNDEFINED,
      )
      val dataContext = SimpleDataContext.builder()
        .add(CommonDataKeys.PROJECT, fixture.project)
        .add(CommonDataKeys.EDITOR, editor)
        .add(PlatformCoreDataKeys.CONTEXT_COMPONENT, component)
        .build()
      val action = VimShortcutKeyAction.instance
      val event = AnActionEvent(
        keyEvent,
        dataContext,
        ActionPlaces.KEYBOARD_SHORTCUT,
        action.templatePresentation.clone(),
        ActionManager.getInstance(),
        0,
      )
      action.update(event)
      assertEquals(true, event.presentation.isEnabled)
      action.actionPerformed(event)
    }
  }
}
