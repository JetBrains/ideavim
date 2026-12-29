/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.extension.hints

import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test

class VimEverywhereEnablingTest : VimTestCase() {
  @Test
  fun `test VimEverywhere extension class is found when it is enabled`() {
    configureByText("Hello World")
    enableExtensions("VimEverywhere")
    typeText(":set VimEverywhere?<CR>")
    assertExOutput("  VimEverywhere")
  }
}
