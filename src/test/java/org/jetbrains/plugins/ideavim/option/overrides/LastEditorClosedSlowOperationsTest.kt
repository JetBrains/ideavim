/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.option.overrides

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.ComponentManagerEx
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.impl.FileEditorManagerImpl
import com.intellij.openapi.util.registry.Registry
import com.intellij.util.SlowOperations
import com.intellij.platform.util.coroutines.childScope
import com.intellij.testFramework.fixtures.CodeInsightTestFixture
import com.intellij.testFramework.fixtures.IdeaTestFixtureFactory
import com.intellij.testFramework.replaceService
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.jetbrains.plugins.ideavim.waitUntil
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInfo

/**
 * VIM-3658: closing the last editor copies its options to the fallback window, and 'textwidth' looks up the document
 * language to do that. The call is wrapped in a known issue section, which mutes the slow operations assertion, so
 * enable it for the test. Unit tests allow slow operations unless they are explicitly forbidden.
 */
@TestWithoutNeovim(reason = SkipNeovimReason.NOT_VIM_TESTING)
class LastEditorClosedSlowOperationsTest : VimTestCase() {
  private lateinit var fileEditorManager: FileEditorManagerImpl

  @BeforeEach
  override fun setUp(testInfo: TestInfo) {
    super.setUp(testInfo)

    fileEditorManager = FileEditorManagerImpl(
      fixture.project,
      (fixture.project as ComponentManagerEx).getCoroutineScope().childScope(name = "LastEditorClosedSlowOperationsTest")
    )
    fixture.project.replaceService(FileEditorManager::class.java, fileEditorManager, fixture.testRootDisposable)
    System.setProperty(SlowOperations.FORBID_SLOW_OPS_PROPERTY, "true")
    configureByText("\n")
  }

  @AfterEach
  fun clearForbidSlowOps() {
    System.clearProperty(SlowOperations.FORBID_SLOW_OPS_PROPERTY)
  }

  override fun createFixture(factory: IdeaTestFixtureFactory): CodeInsightTestFixture {
    val fixture = factory.createFixtureBuilder("IdeaVim").fixture
    return factory.createCodeInsightFixture(fixture)
  }

  @Test
  fun `test closing the last editor does not run slow operations on the EDT`() {
    Registry.get("ide.slow.operations.assertion.known-issues").setValue(true, fixture.testRootDisposable)

    val virtualFile = fixture.editor.virtualFile!!
    ApplicationManager.getApplication().invokeAndWait {
      fileEditorManager.closeFile(virtualFile)
    }
    waitUntil { fileEditorManager.openFiles.isEmpty() }

    assertPluginError(false)
  }
}
