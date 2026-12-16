/*
 * Copyright 2003-2023 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.motion.text

import com.maddyhome.idea.vim.state.mode.Mode
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test

class MotionUnmatchedBraceOpenActionTest : VimTestCase() {
  @Test
  fun `test go to bracket`() {
    doTest(
      "[{",
      """
      int main() {
        $c
      }
      """.trimIndent(),
      """
      int main() $c{
        
      }
      """.trimIndent(),
      Mode.NORMAL(),
    )
  }

  @Test
  fun `test go to next bracket`() {
    doTest(
      "[{",
      """
      class Xxx {
        int main() {
          $c
        }
      }
      """.trimIndent(),
      """
      class Xxx {
        int main() $c{
          
        }
      }
      """.trimIndent(),
      Mode.NORMAL(),
    )
  }

  @Test
  fun `test go to next next bracket`() {
    doTest(
      "[{[{",
      """
      class Xxx {
        int main() {
          $c
        }
      }
      """.trimIndent(),
      """
      class Xxx $c{
        int main() {
          
        }
      }
      """.trimIndent(),
      Mode.NORMAL(),
    )
  }

  @Test
  fun `test go to next next bracket with count`() {
    doTest(
      "2[{",
      """
      class Xxx {
        int main() {
          $c
        }
      }
      """.trimIndent(),
      """
      class Xxx $c{
        int main() {
          
        }
      }
      """.trimIndent(),
      Mode.NORMAL(),
    )
  }

  @Test
  fun `test go to next next bracket with great count`() {
    doTest(
      "5[{",
      """
      class Xxx {
        int main() {
          $c
        }
      }
      """.trimIndent(),
      """
      class Xxx $c{
        int main() {
          
        }
      }
      """.trimIndent(),
      Mode.NORMAL(),
    )
  }

  @Test
  fun `test great count stops at outermost enclosing bracket after previous block`() {
    doTest(
      "99[{",
      """
      int a() {
        return 1;
      }

      int b() {
        if (x) {
          ${c}y();
        }
      }
      """.trimIndent(),
      """
      int a() {
        return 1;
      }

      int b() $c{
        if (x) {
          y();
        }
      }
      """.trimIndent(),
      Mode.NORMAL(),
    )
  }

  @Test
  fun `test no unmatched bracket before caret`() {
    doTest(
      "[{",
      """
      int a() {
        return 1;
      }
      ${c}int b;
      """.trimIndent(),
      """
      int a() {
        return 1;
      }
      ${c}int b;
      """.trimIndent(),
      Mode.NORMAL(),
    )
  }
}
