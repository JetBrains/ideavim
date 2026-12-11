/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.window

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.ComponentManagerEx
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.TextEditor
import com.intellij.openapi.fileEditor.impl.EditorWindow
import com.intellij.openapi.fileEditor.impl.FileEditorManagerImpl
import com.intellij.platform.util.coroutines.childScope
import com.intellij.testFramework.fixtures.CodeInsightTestFixture
import com.intellij.testFramework.fixtures.IdeaTestFixtureFactory
import com.intellij.testFramework.replaceService
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.newapi.vim
import com.maddyhome.idea.vim.state.mode.Mode
import com.maddyhome.idea.vim.vimscript.model.CommandLineVimLContext
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.jetbrains.plugins.ideavim.waitUntil
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInfo
import javax.swing.SwingConstants
import kotlin.test.assertEquals

@TestWithoutNeovim(
  SkipNeovimReason.SEE_DESCRIPTION,
  description = "Drives several IDE editor windows directly; the Neovim test harness only mirrors a single window",
)
class WindowSwitchInReplayedKeysTest : VimTestCase() {
  private lateinit var fileEditorManager: FileEditorManagerImpl
  private lateinit var leftEditor: Editor
  private lateinit var rightEditor: Editor

  @BeforeEach
  override fun setUp(testInfo: TestInfo) {
    super.setUp(testInfo)

    val scope = (fixture.project as ComponentManagerEx).getCoroutineScope()
    fileEditorManager = FileEditorManagerImpl(fixture.project, scope.childScope(name = "WindowSwitchInReplayedKeysTest"))
    fixture.project.replaceService(FileEditorManager::class.java, fileEditorManager, fixture.testRootDisposable)

    var rightWindow: EditorWindow? = null
    ApplicationManager.getApplication().invokeAndWait {
      fixture.openFileInEditor(fixture.createFile("left.txt", "left"))
      leftEditor = fixture.editor
      val rightFile = fixture.createFile("right.txt", "right")
      rightWindow = fileEditorManager.currentWindow!!.split(SwingConstants.VERTICAL, true, rightFile, true)
    }
    val window = checkNotNull(rightWindow)
    waitUntil { window.selectedComposite?.selectedEditor != null }
    rightEditor = (window.selectedComposite!!.selectedEditor as TextEditor).editor
  }

  override fun createFixture(factory: IdeaTestFixtureFactory): CodeInsightTestFixture {
    val fixture = factory.createFixtureBuilder("IdeaVim").fixture
    return factory.createCodeInsightFixture(fixture)
  }

  @Test
  fun `test keys after a window command in a mapping go to the new window`() {
    enterCommand("nmap Q <C-W>wifoo<Esc>")

    typeText(injector.parser.parseKeys("Q"), rightEditor, fixture.project)

    assertEquals("fooleft", leftEditor.document.text)
    assertEquals("right", rightEditor.document.text)
  }

  @Test
  fun `test keys after closing the window in a mapping go to the remaining window`() {
    enterCommand("nmap Q <C-W>cifoo<Esc>")

    typeText(injector.parser.parseKeys("Q"), rightEditor, fixture.project)

    assertEquals("fooleft", leftEditor.document.text)
  }

  @Test
  fun `test keys after a window command in an expression mapping go to the new window`() {
    enterCommand("""nmap <expr> Q "\<C-W>wifoo\<Esc>"""")

    typeText(injector.parser.parseKeys("Q"), rightEditor, fixture.project)

    assertEquals("fooleft", leftEditor.document.text)
    assertEquals("right", rightEditor.document.text)
  }

  @Test
  fun `test keys after a window command in a macro go to the new window`() {
    enterCommand("""let @a = "\<C-W>wifoo\<Esc>"""")

    typeText(injector.parser.parseKeys("@a"), rightEditor, fixture.project)

    assertEquals("fooleft", leftEditor.document.text)
    assertEquals("right", rightEditor.document.text)
  }

  @Test
  fun `test keys after a window command in normal command go to the new window`() {
    ApplicationManager.getApplication().invokeAndWait {
      val context = injector.executionContextManager.getEditorExecutionContext(rightEditor.vim)
      injector.vimscriptExecutor.execute(
        """execute "normal \<C-W>wifoo"""",
        rightEditor.vim,
        context,
        skipHistory = true,
        indicateErrors = true,
        CommandLineVimLContext,
      )
    }

    assertEquals("fooleft", leftEditor.document.text)
    assertEquals("right", rightEditor.document.text)
    assertEquals(Mode.NORMAL(), leftEditor.vim.mode)
  }
}
