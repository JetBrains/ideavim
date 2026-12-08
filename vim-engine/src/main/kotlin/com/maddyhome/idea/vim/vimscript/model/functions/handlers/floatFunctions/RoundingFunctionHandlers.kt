/*
 * Copyright 2003-2025 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.vimscript.model.functions.handlers.floatFunctions

import com.intellij.vim.annotations.VimscriptFunction
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.sign
import kotlin.math.truncate

@VimscriptFunction("ceil")
internal class CeilFunctionHandler : UnaryFloatFunctionHandlerBase() {
  override fun invoke(argument: Double) = ceil(argument)
}

@VimscriptFunction("floor")
internal class FloorFunctionHandler : UnaryFloatFunctionHandlerBase() {
  override fun invoke(argument: Double) = floor(argument)
}

@VimscriptFunction("round")
internal class RoundFunctionHandler : UnaryFloatFunctionHandlerBase() {
  // Vim uses C's round(), which rounds halfway cases away from zero. kotlin.math.round does bankers' rounding.
  // Note that floor(x + 0.5) is not a correct implementation: the addition itself can round up, e.g. for
  // 0.49999999999999994 or for odd integers above 2^52. Comparing the (exact) fractional part avoids this.
  override fun invoke(argument: Double): Double {
    val truncated = truncate(argument)
    return if (abs(argument - truncated) >= 0.5) truncated + sign(argument) else truncated
  }
}

@VimscriptFunction("trunc")
internal class TruncFunctionHandler : UnaryFloatFunctionHandlerBase() {
  override fun invoke(argument: Double) = truncate(argument)
}
