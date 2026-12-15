/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.change.change

import com.intellij.openapi.application.ApplicationManager
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test
import kotlin.test.assertTrue

class ChangeCharacterInlineFoldTest : VimTestCase() {
  private val fold = "<#(char *)__s#>"

  @Test
  fun `test r replaces a whole collapsed inline fold`() {
    configureWithCollapsedFold("snprintf( $c$fold, x );")

    typeText("rQ")

    assertState("snprintf( ${c}Q, x );")
    ApplicationManager.getApplication().invokeAndWait {
      assertTrue(fixture.editor.foldingModel.allFoldRegions.isEmpty(), "Replaced fold must not hide the new text")
    }
  }

  @Test
  fun `test r with count counts a collapsed inline fold as one character`() {
    configureWithCollapsedFold("snprintf( $c$fold, x );")

    typeText("3rQ")

    assertState("snprintf( QQ${c}Qx );")
  }

  @Test
  fun `test r with count does nothing when a collapsed inline fold ends the line too early`() {
    configureWithCollapsedFold("foo($c$fold\nbar\n")

    typeText("2rQ")

    assertState("foo($c$fold\nbar\n")
  }

  @Test
  fun `test undo restores a collapsed inline fold replaced by r`() {
    configureWithCollapsedFold("snprintf( $c$fold, x );")

    typeText("rQ" + "u")

    assertState("snprintf( $c$fold, x );")
  }

  @Test
  fun `test dot repeats r on the next collapsed inline fold`() {
    configureWithCollapsedFold("f( $c$fold, $fold );")

    typeText("rQ" + "lll" + ".")

    assertState("f( Q, ${c}Q );")
  }

  private fun configureWithCollapsedFold(text: String) {
    configureByText(text)
    val foldStarts = Regex.escape(fold).toRegex().findAll(fixture.editor.document.text).map { it.range.first }
    ApplicationManager.getApplication().invokeAndWait {
      val foldingModel = fixture.editor.foldingModel
      foldingModel.runBatchFoldingOperation {
        foldStarts.forEach { start ->
          foldingModel.addFoldRegion(start, start + fold.length, "(char *)__s")!!.isExpanded = false
        }
      }
    }
  }
}
