/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.motion.updown

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.editor.ex.util.EditorUtil
import com.intellij.testFramework.EditorTestUtil
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test

@TestWithoutNeovim(SkipNeovimReason.SEE_DESCRIPTION, "Soft wraps are set up through the IntelliJ test framework")
class MotionUpDownSoftWrapTest : VimTestCase() {
  private fun configureWrapped(text: String, wrapAfterColumns: Int = 11) {
    configureByText(text)
    ApplicationManager.getApplication().invokeAndWait {
      val charWidth = EditorUtil.getPlainSpaceWidth(fixture.editor)
      EditorTestUtil.configureSoftWraps(fixture.editor, wrapAfterColumns * charWidth + 1, 1000, charWidth, false)
    }
  }

  @Test
  fun `test j moves to next buffer line over wrapped line`() {
    configureWrapped(
      """
        01${c}23456789abcdefghijABCDE
        0123456789abcdefghijABCDE
      """.trimIndent(),
    )
    typeText("j")
    assertState(
      """
        0123456789abcdefghijABCDE
        01${c}23456789abcdefghijABCDE
      """.trimIndent(),
    )
  }

  @Test
  fun `test k moves to previous buffer line over wrapped line`() {
    configureWrapped(
      """
        0123456789abcdefghijABCDE
        01${c}23456789abcdefghijABCDE
      """.trimIndent(),
    )
    typeText("k")
    assertState(
      """
        01${c}23456789abcdefghijABCDE
        0123456789abcdefghijABCDE
      """.trimIndent(),
    )
  }

  @Test
  fun `test j with count counts buffer lines`() {
    configureWrapped(
      """
        01${c}23456789abcdefghijABCDE
        0123456789abcdefghijABCDE
        0123456789abcdefghijABCDE
      """.trimIndent(),
    )
    typeText("2j")
    assertState(
      """
        0123456789abcdefghijABCDE
        0123456789abcdefghijABCDE
        01${c}23456789abcdefghijABCDE
      """.trimIndent(),
    )
  }

  @Test
  fun `test Down moves to next buffer line over wrapped line`() {
    configureWrapped(
      """
        01${c}23456789abcdefghijABCDE
        0123456789abcdefghijABCDE
      """.trimIndent(),
    )
    typeText("<Down>")
    assertState(
      """
        0123456789abcdefghijABCDE
        01${c}23456789abcdefghijABCDE
      """.trimIndent(),
    )
  }

  @Test
  fun `test j after dollar moves to end of next wrapped line`() {
    configureWrapped(
      """
        01${c}23456789abcdefghijABCDE
        0123456789abcdefghijABCDEFG
      """.trimIndent(),
    )
    typeText("\$j")
    assertState(
      """
        0123456789abcdefghijABCDE
        0123456789abcdefghijABCDEF${c}G
      """.trimIndent(),
    )
  }

  @Test
  fun `test gj still moves by display line`() {
    configureWrapped(
      """
        01${c}23456789abcdefghijABCDE
        0123456789abcdefghijABCDE
      """.trimIndent(),
    )
    typeText("gj")
    assertState(
      """
        0123456789a${c}bcdefghijABCDE
        0123456789abcdefghijABCDE
      """.trimIndent(),
    )
  }

  @Test
  fun `test tilde on visual block spanning wrapped lines changes only block columns`() {
    configureWrapped(
      """
        ${c}abcdefghijklmnopqrstuvwxy
        abcdefghijklmnopqrstuvwxy
        abcdefghijklmnopqrstuvwxy
        abcdefghijklmnopqrstuvwxy
      """.trimIndent(),
    )
    typeText("<C-V>3l2j~")
    assertState(
      """
        ${c}ABCDefghijklmnopqrstuvwxy
        ABCDefghijklmnopqrstuvwxy
        ABCDefghijklmnopqrstuvwxy
        abcdefghijklmnopqrstuvwxy
      """.trimIndent(),
    )
  }

  @Test
  fun `test j moves over collapsed fold as one line`() {
    configureWrapped(
      """
        01${c}23456789abcdefghijABCDE
        folded one
        folded two
        0123456789abcdefghijABCDE
      """.trimIndent(),
    )
    ApplicationManager.getApplication().invokeAndWait {
      val document = fixture.editor.document
      fixture.editor.foldingModel.runBatchFoldingOperation {
        fixture.editor.foldingModel
          .addFoldRegion(document.getLineStartOffset(1), document.getLineEndOffset(2), "...")!!
          .isExpanded = false
      }
    }
    typeText("2j")
    assertState(
      """
        0123456789abcdefghijABCDE
        folded one
        folded two
        01${c}23456789abcdefghijABCDE
      """.trimIndent(),
    )
  }

  @Test
  fun `test repeated k does not get stuck on wrapped line with deep indent`() {
    configureWrapped(
      """
        a
        b
                    call(ABCDEFGH, ABCDEFGH,
                                   ${c})
      """.trimIndent(),
      wrapAfterColumns = 30,
    )
    typeText("%%")
    typeText("k")
    typeText("k")
    typeText("k")
    assertState(
      """
        ${c}a
        b
                    call(ABCDEFGH, ABCDEFGH,
                                   )
      """.trimIndent(),
    )
  }
}
