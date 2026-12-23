/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.change.insert

import com.intellij.ide.highlighter.XmlFileType
import com.intellij.openapi.ide.CopyPasteManager
import com.maddyhome.idea.vim.state.mode.Mode
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test
import java.awt.datatransfer.StringSelection

class InsertRegisterActionTest : VimTestCase() {
  @Test
  fun `test insert register with xml tag does not add closing tags`() {
    doTest(
      "yatGi<C-R>\"",
      """
        |${c}<foo>
        |<bar>test</bar>
        |</foo>
        |
      """.trimMargin(),
      """
        |<foo>
        |<bar>test</bar>
        |</foo>
        |<foo>
        |<bar>test</bar>
        |</foo>$c
      """.trimMargin(),
      Mode.INSERT,
      XmlFileType.INSTANCE,
    )
  }

  @Test
  fun `test inserting Python class from clipboard preserves method parameters`() {
    val code = """
      |class Example:
      |    def method(self):
      |        pass
      |
      |    def other(self, value):
      |        return value
    """.trimMargin()
    configureByText(c)
    CopyPasteManager.getInstance().setContents(StringSelection(code))

    typeText("i<C-R>+")

    assertState("$code$c")
  }
}
