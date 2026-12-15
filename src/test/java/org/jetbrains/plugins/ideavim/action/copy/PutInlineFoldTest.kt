/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.copy

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.editor.FoldRegion
import com.maddyhome.idea.vim.api.globalOptions
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.options.OptionConstants
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test
import kotlin.test.assertFalse

class PutInlineFoldTest : VimTestCase() {
  private val fold = "<#(char *)__s#>"

  @Test
  fun `test p puts after a collapsed inline fold`() {
    val foldRegion = configureWithCollapsedFold("f( $c$fold, x );")
    setRegister('a', "XY")

    typeText("\"ap")

    assertState("f( ${fold}X${c}Y, x );")
    assertCollapsed(foldRegion)
  }

  @Test
  fun `test p with ideaput puts after a collapsed inline fold`() {
    injector.globalOptions().clipboard.prependValue(OptionConstants.clipboard_ideaput)
    val foldRegion = configureWithCollapsedFold("f( $c$fold, x );")
    setRegister('a', "XY")

    typeText("\"ap")

    assertState("f( ${fold}X${c}Y, x );")
    assertCollapsed(foldRegion)
  }

  @Test
  fun `test P puts before a collapsed inline fold`() {
    val foldRegion = configureWithCollapsedFold("f( $c$fold, x );")
    setRegister('a', "XY")

    typeText("\"aP")

    assertState("f( X${c}Y$fold, x );")
    assertCollapsed(foldRegion)
  }

  private fun configureWithCollapsedFold(text: String): FoldRegion {
    configureByText(text)
    val foldStart = fixture.editor.document.text.indexOf(fold)
    lateinit var foldRegion: FoldRegion
    ApplicationManager.getApplication().invokeAndWait {
      val foldingModel = fixture.editor.foldingModel
      foldingModel.runBatchFoldingOperation {
        foldRegion = foldingModel.addFoldRegion(foldStart, foldStart + fold.length, "(char *)__s")!!
        foldRegion.isExpanded = false
      }
    }
    return foldRegion
  }

  private fun assertCollapsed(foldRegion: FoldRegion) {
    ApplicationManager.getApplication().invokeAndWait {
      assertFalse(foldRegion.isExpanded, "Fold must stay collapsed")
    }
  }
}
