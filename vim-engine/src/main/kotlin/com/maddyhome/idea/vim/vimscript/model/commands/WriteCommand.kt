/*
 * Copyright 2003-2023 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.vimscript.model.commands

import com.intellij.vim.annotations.ExCommand
import com.maddyhome.idea.vim.api.ExecutionContext
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.api.getText
import com.maddyhome.idea.vim.api.globalOptions
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.command.OperatorArguments
import com.maddyhome.idea.vim.ex.exExceptionMessage
import com.maddyhome.idea.vim.ex.ranges.Range
import com.maddyhome.idea.vim.ex.ranges.toTextRange
import com.maddyhome.idea.vim.vimscript.model.ExecutionResult

/**
 * see "h :write"
 */
@ExCommand(
  command = "w[rite]",
  fileArgument = true,
  shellCommandArgument = true,
  description = "Save the current file. With {file}, write [range] lines (default all lines) to {file}; use [!] to overwrite an existing file. With !{cmd}, pass those lines to {cmd} as its input and show its output."
)
data class WriteCommand(val range: Range, val modifier: CommandModifier, val argument: String) :
  Command.SingleExecution(range, modifier, argument) {

  override val argFlags: CommandHandlerFlags =
    flags(RangeFlag.RANGE_OPTIONAL, ArgumentFlag.ARGUMENT_OPTIONAL, Access.READ_ONLY)

  override fun processCommand(
    editor: VimEditor,
    context: ExecutionContext,
    operatorArguments: OperatorArguments,
  ): ExecutionResult {
    if (argument.isEmpty()) {
      injector.file.saveFile(editor, context)
      return ExecutionResult.Success
    }
    if (argument.startsWith('!')) {
      return writeToShellCommand(editor, context, argument.drop(1))
    }
    val path = injector.pathExpansion.expandPath(argument.trim(), editor)
    val fileExists = injector.file.findFile(path, context) != null
    if (modifier != CommandModifier.BANG && fileExists) {
      injector.messages.showMessage(editor, "E37: File exists")
      return ExecutionResult.Error
    }
    injector.file.createFile(path, context, getText(editor), editor)
    return ExecutionResult.Success
  }

  private fun writeToShellCommand(editor: VimEditor, context: ExecutionContext, command: String): ExecutionResult {
    if (command.isBlank()) {
      throw exExceptionMessage("E471")
    }
    val output = injector.processGroup.executeCommand(editor, command, getText(editor), null, injector.globalOptions())
    val outputPanel = injector.outputPanel.getOrCreate(editor, context)
    outputPanel.clearText()
    outputPanel.addText(output.orEmpty())
    val exitCode = injector.processGroup.lastExitCode
    if (exitCode != null && exitCode != 0) {
      outputPanel.addText("\nshell returned $exitCode")
      injector.messages.indicateError()
    }
    outputPanel.show(requireHitEnter = true)
    return ExecutionResult.Success
  }

  private fun getText(editor: VimEditor): String {
    if (range.size() != 0) {
      val tr = getLineRange(editor).toTextRange(editor)
      return editor.getText(tr.startOffset, tr.endOffset)
    }
    return editor.text().toString()
  }
}
