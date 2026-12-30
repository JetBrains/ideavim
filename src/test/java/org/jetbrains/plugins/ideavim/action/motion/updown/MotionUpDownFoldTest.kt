/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.motion.updown

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.editor.FoldRegion
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class MotionUpDownFoldTest : VimTestCase() {
  private val foldedText = "    test1\n    test2\n    test3"

  @ParameterizedTest
  @ValueSource(strings = ["j", "<Down>", "gj", "g<Down>", "+", "<CR>", "2_"])
  fun `test moving down onto a collapsed fold keeps it closed`(keys: String) {
    configureByText("#if$c 0\n$foldedText\n#endif\n")
    val fold = collapseFoldedText()

    typeText(keys)

    assertCaretAtClosedFold(fold)
  }

  @ParameterizedTest
  @ValueSource(strings = ["k", "<Up>", "gk", "g<Up>", "-"])
  fun `test moving up onto a collapsed fold keeps it closed`(keys: String) {
    configureByText("#if 0\n$foldedText\n#en${c}dif\n")
    val fold = collapseFoldedText()

    typeText(keys)

    assertCaretAtClosedFold(fold)
  }

  @ParameterizedTest
  @ValueSource(strings = ["jj", "gjgj"])
  fun `test moving down over a collapsed fold keeps it closed and keeps the column`(keys: String) {
    configureByText("#if$c 0\n$foldedText\n#endif\n")
    val fold = collapseFoldedText()

    typeText(keys)

    assertState("#if 0\n$foldedText\n#en${c}dif\n")
    assertFoldClosed(fold)
  }

  private fun collapseFoldedText(): FoldRegion {
    lateinit var fold: FoldRegion
    ApplicationManager.getApplication().invokeAndWait {
      val editor = fixture.editor
      val foldStart = editor.document.text.indexOf(foldedText)
      editor.foldingModel.runBatchFoldingOperation {
        fold = editor.foldingModel.addFoldRegion(foldStart, foldStart + foldedText.length, "...")!!
        fold.isExpanded = false
      }
    }
    return fold
  }

  private fun assertCaretAtClosedFold(fold: FoldRegion) {
    assertFoldClosed(fold)
    ApplicationManager.getApplication().invokeAndWait {
      assertEquals(fold.startOffset, fixture.editor.caretModel.offset)
    }
  }

  private fun assertFoldClosed(fold: FoldRegion) {
    ApplicationManager.getApplication().invokeAndWait {
      assertFalse(fold.isExpanded, "Fold should stay closed")
    }
  }
}
