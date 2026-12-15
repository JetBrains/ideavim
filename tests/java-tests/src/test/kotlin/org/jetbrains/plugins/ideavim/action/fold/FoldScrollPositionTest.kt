/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.fold

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.editor.LogicalPosition
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class FoldScrollPositionTest : FoldActionTestBase() {

  @TestWithoutNeovim(SkipNeovimReason.FOLDING)
  @Test
  fun `test zc keeps top line when caret is below fold start`() {
    configureByMethods()
    setPositionAndScroll(methodStart(36), methodStart(37) + 2)

    typeText("zc")

    assertTopLogicalLine(methodStart(36))
  }

  @TestWithoutNeovim(SkipNeovimReason.FOLDING)
  @Test
  fun `test za keeps top line when closing fold`() {
    configureByMethods()
    setPositionAndScroll(methodStart(36), methodStart(37) + 2)

    typeText("za")

    assertTopLogicalLine(methodStart(36))
  }

  @TestWithoutNeovim(SkipNeovimReason.FOLDING)
  @Test
  fun `test zC keeps top line when caret is below fold start`() {
    configureByMethods()
    setPositionAndScroll(methodStart(36), methodStart(37) + 2)

    typeText("zC")

    assertTopLogicalLine(methodStart(36))
  }

  @TestWithoutNeovim(SkipNeovimReason.FOLDING)
  @Test
  fun `test zA keeps top line when closing fold`() {
    configureByMethods()
    setPositionAndScroll(methodStart(36), methodStart(37) + 2)

    typeText("zA")

    assertTopLogicalLine(methodStart(36))
  }

  @TestWithoutNeovim(SkipNeovimReason.FOLDING)
  @Test
  fun `test zo after zc keeps top line`() {
    configureByMethods()
    setPositionAndScroll(methodStart(36), methodStart(37) + 2)
    typeText("zc")

    typeText("zo")

    assertTopLogicalLine(methodStart(36))
  }

  @TestWithoutNeovim(SkipNeovimReason.FOLDING)
  @Test
  fun `test zM moves top line to start of fold containing it`() {
    configureByMethods()
    setPositionAndScroll(methodStart(37) + 3, methodStart(39) + 2)

    typeText("zM")

    assertTopLogicalLine(methodStart(37))
  }

  @TestWithoutNeovim(SkipNeovimReason.FOLDING)
  @Test
  fun `test zR keeps top line`() {
    configureByMethods()
    setPositionAndScroll(methodStart(36), methodStart(37) + 2)
    typeText("zM")

    typeText("zR")

    assertTopLogicalLine(methodStart(36))
  }

  @TestWithoutNeovim(SkipNeovimReason.FOLDING)
  @Test
  fun `test zc does not scroll to caret outside window when fold is already closed`() {
    configureByMethods()
    setPositionAndScroll(methodStart(36), methodStart(37) + 2)
    typeText("zc")
    scrollWithoutMovingCaret(methodStart(60))

    typeText("zc")

    assertTopLogicalLine(methodStart(60))
  }

  @TestWithoutNeovim(SkipNeovimReason.FOLDING)
  @Test
  fun `test zc does not scroll when top line stays visible`() {
    configureByMethods()
    setPositionAndScroll(methodStart(36), methodStart(37) + 2)
    val scrolledTo = mutableListOf<Int>()
    fixture.editor.scrollingModel.addVisibleAreaListener({ if (it.newRectangle.y != it.oldRectangle?.y) scrolledTo += it.newRectangle.y }, fixture.testRootDisposable)

    typeText("zc")

    assertEquals(emptyList<Int>(), scrolledTo)
  }

  private fun configureByMethods() {
    val text = buildString {
      appendLine("class Foo {")
      repeat(80) { i ->
        appendLine("    void m$i() {")
        repeat(5) { appendLine("        System.out.println($i);") }
        appendLine("    }")
        appendLine()
      }
      appendLine("}")
    }
    configureByJavaText(text)
    updateFoldRegions()
  }

  private fun scrollWithoutMovingCaret(topLogicalLine: Int) {
    ApplicationManager.getApplication().invokeAndWait {
      val editor = fixture.editor
      editor.scrollingModel.scrollVertically(editor.logicalPositionToXY(LogicalPosition(topLogicalLine, 0)).y)
    }
  }

  private fun methodStart(index: Int) = 1 + 8 * index
}
