/*
 * Copyright 2003-2023 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.listener

import com.intellij.openapi.actionSystem.ex.ActionUtil
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.ComponentManagerEx
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.LogicalPosition
import com.intellij.openapi.editor.EditorFactory
import com.intellij.openapi.extensions.ExtensionPointName
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.ex.FileEditorManagerEx
import com.intellij.openapi.fileEditor.impl.FileEditorManagerImpl
import com.intellij.platform.util.coroutines.childScope
import com.intellij.testFramework.fixtures.CodeInsightTestFixture
import com.intellij.testFramework.fixtures.IdeaTestFixtureFactory
import com.intellij.testFramework.replaceService
import com.maddyhome.idea.vim.VimPlugin
import com.maddyhome.idea.vim.action.VimShortcutKeyAction
import com.maddyhome.idea.vim.helper.vimHasRelativeLineNumbersInstalled
import com.maddyhome.idea.vim.helper.vimInitialised
import com.maddyhome.idea.vim.key.IdeaVimDisablerExtensionPoint
import com.maddyhome.idea.vim.listener.VimListenerTestObject
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInfo
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VimListenersTest : VimTestCase() {
  @BeforeEach
  override fun setUp(testInfo: TestInfo) {
    super.setUp(testInfo)

    val manager =
      FileEditorManagerImpl(fixture.project, (fixture.project as ComponentManagerEx).getCoroutineScope().childScope(name = "VimListenersTest"))
    fixture.project.replaceService(FileEditorManager::class.java, manager, fixture.testRootDisposable)

    VimListenerTestObject.disposedCounter = 0
    VimListenerTestObject.enabled = true
  }

  @AfterEach
  fun tearDown() {
    VimListenerTestObject.disposedCounter = 0
    VimListenerTestObject.enabled = false
  }

  override fun createFixture(factory: IdeaTestFixtureFactory): CodeInsightTestFixture {
    val fixture = factory.createFixtureBuilder("IdeaVim").fixture
    return factory.createCodeInsightFixture(fixture)
  }

  @Test
  fun `disposable is called when disabling IdeaVim functionality`() {
    configureByText("XYZ")

    try {
      VimPlugin.setEnabled(false)
      assertEquals(1, VimListenerTestObject.disposedCounter)
    } finally {
      VimPlugin.setEnabled(true)
    }
  }

  @Test
  fun `disposable is called when closing editor`() {
    configureByText("XYZ")

    val fileManager = FileEditorManagerEx.getInstanceEx(fixture.project)
    ApplicationManager.getApplication().invokeAndWait {
      val file = fixture.editor.document.let { FileDocumentManager.getInstance().getFile(it) }
      if (file != null) {
        fileManager.closeFile(file)
      }
    }

    assertEquals(1, VimListenerTestObject.disposedCounter)
  }

  @Test
  fun `disposable is called once when disabling IdeaVim functionality and then closing the editor`() {
    configureByText("XYZ")

    try {
      VimPlugin.setEnabled(false)
      assertEquals(1, VimListenerTestObject.disposedCounter)

      val fileManager = FileEditorManagerEx.getInstanceEx(fixture.project)
      ApplicationManager.getApplication().invokeAndWait {
        val file = fixture.editor.document.let { FileDocumentManager.getInstance().getFile(it) }
        if (file != null) {
          fileManager.closeFile(file)
        }
      }

      assertEquals(1, VimListenerTestObject.disposedCounter)
    } finally {
      VimPlugin.setEnabled(true)
    }
  }

  @Test
  fun `releasing an editor that became supported after it was created`() {
    configureByText("XYZ")

    var disabled = true
    val disabler = object : IdeaVimDisablerExtensionPoint {
      override fun isDisabledForEditor(editor: Editor) = disabled
    }
    ExtensionPointName.create<IdeaVimDisablerExtensionPoint>("IdeaVIM.internal.disabler").point
      .registerExtension(disabler, fixture.testRootDisposable)

    ApplicationManager.getApplication().invokeAndWait {
      val editor = EditorFactory.getInstance().createEditor(fixture.editor.document, fixture.project)
      assertFalse(editor.vimInitialised)

      disabled = false
      EditorFactory.getInstance().releaseEditor(editor)
    }

    assertEquals(0, VimListenerTestObject.disposedCounter)
  }

  @Test
  fun `moving the caret after disabling IdeaVim does not reach IdeaVim`() {
    configureByText("XYZ\nXYZ\nXYZ")
    enterCommand("set relativenumber")
    assertTrue(fixture.editor.vimHasRelativeLineNumbersInstalled)

    try {
      VimPlugin.setEnabled(false)
      assertFalse(fixture.editor.vimHasRelativeLineNumbersInstalled)

      ApplicationManager.getApplication().invokeAndWait {
        fixture.editor.caretModel.moveToLogicalPosition(LogicalPosition(1, 1))
      }

      assertFalse(fixture.editor.vimHasRelativeLineNumbersInstalled)
    } finally {
      VimPlugin.setEnabled(true)
    }
  }

  @Test
  fun `editors are cleaned up before the plugin services are unloaded`() {
    configureByText("XYZ")
    enterCommand("set relativenumber")
    assertTrue(fixture.editor.vimHasRelativeLineNumbersInstalled)

    try {
      // Assert in the same EDT event: the platform removes the services before anything scheduled with invokeLater runs
      ApplicationManager.getApplication().invokeAndWait {
        VimPlugin.turnOffPluginBeforeUnload()

        assertFalse(fixture.editor.vimInitialised)
        assertFalse(fixture.editor.vimHasRelativeLineNumbersInstalled)
        assertFalse(VimShortcutKeyAction.instance in ActionUtil.getActions(fixture.editor.contentComponent))
      }
    } finally {
      // The plugin still counts as enabled here, so setEnabled(true) alone would do nothing
      VimPlugin.setEnabled(false)
      VimPlugin.setEnabled(true)
    }
  }
}
