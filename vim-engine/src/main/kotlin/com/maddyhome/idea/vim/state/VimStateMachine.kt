/*
 * Copyright 2003-2023 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.state

import com.maddyhome.idea.vim.command.Command
import com.maddyhome.idea.vim.command.CommandFlags
import com.maddyhome.idea.vim.state.mode.CtrlXCompletionMode
import com.maddyhome.idea.vim.state.mode.Mode
import java.util.*

/**
 * Used to maintain state before and while entering a Vim command (operator, motion, text object, etc.)
 */
interface VimStateMachine {
  val mode: Mode
  var isDotRepeatInProgress: Boolean
  val isReplaceCharacter: Boolean

  var ctrlXCompletionMode: CtrlXCompletionMode

  // Set when a `<C-O>` single command deletes through to the end of the line, so that returning to insert mode can
  // place the caret in the "append" position past the last character (matching Vim).
  var deletedToEndOfLine: Boolean

  /**
   * The currently executing command
   *
   * This is a complete command, e.g. operator + motion. Some actions/helpers require additional context from flags in
   * the command/argument. Ideally, we would pass the command through KeyHandler#executeVimAction and
   * EditorActionHandlerBase#execute, but we also need to know the command type in MarkGroup#updateMarkFromDelete,
   * which is called via a document change event.
   *
   * This field is reset after the command has been executed.
   */
  var executingCommand: Command?
  val executingCommandFlags: EnumSet<CommandFlags>

  fun reset()
}

/** Sets [command] only for the duration of [block], so code running after it, e.g. a listener, doesn't see it */
inline fun VimStateMachine.whileExecuting(command: Command, block: () -> Unit) {
  val previousCommand = executingCommand
  executingCommand = command
  try {
    block()
  } finally {
    executingCommand = previousCommand
  }
}
