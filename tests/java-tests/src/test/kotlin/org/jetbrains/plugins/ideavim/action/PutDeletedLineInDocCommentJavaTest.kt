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

class PutDeletedLineInDocCommentJavaTest : VimJavaTestCase() {
  @Test
  fun `test put of a deleted line in a doc comment does not join the next line`() {
    configureByJavaText(
      """
        class A {
            /**
             * alpha
             * beta
             * ${c}charley
             * delta
             * echo
             */
            void f() {}
        }
      """.trimIndent(),
    )
    typeText("dd", "p")
    assertState(
      """
        class A {
            /**
             * alpha
             * beta
             * delta
             ${c}* charley
             * echo
             */
            void f() {}
        }
      """.trimIndent(),
    )
  }
}
