/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.ex.implementation.commands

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
import com.maddyhome.idea.vim.vimscript.model.commands.WincmdCommand
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.jetbrains.plugins.ideavim.waitUntil
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInfo
import javax.swing.SwingConstants
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * The windows are laid out as
 * ```
 * +-----+-----+
 * | top |     |
 * +-----+right|
 * | bot |     |
 * +-----+-----+
 * ```
 */
@TestWithoutNeovim(
  SkipNeovimReason.SEE_DESCRIPTION,
  description = "Drives several IDE editor windows directly; the Neovim test harness only mirrors a single window",
)
class WincmdCommandTest : VimTestCase() {
  private lateinit var fileEditorManager: FileEditorManagerImpl
  private lateinit var top: EditorWindow
  private lateinit var right: EditorWindow
  private lateinit var bottom: EditorWindow

  @BeforeEach
  override fun setUp(testInfo: TestInfo) {
    super.setUp(testInfo)

    val scope = (fixture.project as ComponentManagerEx).getCoroutineScope()
    fileEditorManager = FileEditorManagerImpl(fixture.project, scope.childScope(name = "WincmdCommandTest"))
    fixture.project.replaceService(FileEditorManager::class.java, fileEditorManager, fixture.testRootDisposable)

    ApplicationManager.getApplication().invokeAndWait {
      configureByText("${c}text")
      top = fileEditorManager.currentWindow!!
    }
    right = split(top, SwingConstants.VERTICAL)
    bottom = split(top, SwingConstants.HORIZONTAL)
    select(top)
  }

  override fun createFixture(factory: IdeaTestFixtureFactory): CodeInsightTestFixture {
    val fixture = factory.createFixtureBuilder("IdeaVim").fixture
    return factory.createCodeInsightFixture(fixture)
  }

  @Test
  fun `test command parsing`() {
    assertTrue(injector.vimscriptParser.parseCommand("wincmd w") is WincmdCommand)
    assertTrue(injector.vimscriptParser.parseCommand("winc w") is WincmdCommand)
  }

  @Test
  fun `test wincmd w goes to the next window`() {
    typeInCurrentWindow(":wincmd w<CR>")
    assertCurrentWindow(bottom)
  }

  @Test
  fun `test wincmd W goes to the previous window`() {
    typeInCurrentWindow(":wincmd W<CR>")
    assertCurrentWindow(right)
  }

  @Test
  fun `test short form winc`() {
    typeInCurrentWindow(":winc w<CR>")
    assertCurrentWindow(bottom)
  }

  @Test
  fun `test count before the command`() {
    typeInCurrentWindow(":3wincmd w<CR>")
    assertCurrentWindow(right)
  }

  @Test
  fun `test count as argument`() {
    typeInCurrentWindow(":wincmd 3 w<CR>")
    assertCurrentWindow(right)
  }

  @Test
  fun `test count as argument without space`() {
    typeInCurrentWindow(":wincmd 3w<CR>")
    assertCurrentWindow(right)
  }

  @Test
  fun `test commands separated by a bar`() {
    typeInCurrentWindow(":wincmd w | wincmd w<CR>")
    assertCurrentWindow(right)
  }

  @Test
  fun `test trailing comment`() {
    typeInCurrentWindow(":wincmd w \" comment<CR>")
    assertCurrentWindow(bottom)
  }

  @Test
  fun `test wincmd o closes the other windows`() {
    typeInCurrentWindow(":wincmd o<CR>")
    ApplicationManager.getApplication().invokeAndWait {
      assertEquals(listOf(top), fileEditorManager.windows.toList())
    }
  }

  @Test
  fun `test mappings of the window command are not used`() {
    enterCommand("nnoremap <C-W>w <C-W>W")
    typeInCurrentWindow(":wincmd w<CR>")
    assertCurrentWindow(bottom)
  }

  @Test
  fun `test wincmd in Insert mode switches the window without deleting text`() {
    val editor = currentEditor()
    typeInCurrentWindow("A")
    ApplicationManager.getApplication().invokeAndWait {
      val vimEditor = editor.vim
      injector.vimscriptExecutor.execute(
        "wincmd w",
        vimEditor,
        injector.executionContextManager.getEditorExecutionContext(vimEditor),
        skipHistory = true,
      )
    }
    assertCurrentWindow(bottom)
    assertEquals("text", editor.document.text)
    assertEquals(Mode.INSERT, editor.vim.mode)
  }

  @Test
  fun `test trailing characters are an error`() {
    typeInCurrentWindow(":wincmd ww<CR>")
    assertPluginError(true)
    assertPluginErrorMessage("E474: Invalid argument")
    assertCurrentWindow(top)
  }

  @Test
  fun `test g without a second character is an error`() {
    typeInCurrentWindow(":wincmd g<CR>")
    assertPluginError(true)
    assertPluginErrorMessage("E474: Invalid argument")
  }

  @Test
  fun `test missing argument is an error`() {
    typeInCurrentWindow(":wincmd<CR>")
    assertPluginError(true)
    assertPluginErrorMessage("E471: Argument required")
  }

  private fun split(window: EditorWindow, orientation: Int): EditorWindow {
    var newWindow: EditorWindow? = null
    ApplicationManager.getApplication().invokeAndWait {
      newWindow = window.split(orientation, true, fixture.file.virtualFile, false)
    }
    waitUntil { newWindow!!.allComposites.first().selectedEditor != null }
    return newWindow!!
  }

  private fun select(window: EditorWindow) {
    ApplicationManager.getApplication().invokeAndWait {
      fileEditorManager.currentWindow = window
    }
  }

  private fun typeInCurrentWindow(keys: String) {
    typeText(injector.parser.parseKeys(keys), currentEditor(), fixture.project)
  }

  private fun currentEditor(): Editor {
    var editor: Editor? = null
    ApplicationManager.getApplication().invokeAndWait {
      editor = (fileEditorManager.currentWindow!!.selectedComposite!!.selectedEditor as TextEditor).editor
    }
    return editor!!
  }

  private fun assertCurrentWindow(expected: EditorWindow) {
    ApplicationManager.getApplication().invokeAndWait {
      assertSame(expected, fileEditorManager.currentWindow)
    }
  }
}
