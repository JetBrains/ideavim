/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action

import org.jetbrains.plugins.ideavim.VimJavaTestCase
import org.junit.jupiter.api.Test

class PutLineInDocCommentJavaTest : VimJavaTestCase() {
  @Test
  fun `test put of a yanked line in a doc comment keeps the following line intact`() {
    configureByJavaText(
      """
        class A {
            /**
             * @param a
             * ${c}@param b
             * @param c
             */
            void f(int a, int b, int c) {}
        }
      """.trimIndent(),
    )
    typeText("yyp")
    assertState(
      """
        class A {
            /**
             * @param a
             * @param b
             ${c}* @param b
             * @param c
             */
            void f(int a, int b, int c) {}
        }
      """.trimIndent(),
    )
  }
}
