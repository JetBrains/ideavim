/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.change

import com.intellij.openapi.application.ApplicationManager
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test

class OperatorInlineFoldTest : VimTestCase() {
  private val fold = "<#XYZ#>"

  @Test
  fun `test dl before a collapsed inline fold deletes only the character`() {
    configureWithCollapsedFold("aa$c $fold bb")

    typeText("dl")

    assertState("aa$c$fold bb")
  }

  @Test
  fun `test dl after a collapsed inline fold deletes only the character`() {
    configureWithCollapsedFold("aa $fold ${c}bb")

    typeText("dl")

    assertState("aa $fold ${c}b")
  }

  @Test
  fun `test dw before a collapsed inline fold deletes only the word`() {
    configureWithCollapsedFold("${c}aa $fold bb")

    typeText("dw")

    assertState("$c$fold bb")
  }

  @Test
  fun `test diw after a collapsed inline fold deletes only the word`() {
    configureWithCollapsedFold("aa $fold ${c}bb cc")

    typeText("diw")

    assertState("aa $fold $c cc")
  }

  @Test
  fun `test cw on a collapsed inline fold changes the whole fold`() {
    configureWithCollapsedFold("aa $c$fold bb")

    typeText("cwQ<Esc>")

    assertState("aa ${c}Q bb")
  }

  @Test
  fun `test de ending in a collapsed inline fold deletes the whole fold`() {
    configureWithCollapsedFold("aa$c $fold bb")

    typeText("de")

    assertState("aa$c bb")
  }

  @Test
  fun `test insert mode CTRL-W after a collapsed inline fold deletes the whole fold`() {
    configureWithCollapsedFold("aa $fold${c} bb")

    typeText("i<C-W><Esc>")

    assertState("aa$c  bb")
  }

  private fun configureWithCollapsedFold(text: String) {
    configureByText(text)
    val foldStart = fixture.editor.document.text.indexOf(fold)
    ApplicationManager.getApplication().invokeAndWait {
      val foldingModel = fixture.editor.foldingModel
      foldingModel.runBatchFoldingOperation {
        foldingModel.addFoldRegion(foldStart, foldStart + fold.length, "XYZ")!!.isExpanded = false
      }
    }
  }
}
