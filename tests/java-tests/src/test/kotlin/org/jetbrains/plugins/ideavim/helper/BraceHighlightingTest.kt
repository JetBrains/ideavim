/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.helper

import com.intellij.codeInsight.highlighting.BraceMatchingUtil
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.editor.ex.EditorSettingsExternalizable
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimJavaTestCase
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class BraceHighlightingTest : VimJavaTestCase() {
  private val code = "class A { void f() { if (true)$c{ } } }"

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `test block caret highlights brace under caret`() {
    configureByJavaText(code)
    assertHighlightedBraceIsUnderCaret()
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `test block caret highlights brace under caret after leaving insert mode`() {
    configureByJavaText(code)
    typeText("a", "<Esc>")
    assertHighlightedBraceIsUnderCaret()
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `test bar caret highlights brace before caret`() {
    configureByJavaText(code)
    typeText("i")
    assertHighlightedBraceIsBeforeCaret()
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `test IDE block caret option highlights brace under caret in insert mode`() {
    configureByJavaText(code)
    typeText("i")
    val ideSettings = EditorSettingsExternalizable.getInstance()
    try {
      ideSettings.isBlockCursor = true
      assertHighlightedBraceIsUnderCaret()
    } finally {
      ideSettings.isBlockCursor = false
    }
    assertHighlightedBraceIsBeforeCaret()
  }

  private fun assertHighlightedBraceIsUnderCaret() = assertHighlightedBraceAt { it }

  private fun assertHighlightedBraceIsBeforeCaret() = assertHighlightedBraceAt { it - 1 }

  private fun assertHighlightedBraceAt(expectedOffset: (caretOffset: Int) -> Int) {
    ApplicationManager.getApplication().invokeAndWait {
      val context = BraceMatchingUtil.computeHighlightingAndNavigationContext(fixture.editor, fixture.file)
      assertEquals(expectedOffset(fixture.caretOffset), context?.currentBraceOffset)
    }
  }
}
