/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.motion.leftright

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.editor.FoldRegion
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class MotionHorizontalInlineFoldTest : VimTestCase() {
  private val text = "snprintf( <#(char *)__s#>, <#(size_t)__maxlen#> );"
  private val foldStart = text.indexOf("<#")
  private val foldEnd = text.indexOf("#>") + 2

  @Test
  fun `test l steps over a collapsed inline fold`() {
    val fold = configureWithCollapsedFold(caretOffset = foldStart - 1)

    typeText("l")
    assertCaretAt(foldStart, fold)

    typeText("l")
    assertCaretAt(foldEnd, fold)
  }

  @Test
  fun `test h steps over a collapsed inline fold`() {
    val fold = configureWithCollapsedFold(caretOffset = foldEnd)

    typeText("h")
    assertCaretAt(foldStart, fold)

    typeText("h")
    assertCaretAt(foldStart - 1, fold)
  }

  @Test
  fun `test count of l counts a collapsed inline fold as one character`() {
    val fold = configureWithCollapsedFold(caretOffset = foldStart - 1)

    typeText("3l")
    assertCaretAt(foldEnd + 1, fold)
  }

  @Test
  fun `test right arrow in Insert mode steps over a collapsed inline fold`() {
    val fold = configureWithCollapsedFold(caretOffset = foldStart)

    typeText("i<Right>")
    assertCaretAt(foldEnd, fold)
  }

  @Test
  fun `test left arrow in Insert mode steps over a collapsed inline fold`() {
    val fold = configureWithCollapsedFold(caretOffset = foldEnd)

    typeText("i<Left>")
    assertCaretAt(foldStart, fold)
  }

  @Test
  fun `test l does not enter a collapsed inline fold at the end of the line`() {
    configureByText("foo$c(<#x#>\nbar\n")
    val lineFoldStart = "foo(".length
    val fold = addCollapsedFold(lineFoldStart, "foo(<#x#>".length, "x")

    typeText("l")
    assertCaretAt(lineFoldStart, fold)

    typeText("l")
    assertCaretAt(lineFoldStart, fold)
  }

  @Test
  fun `test l still opens a collapsed fold spanning several lines`() {
    val blockText = "{\n  body\n}"
    configureByText("${c}a$blockText\n")
    val fold = addCollapsedFold(1, 1 + blockText.length, "{...}")

    typeText("l")
    assertCaretAt(1, fold, expanded = true)
  }

  private fun configureWithCollapsedFold(caretOffset: Int): FoldRegion {
    configureByText(text.substring(0, caretOffset) + c + text.substring(caretOffset))
    return addCollapsedFold(foldStart, foldEnd, "(char *)__s")
  }

  private fun addCollapsedFold(startOffset: Int, endOffset: Int, placeholder: String): FoldRegion {
    lateinit var fold: FoldRegion
    ApplicationManager.getApplication().invokeAndWait {
      val foldingModel = fixture.editor.foldingModel
      foldingModel.runBatchFoldingOperation {
        fold = foldingModel.addFoldRegion(startOffset, endOffset, placeholder)!!
        fold.isExpanded = false
      }
    }
    return fold
  }

  private fun assertCaretAt(offset: Int, fold: FoldRegion, expanded: Boolean = false) {
    ApplicationManager.getApplication().invokeAndWait {
      assertEquals(offset, fixture.editor.caretModel.offset)
      assertEquals(expanded, fold.isExpanded, "Fold expanded state")
    }
  }
}
