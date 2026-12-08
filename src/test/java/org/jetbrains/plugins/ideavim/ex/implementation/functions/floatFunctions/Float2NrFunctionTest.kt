/*
 * Copyright 2003-2025 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.ex.implementation.functions.floatFunctions

import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInfo

class Float2NrFunctionTest : VimTestCase() {
  @BeforeEach
  override fun setUp(testInfo: TestInfo) {
    super.setUp(testInfo)
    configureByText("\n")
  }

  @Test
  fun `test float2nr returns integer value for integer`() {
    assertCommandOutput("echo float2nr(42)", "42")
  }

  @Test
  fun `test float2nr returns integer value for float`() {
    assertCommandOutput(
      "echo float2nr(3.95) float2nr(-23.45) float2nr(1.0e100) float2nr(-1.0e150) float2nr(1.0e-100)",
      "3 -23 2147483647 -2147483647 0"
    )
  }

  // Vim's docs: out of range values are truncated to 0x7fffffff or -0x7fffffff, and NaN results in -0x80000000.
  // Previously, negative infinity returned -2147483648 and NaN returned 0
  @Test
  fun `test float2nr with infinity and NaN`() {
    assertCommandOutput(
      "echo float2nr(1.0/0.0) float2nr(-1.0/0.0) float2nr(0.0/0.0)",
      "2147483647 -2147483647 -2147483648"
    )
  }

  @Test
  fun `test float2nr with string causes errors`() {
    enterCommand("echo float2nr('1.0')")
    assertPluginError(true)
    assertPluginErrorMessage("E808: Number or Float required")
  }

  @Test
  fun `test float2nr with invalid string causes errors`() {
    enterCommand("echo float2nr('cheese')")
    assertPluginError(true)
    assertPluginErrorMessage("E808: Number or Float required")
  }

  @Test
  fun `test float2nr with list causes errors`() {
    enterCommand("echo float2nr([1.0])")
    assertPluginError(true)
    assertPluginErrorMessage("E808: Number or Float required")
  }

  @Test
  fun `test float2nr with dictionary causes errors`() {
    enterCommand("echo float2nr({1: 1.0})")
    assertPluginError(true)
    assertPluginErrorMessage("E808: Number or Float required")
  }
}
