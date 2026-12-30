/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action

import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.ActionPlaces
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.PlatformCoreDataKeys
import com.intellij.openapi.actionSystem.ex.ActionUtil
import com.intellij.openapi.actionSystem.impl.SimpleDataContext
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.EditorFactory
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.fileEditor.impl.FileDocumentManagerBase
import com.intellij.openapi.fileTypes.PlainTextLanguage
import com.intellij.openapi.util.Key
import com.intellij.testFramework.LightVirtualFile
import com.maddyhome.idea.vim.KeyHandler
import com.maddyhome.idea.vim.action.VimShortcutKeyAction
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.group.visual.IdeaSelectionControl
import com.maddyhome.idea.vim.helper.isIdeaVimDisabledHere
import com.maddyhome.idea.vim.newapi.vim
import com.maddyhome.idea.vim.state.mode.Mode
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.jetbrains.plugins.ideavim.waitAndAssert
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInfo
import java.awt.event.KeyEvent
import javax.swing.KeyStroke
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GridValueEditorTest : VimTestCase() {
  private lateinit var valueEditor: Editor

  private val escape = KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0)

  @BeforeEach
  override fun setUp(testInfo: TestInfo) {
    super.setUp(testInfo)
    configureByText("")
    valueEditor = createValueEditor()
  }

  @AfterEach
  fun releaseValueEditor() {
    ApplicationManager.getApplication().invokeAndWait { EditorFactory.getInstance().releaseEditor(valueEditor) }
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `Vim is enabled in the Value Editor`() {
    ApplicationManager.getApplication().invokeAndWait {
      assertFalse(valueEditor.isIdeaVimDisabledHere)
    }
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `Esc leaves Insert mode in the Value Editor`() {
    focusValueEditor()
    assertValueEditorMode(Mode.INSERT)

    assertTrue(pressEscape())

    assertValueEditorMode(Mode.NORMAL())
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `Esc in Normal mode is left to the IDE to return to the grid`() {
    assertValueEditorMode(Mode.NORMAL())
    assertFalse(pressEscape())
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `Vim commands edit the value`() {
    typeInValueEditor("x")
    assertValue("ar")
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `typing replaces the value selected by the IDE`() {
    focusValueEditor()
    selectValueByIde()
    waitAndAssert { valueEditor.vim.mode is Mode.SELECT }

    typeInValueEditor("new")

    assertValueEditorMode(Mode.INSERT)
    assertValue("new")
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `Vim stays enabled when the Value Editor document is bound to another file`() {
    ApplicationManager.getApplication().invokeAndWait {
      valueEditor.putUserData(Key.create("CELL_VIEWER_KEY"), Any())
      FileDocumentManagerBase.registerDocument(valueEditor.document, LightVirtualFile("dummy.js"))
      assertFalse(valueEditor.isIdeaVimDisabledHere)
    }
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `Vim is disabled in the Value Editor when ideavimsupport is empty`() {
    enterCommand("set ideavimsupport=")
    ApplicationManager.getApplication().invokeAndWait {
      assertTrue(valueEditor.isIdeaVimDisabledHere)
    }
    enterCommand("set ideavimsupport&")
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `Vim is turned off and on in an open Value Editor with ideaeditor`() {
    waitAndAssert { hasVimShortcuts() }

    enterCommand("set ideaeditor-=database")
    ApplicationManager.getApplication().invokeAndWait {
      assertTrue(valueEditor.isIdeaVimDisabledHere)
    }
    waitAndAssert { !hasVimShortcuts() }

    enterCommand("set ideaeditor+=database")
    ApplicationManager.getApplication().invokeAndWait {
      assertFalse(valueEditor.isIdeaVimDisabledHere)
    }
    waitAndAssert { hasVimShortcuts() }
  }

  private fun hasVimShortcuts() =
    VimShortcutKeyAction.instance in ActionUtil.getActions(valueEditor.contentComponent)

  private fun createValueEditor(): Editor {
    lateinit var editor: Editor
    ApplicationManager.getApplication().invokeAndWait {
      val file = LightVirtualFile("Value Editor", PlainTextLanguage.INSTANCE, "bar")
      val document = FileDocumentManager.getInstance().getDocument(file)!!
      editor = EditorFactory.getInstance().createEditor(document, fixture.project)
    }
    return editor
  }

  private fun focusValueEditor() {
    ApplicationManager.getApplication().invokeAndWait {
      injector.listenersNotifier.notifyEditorFocusGained(valueEditor.vim)
    }
  }

  private fun selectValueByIde() {
    ApplicationManager.getApplication().invokeAndWait {
      valueEditor.selectionModel.setSelection(0, valueEditor.document.textLength)
      IdeaSelectionControl.controlNonVimSelectionChange(valueEditor)
    }
  }

  private fun assertValue(expected: String) {
    ApplicationManager.getApplication().invokeAndWait {
      assertEquals(expected, valueEditor.document.text)
    }
  }

  private fun assertValueEditorMode(expected: Mode) {
    ApplicationManager.getApplication().invokeAndWait {
      assertEquals(expected, valueEditor.vim.mode)
    }
  }

  private fun typeInValueEditor(keys: String) {
    ApplicationManager.getApplication().invokeAndWait {
      val context = SimpleDataContext.builder()
        .add(CommonDataKeys.PROJECT, fixture.project)
        .add(CommonDataKeys.EDITOR, valueEditor)
        .build()
        .vim
      injector.actionExecutor.executeCommand(valueEditor.vim, {
        injector.parser.parseKeys(keys).forEach { KeyHandler.getInstance().handleUserKey(valueEditor.vim, it, context) }
      }, null, null)
    }
  }

  /** @return true if Vim handled the key, false if it was left to the IDE */
  private fun pressEscape(): Boolean {
    var handledByVim = false
    ApplicationManager.getApplication().invokeAndWait {
      val event = createEvent(escape)
      val action = VimShortcutKeyAction.instance
      action.update(event)
      handledByVim = event.presentation.isEnabled
      if (handledByVim) action.actionPerformed(event)
    }
    return handledByVim
  }

  private fun createEvent(keyStroke: KeyStroke): AnActionEvent {
    val component = valueEditor.contentComponent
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
      .add(CommonDataKeys.EDITOR, valueEditor)
      .add(PlatformCoreDataKeys.CONTEXT_COMPONENT, component)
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
