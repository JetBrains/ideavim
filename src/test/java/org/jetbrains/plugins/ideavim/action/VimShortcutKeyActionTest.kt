/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action

import com.intellij.codeInsight.lookup.LookupArranger
import com.intellij.codeInsight.lookup.LookupElement
import com.intellij.codeInsight.lookup.LookupElementBuilder
import com.intellij.codeInsight.lookup.LookupManager
import com.intellij.codeInsight.lookup.impl.LookupImpl
import com.intellij.diff.DiffContentFactory
import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.ActionPlaces
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.KeyboardShortcut
import com.intellij.openapi.actionSystem.PlatformCoreDataKeys
import com.intellij.openapi.actionSystem.impl.SimpleDataContext
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.EditorFactory
import com.intellij.openapi.editor.EditorKind
import com.intellij.openapi.editor.ex.EditorEx
import com.intellij.openapi.keymap.KeymapManager
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.vcs.ui.CommitMessage
import com.intellij.testFramework.PlatformTestUtil
import com.maddyhome.idea.vim.action.VimShortcutKeyAction
import com.maddyhome.idea.vim.api.injector
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.jetbrains.plugins.ideavim.air.AirPrompt
import org.junit.jupiter.api.Test
import java.awt.event.InputEvent
import java.awt.event.KeyEvent
import javax.swing.JTable
import javax.swing.KeyStroke
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VimShortcutKeyActionTest : VimTestCase() {

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `test page keys stay with a focused dialog table when an editor is in the data context`() {
    configureByText("sample")
    val table = JTable()
    for (keyCode in listOf(KeyEvent.VK_PAGE_UP, KeyEvent.VK_PAGE_DOWN)) {
      val key = KeyStroke.getKeyStroke(keyCode, 0)
      assertTrue(isEnabledFor(key), "Vim should handle $key in the editor")
      assertFalse(isEnabledFor(key, component = table), "The dialog table should keep $key")
    }
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `S-Tab is not a Vim-only editor key so sethandler can release it to the IDE`() {
    val shiftTab = KeyStroke.getKeyStroke(KeyEvent.VK_TAB, InputEvent.SHIFT_DOWN_MASK)
    assertFalse(VimShortcutKeyAction.VIM_ONLY_EDITOR_KEYS.contains(shiftTab))
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `End is not a Vim-only editor key so sethandler can release it to the IDE`() {
    val modifiers = listOf(
      0,
      InputEvent.CTRL_DOWN_MASK,
      InputEvent.SHIFT_DOWN_MASK,
      InputEvent.CTRL_DOWN_MASK or InputEvent.SHIFT_DOWN_MASK,
    )
    for (modifier in modifiers) {
      val end = KeyStroke.getKeyStroke(KeyEvent.VK_END, modifier)
      assertFalse(VimShortcutKeyAction.VIM_ONLY_EDITOR_KEYS.contains(end), "$end should not be a Vim-only editor key")
    }
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `Enter, Esc and arrows are not Vim-only editor keys so sethandler can release them to the IDE`() {
    val keyCodes = listOf(
      KeyEvent.VK_ENTER,
      KeyEvent.VK_ESCAPE,
      KeyEvent.VK_UP,
      KeyEvent.VK_DOWN,
      KeyEvent.VK_LEFT,
      KeyEvent.VK_RIGHT,
    )
    for (keyCode in keyCodes) {
      val key = KeyStroke.getKeyStroke(keyCode, 0)
      assertFalse(VimShortcutKeyAction.VIM_ONLY_EDITOR_KEYS.contains(key), "$key should not be a Vim-only editor key")
      assertTrue(VimShortcutKeyAction.VIM_DEFAULT_EDITOR_KEYS.contains(key), "$key should be handled by Vim by default")
    }
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `Esc is handled by Vim by default`() {
    configureByText("Lorem ipsum")
    typeText("i")
    assertTrue(isEnabledFor(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0)))
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `Esc leaves Insert mode in a blank diff editor instead of closing the diff`() {
    configureByText("Lorem ipsum")
    val document = DiffContentFactory.getInstance().createEditable(fixture.project, "", null).document
    val editorFactory = EditorFactory.getInstance()
    lateinit var diffEditor: Editor
    ApplicationManager.getApplication().invokeAndWait {
      diffEditor = editorFactory.createEditor(document, fixture.project, EditorKind.DIFF)
      typeText(diffEditor, injector.parser.parseKeys("i"))
    }
    try {
      assertTrue(isEnabledFor(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), diffEditor))
    } finally {
      ApplicationManager.getApplication().invokeAndWait { editorFactory.releaseEditor(diffEditor) }
    }
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `Esc leaves Insert mode in the commit message field instead of focusing the editor`() {
    configureByText("Lorem ipsum")
    val commitMessage = CommitMessage(fixture.project)
    lateinit var commitEditor: Editor
    ApplicationManager.getApplication().invokeAndWait {
      commitMessage.editorField.addNotify()
      commitEditor = checkNotNull(commitMessage.editorField.getEditor(true))
      typeText(commitEditor, injector.parser.parseKeys("i"))
    }
    try {
      assertTrue(isEnabledFor(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), commitEditor))
    } finally {
      ApplicationManager.getApplication().invokeAndWait {
        commitMessage.editorField.removeNotify()
        Disposer.dispose(commitMessage)
        PlatformTestUtil.dispatchAllInvocationEventsInIdeEventQueue()
      }
    }
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `Esc is passed to the IDE in modes where its handler is IDE`() {
    configureByText("Lorem ipsum")
    typeText(commandToKeys("sethandler <Esc> i:ide"))
    val esc = KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0)
    assertTrue(isEnabledFor(esc), "Esc should stay with Vim in Normal mode")
    typeText("i")
    assertFalse(isEnabledFor(esc), "Esc should go to the IDE in Insert mode")
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `Enter is passed to the IDE when its handler is IDE`() {
    configureByText("Lorem ipsum")
    typeText(commandToKeys("sethandler <CR> a:ide"))
    assertFalse(isEnabledFor(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0)))
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `handler for all shortcuts does not pass Enter and Esc to the IDE`() {
    configureByText("Lorem ipsum")
    typeText(commandToKeys("sethandler a:ide"))
    typeText("i")
    assertTrue(isEnabledFor(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0)))
    assertTrue(isEnabledFor(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0)))
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `Enter is left to the IDE in a one-line editor that is not a file, like the data grid filter`() {
    configureByText("Lorem ipsum")
    val document = EditorFactory.getInstance().createDocument("age > 28")
    val editorFactory = EditorFactory.getInstance()
    lateinit var filterEditor: Editor
    ApplicationManager.getApplication().invokeAndWait {
      filterEditor = editorFactory.createEditor(document, fixture.project, EditorKind.UNTYPED)
      (filterEditor as EditorEx).isOneLineMode = true
    }
    try {
      assertFalse(isEnabledFor(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), filterEditor))
    } finally {
      ApplicationManager.getApplication().invokeAndWait { editorFactory.releaseEditor(filterEditor) }
    }
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `keys bound to AIR prompt actions are passed to AIR in the AIR prompt input`() {
    configureByText("Lorem ipsum")
    markAsAirPrompt()
    val enter = KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0)
    val shiftEnter = KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.SHIFT_DOWN_MASK)
    withAirPromptShortcuts {
      assertFalse(isEnabledFor(enter), "Enter should send the prompt in Normal mode")
      assertFalse(isEnabledFor(shiftEnter), "Shift+Enter should break the line in Normal mode")
      typeText("i")
      assertFalse(isEnabledFor(enter), "Enter should send the prompt in Insert mode")
      assertFalse(isEnabledFor(shiftEnter), "Shift+Enter should break the line in Insert mode")
    }
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `mapped key bound to an AIR prompt action stays with Vim in the AIR prompt input`() {
    configureByText("Lorem ipsum")
    markAsAirPrompt()
    typeText(commandToKeys("nnoremap <CR> j"))
    withAirPromptShortcuts {
      assertTrue(isEnabledFor(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0)))
    }
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `key not bound to an AIR prompt action stays with Vim in the AIR prompt input`() {
    configureByText("Lorem ipsum")
    markAsAirPrompt()
    assertTrue(isEnabledFor(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0)))
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `keys bound to AIR prompt actions stay with Vim outside the AIR prompt input`() {
    configureByText("Lorem ipsum")
    withAirPromptShortcuts {
      assertTrue(isEnabledFor(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0)))
    }
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `lookup key is passed to the IDE while lookup is active`() {
    configureByText("foo")
    typeText("A")
    withLookup {
      assertFalse(isEnabledFor(ctrlJ))
    }
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `mapped lookup key stays with Vim while lookup is active`() {
    configureByText("foo")
    typeText(commandToKeys("inoremap <C-J> <Esc>"))
    typeText("A")
    withLookup {
      assertTrue(isEnabledFor(ctrlJ))
    }
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `lookup key mapped in another mode is passed to the IDE while lookup is active`() {
    configureByText("foo")
    typeText(commandToKeys("nnoremap <C-J> j"))
    typeText("A")
    withLookup {
      assertFalse(isEnabledFor(ctrlJ))
    }
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `Esc stays with Vim while lookup is active in Insert mode`() {
    configureByText("foo")
    typeText("A")
    withLookup {
      assertTrue(isEnabledFor(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0)))
    }
  }

  private val ctrlJ = KeyStroke.getKeyStroke(KeyEvent.VK_J, InputEvent.CTRL_DOWN_MASK)

  private fun withLookup(block: () -> Unit) {
    ApplicationManager.getApplication().invokeAndWait {
      val items = listOf("fooBar", "fooBaz").map(LookupElementBuilder::create).toTypedArray<LookupElement>()
      val lookup = LookupManager.getInstance(fixture.project)
        .createLookup(fixture.editor, items, "foo", LookupArranger.DefaultArranger()) as LookupImpl
      lookup.showLookup()
    }
    try {
      block()
    } finally {
      ApplicationManager.getApplication().invokeAndWait { LookupManager.hideActiveLookup(fixture.project) }
    }
  }

  private fun withAirPromptShortcuts(block: () -> Unit) {
    val keymap = KeymapManager.getInstance().activeKeymap
    val shortcuts = mapOf(
      "Air.Chat.Prompt.Send" to KeyboardShortcut(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), null),
      "Air.Chat.Prompt.NewLine" to KeyboardShortcut(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.SHIFT_DOWN_MASK), null),
    )
    shortcuts.forEach { (actionId, shortcut) -> keymap.addShortcut(actionId, shortcut) }
    try {
      block()
    } finally {
      shortcuts.forEach { (actionId, shortcut) -> keymap.removeShortcut(actionId, shortcut) }
    }
  }

  private fun markAsAirPrompt() {
    AirPrompt.mark(fixture.editor, fixture.testRootDisposable)
  }

  private fun isEnabledFor(
    keyStroke: KeyStroke,
    editor: Editor = fixture.editor,
    component: java.awt.Component = editor.contentComponent,
  ): Boolean {
    var enabled = false
    ApplicationManager.getApplication().invokeAndWait {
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
      enabled = event.presentation.isEnabled
    }
    return enabled
  }
}
