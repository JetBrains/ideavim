/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.vimscript.model.commands

import com.intellij.vim.annotations.ExCommand
import com.maddyhome.idea.vim.api.ExecutionContext
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.command.OperatorArguments
import com.maddyhome.idea.vim.ex.ranges.Range
import com.maddyhome.idea.vim.vimscript.model.ExecutionResult

/**
 * see "h :file"
 */
@ExCommand(
  command = "fin[d]",
  fileArgument = true,
  description = "Find {file} in the project and open it. Without an argument, open the IDE's Go to File popup."
)
data class FindFileCommand(val range: Range, val modifier: CommandModifier, val argument: String) :
  Command.SingleExecution(range, modifier, argument) {

  override val argFlags: CommandHandlerFlags =
    flags(RangeFlag.RANGE_FORBIDDEN, ArgumentFlag.ARGUMENT_OPTIONAL, Access.READ_ONLY)

  override fun processCommand(
    editor: VimEditor,
    context: ExecutionContext,
    operatorArguments: OperatorArguments,
  ): ExecutionResult {
    val arg = argument
    if (arg.isNotEmpty()) {
      val errorMessage = injector.file.openFile(arg, context)
      if (errorMessage != null) {
        injector.messages.showMessage(editor, errorMessage)
        return ExecutionResult.Error
      }
      injector.jumpService.saveJumpLocation(editor)
      return ExecutionResult.Success
    }

    injector.application.invokeLater {
      injector.actionExecutor.executeAction(
        editor,
        name = "GotoFile",
        context = context
      )
    }

    return ExecutionResult.Success
  }
}
