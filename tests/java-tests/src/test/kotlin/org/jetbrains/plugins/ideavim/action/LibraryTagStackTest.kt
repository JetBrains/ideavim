/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.testFramework.fixtures.CodeInsightTestFixture
import com.intellij.testFramework.fixtures.IdeaTestFixtureFactory
import com.intellij.testFramework.fixtures.impl.LightTempDirTestFixtureImpl
import com.maddyhome.idea.vim.api.injector
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimJavaTestCase
import org.jetbrains.plugins.ideavim.waitUntil
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/**
 * VIM-1443: `<C-T>` has to return through every `<C-]>` made inside library classes, not only through the ones made in
 * the project's own sources.
 */
@TestWithoutNeovim(SkipNeovimReason.ACTION_COMMAND)
class LibraryTagStackTest : VimJavaTestCase() {
  override fun createFixture(factory: IdeaTestFixtureFactory): CodeInsightTestFixture {
    val fixture = factory.createLightFixtureBuilder(WITH_REAL_JDK, "IdeaVim").fixture
    return factory.createCodeInsightFixture(fixture, LightTempDirTestFixtureImpl(true))
  }

  @Test
  fun `test ctrl-t walks back through tag jumps made inside library classes`() {
    configureByJavaText(
      """
      import java.util.*;

      class Foo {
          void bar(List<String> list) {
              Collections.${c}sort(list);
          }
      }
      """.trimIndent(),
    )

    typeText("<C-]>")
    waitForSelectedFile("Collections")

    moveCaretInSelectedEditor("list.sort(")
    typeInSelectedEditor("<C-]>")
    waitForSelectedFile("List")

    typeInSelectedEditor("<C-T>")
    waitForSelectedFile("Collections")

    typeInSelectedEditor("<C-T>")
    waitForSelectedFile(fixture.file.virtualFile.nameWithoutExtension)
    assertPosition(4, 20)
  }

  private fun waitForSelectedFile(name: String) {
    waitUntil(10_000) { selectedFileName() == name }
    assertEquals(name, selectedFileName())
  }

  private fun selectedFileName(): String? {
    var name: String? = null
    ApplicationManager.getApplication().invokeAndWait {
      name = FileEditorManager.getInstance(fixture.project).selectedEditor?.file?.nameWithoutExtension
    }
    return name
  }

  private fun typeInSelectedEditor(keys: String) {
    ApplicationManager.getApplication().invokeAndWait {
      val editor = FileEditorManager.getInstance(fixture.project).selectedTextEditor!!
      typeText(editor, injector.parser.parseKeys(keys))
    }
  }

  private fun moveCaretInSelectedEditor(call: String) {
    ApplicationManager.getApplication().invokeAndWait {
      val editor = FileEditorManager.getInstance(fixture.project).selectedTextEditor!!
      editor.caretModel.moveToOffset(editor.document.text.indexOf(call) + "list.".length)
    }
  }
}
