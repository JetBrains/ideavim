/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.vimscript.model.commands

import com.intellij.vim.annotations.ExCommand
import com.maddyhome.idea.vim.KeyHandler
import com.maddyhome.idea.vim.api.ExecutionContext
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.command.OperatorArguments
import com.maddyhome.idea.vim.ex.exExceptionMessage
import com.maddyhome.idea.vim.ex.ranges.Range
import com.maddyhome.idea.vim.key.CurrentWindowKeySender
import com.maddyhome.idea.vim.key.KeySource
import com.maddyhome.idea.vim.state.mode.Mode
import com.maddyhome.idea.vim.vimscript.model.ExecutionResult
import javax.swing.KeyStroke

@ExCommand(command = "winc[md]", description = "Execute the window command CTRL-W [count] {arg}.")
data class WincmdCommand(val range: Range, val modifier: CommandModifier, val argument: String) :
  Command.SingleExecution(range, modifier, argument) {

  override val argFlags: CommandHandlerFlags =
    flags(RangeFlag.RANGE_OPTIONAL, ArgumentFlag.ARGUMENT_REQUIRED, Access.READ_ONLY)

  override fun processCommand(
    editor: VimEditor,
    context: ExecutionContext,
    operatorArguments: OperatorArguments,
  ): ExecutionResult {
    val match = ARGUMENT.matchEntire(argument.trimStart()) ?: throw exExceptionMessage("E474")
    val count = if (isRangeSpecified()) {
      getCountFromRange(editor, editor.primaryCaret()).toString()
    } else {
      match.groups["count"]?.value.orEmpty()
    }
    val parser = injector.parser
    val keys = parser.stringToKeys(count) + parser.parseKeys("<C-W>") + parser.stringToKeys(match.groups["command"]!!.value)

    val modeBefore = editor.mode
    if (modeBefore is Mode.INSERT || modeBefore is Mode.REPLACE) {
      editor.mode = Mode.NORMAL()
      typeKeys(editor, context, keys)
      if (!editor.isDisposed()) editor.mode = modeBefore
    } else {
      typeKeys(editor, context, keys)
    }
    return ExecutionResult.Success
  }

  private fun typeKeys(editor: VimEditor, context: ExecutionContext, keys: List<KeyStroke>) {
    val keyHandler = KeyHandler.getInstance()
    keyHandler.reset(editor)
    val keySender = CurrentWindowKeySender(editor, context)
    for (key in keys) {
      if (!keySender.handleKey(key, KeySource.NORMAL_COMMAND_NOT_MAPPED)) break
    }
  }

  private companion object {
    val ARGUMENT = Regex("""(?<count>\d+)?\s*(?<command>[g\u0007].|[^g\u0007\s"])\s*(".*)?""")
  }
}
