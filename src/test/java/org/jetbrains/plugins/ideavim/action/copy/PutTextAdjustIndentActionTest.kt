/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.copy

import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test

class PutTextAdjustIndentActionTest : VimTestCase() {
  @Test
  fun `test close bracket p puts a line below with the indent of the current line`() {
    doTest(
      "jyyk]p",
      """
        |if x:
        |    ${c}a = 1
        |b = 2
      """.trimMargin(),
      """
        |if x:
        |    a = 1
        |    ${c}b = 2
        |b = 2
      """.trimMargin(),
    )
  }

  @Test
  fun `test close bracket capital P puts a line above with the indent of the current line`() {
    doTest(
      "jyyk]P",
      """
        |if x:
        |    ${c}a = 1
        |b = 2
      """.trimMargin(),
      """
        |if x:
        |    ${c}b = 2
        |    a = 1
        |b = 2
      """.trimMargin(),
    )
  }

  @Test
  fun `test open bracket p puts a line above with the indent of the current line`() {
    doTest(
      "yyj[p",
      """
        |${c}    a = 1
        |b = 2
      """.trimMargin(),
      """
        |    a = 1
        |${c}a = 1
        |b = 2
      """.trimMargin(),
    )
  }

  @Test
  fun `test close bracket p with a count adjusts every copy`() {
    doTest(
      "jyyk2]p",
      """
        |if x:
        |    ${c}a = 1
        |b = 2
      """.trimMargin(),
      """
        |if x:
        |    a = 1
        |    ${c}b = 2
        |    b = 2
        |b = 2
      """.trimMargin(),
    )
  }

  @Test
  fun `test close bracket p keeps the relative indent of the put lines`() {
    doTest(
      "2yy4j]p",
      """
        |${c}if y:
        |  c = 3
        |
        |end:
        |    a = 1
        |done
      """.trimMargin(),
      """
        |if y:
        |  c = 3
        |
        |end:
        |    a = 1
        |    ${c}if y:
        |      c = 3
        |done
      """.trimMargin(),
    )
  }

  @Test
  fun `test close bracket p leaves empty lines empty and does not go below column zero`() {
    doTest(
      "3yy3j]p",
      """
        |${c}    one
        |
        |  two
        |three
        |four
      """.trimMargin(),
      """
        |    one
        |
        |  two
        |three
        |${c}one
        |
        |two
        |four
      """.trimMargin(),
    )
  }

  @Test
  fun `test close bracket p with characterwise text puts after the caret`() {
    doTest(
      "yiwj]p",
      """
        |${c}foo
        |bar
      """.trimMargin(),
      """
        |foo
        |bfo${c}oar
      """.trimMargin(),
    )
  }
}
