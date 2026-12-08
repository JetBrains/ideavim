/*
 * Copyright 2003-2025 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.vimscript.model.functions.handlers.floatFunctions

import com.intellij.vim.annotations.VimscriptFunction
import com.maddyhome.idea.vim.api.ExecutionContext
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.ex.exExceptionMessage
import com.maddyhome.idea.vim.vimscript.model.VimLContext
import com.maddyhome.idea.vim.vimscript.model.datatypes.VimFloat
import com.maddyhome.idea.vim.vimscript.model.datatypes.VimInt
import com.maddyhome.idea.vim.vimscript.model.functions.UnaryFunctionHandler

@VimscriptFunction(name = "float2nr")
internal class Float2NrFunctionHandler : UnaryFunctionHandler<VimInt>() {
  override fun doFunction(
    arguments: Arguments,
    editor: VimEditor,
    context: ExecutionContext,
    vimContext: VimLContext,
  ): VimInt {
    val argument = arguments[0]
    return when (argument) {
      is VimFloat -> VimInt(float2nr(argument.value))
      is VimInt -> VimInt(argument.value)
      else -> throw exExceptionMessage("E808")
    }
  }

  /**
   * Vim truncates out of range values to `0x7fffffff` or `-0x7fffffff` (note: not `-0x80000000`), while NaN results
   * in `-0x80000000`. Kotlin's [Double.toInt] would return [Int.MIN_VALUE] for large negative values and 0 for NaN.
   */
  private fun float2nr(value: Double): Int = when {
    value.isNaN() -> Int.MIN_VALUE
    value <= -Int.MAX_VALUE.toDouble() -> -Int.MAX_VALUE
    else -> value.toInt()
  }
}
