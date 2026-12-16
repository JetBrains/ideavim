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
import com.maddyhome.idea.vim.vimscript.model.CommandLineVimLContext
import com.maddyhome.idea.vim.vimscript.model.ExecutionResult
import com.maddyhome.idea.vim.vimscript.services.VimRcService
import kotlin.io.path.Path

/**
 * @author vlan
 * see "h :source"
 */
@ExCommand(command = "so[urce]", description = "Read and execute Ex commands from the file {file}.", fileArgument = true)
data class SourceCommand(val range: Range, val modifier: CommandModifier, val argument: String) :
  Command.SingleExecution(range, modifier, argument) {

  override val argFlags: CommandHandlerFlags =
    flags(RangeFlag.RANGE_FORBIDDEN, ArgumentFlag.ARGUMENT_REQUIRED, Access.READ_ONLY)

  override fun processCommand(
    editor: VimEditor,
    context: ExecutionContext,
    operatorArguments: OperatorArguments,
  ): ExecutionResult {
    val path = injector.pathExpansion.expandPath(argument.trim(), editor)
    val file = Path(path)
    injector.vimscriptExecutor.executeFile(
      file,
      editor,
      VimRcService.isIdeaVimRcFile(file),
      vimContext.getFirstParentContext() is CommandLineVimLContext
    )

    injector.statisticsService.addSourcedFile(path)
    return ExecutionResult.Success
  }
}
