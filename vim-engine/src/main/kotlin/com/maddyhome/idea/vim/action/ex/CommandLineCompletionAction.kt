/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.action.ex

import com.intellij.vim.annotations.CommandOrMotion
import com.intellij.vim.annotations.Mode
import com.maddyhome.idea.vim.action.ex.PathCompletionArgumentParser.expandPercent
import com.maddyhome.idea.vim.api.ActionIdCompletion
import com.maddyhome.idea.vim.api.CommandCompletionTypes
import com.maddyhome.idea.vim.api.CommandLineCompletion
import com.maddyhome.idea.vim.api.CommandLineCompletionType
import com.maddyhome.idea.vim.api.ExecutionContext
import com.maddyhome.idea.vim.api.VimCommandLine
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.command.Argument

@CommandOrMotion(
  keys = ["<Tab>"],
  modes = [Mode.CMD_LINE],
  description = "In Command-line mode, complete the Ex command name or file name before the cursor. Repeat to cycle through the matches."
)
class CommandLineCompletionAction : CommandLineActionHandler() {
  override fun execute(
    commandLine: VimCommandLine,
    editor: VimEditor,
    context: ExecutionContext,
    argument: Argument?,
  ): Boolean {
    return performCompletion(commandLine, editor, context, forward = true)
  }

  override fun execute(commandLine: VimCommandLine): Boolean {
    return false
  }
}

@CommandOrMotion(
  keys = ["<S-Tab>"],
  modes = [Mode.CMD_LINE],
  description = "In Command-line mode, complete the Ex command name or file name before the cursor, cycling through the matches backwards."
)
class CommandLineCompletionBackwardAction : CommandLineActionHandler() {
  override fun execute(
    commandLine: VimCommandLine,
    editor: VimEditor,
    context: ExecutionContext,
    argument: Argument?,
  ): Boolean {
    return performCompletion(commandLine, editor, context, forward = false)
  }

  override fun execute(commandLine: VimCommandLine): Boolean {
    return false
  }
}

private fun performCompletion(
  commandLine: VimCommandLine,
  editor: VimEditor,
  context: ExecutionContext,
  forward: Boolean,
): Boolean {
  if (!commandLine.isExCommand()) return false

  val existing = commandLine.activeCompletion
  if (existing != null && existing.expectedText == commandLine.text) {
    cycleExistingCompletion(commandLine, existing, forward)
    return true
  }

  return startNewCompletion(commandLine, editor, context, forward)
}

internal fun cycleExistingCompletion(
  commandLine: VimCommandLine,
  completion: CommandLineCompletion,
  forward: Boolean,
) {
  val match = selectMatch(completion, forward)
  if (match == null) {
    injector.messages.indicateError()
    return
  }

  applyMatch(commandLine, completion, match)
}

private fun startNewCompletion(
  commandLine: VimCommandLine,
  editor: VimEditor,
  context: ExecutionContext,
  forward: Boolean,
): Boolean {
  commandLine.activeCompletion = null
  commandLine.hideCompletionBar()

  val text = commandLine.text
  val parsed = parseCommandLineForCompletion(text) ?: return false
  val matches = findMatches(parsed, editor, context) ?: return false

  if (matches.isEmpty()) {
    injector.messages.indicateError()
    return true
  }

  if (matches.size == 1) {
    applySingleMatch(commandLine, text, parsed.completionStart, matches[0])
    return true
  }

  val completion = CommandLineCompletion(text, parsed.completionStart, matches)
  commandLine.activeCompletion = completion
  commandLine.showCompletionBar(completion)

  val match = selectMatch(completion, forward) ?: return true
  applyMatch(commandLine, completion, match)
  return true
}

private fun findMatches(
  parsed: CommandLineCompletionContext,
  editor: VimEditor,
  context: ExecutionContext,
): List<String>? {
  return when (parsed) {
    is CommandNameCompletionContext -> findCommandNameMatches(parsed)
    is ArgumentCompletionContext -> findArgumentMatches(parsed, editor, context)
    is ActionIdCompletionContext -> completeActionId(parsed.prefix)
    is ShellCommandCompletionContext -> findShellCommandMatches(parsed, editor, context)
  }
}

private fun findCommandNameMatches(parsed: CommandNameCompletionContext): List<String> {
  return injector.vimscriptParser.exCommands.findFullCommandsByPrefix(parsed.prefix)
}

private fun findArgumentMatches(
  parsed: ArgumentCompletionContext,
  editor: VimEditor,
  context: ExecutionContext,
): List<String>? {
  val fullCommandName = injector.vimscriptParser.exCommands.getFullCommandName(parsed.commandName) ?: return null
  return when (CommandCompletionTypes.getCompletionType(fullCommandName)) {
    CommandLineCompletionType.FILE -> completeFileName(parsed.argumentPrefix, editor, context)
    CommandLineCompletionType.NONE -> null
  }
}

private fun findShellCommandMatches(
  parsed: ShellCommandCompletionContext,
  editor: VimEditor,
  context: ExecutionContext,
): List<String> {
  return if (parsed.isProgramOnPath) {
    injector.file.listShellCommandsForCompletion(parsed.prefix, context)
  } else {
    completeFileName(parsed.prefix, editor, context)
  }
}

private fun completeFileName(
  prefix: String,
  editor: VimEditor,
  context: ExecutionContext,
): List<String> {
  val path = if (prefix.startsWith("%")) expandPercent(prefix, editor) else prefix
  return injector.file.listFilesForCompletion(path, context)
}

private fun completeActionId(prefix: String): List<String> {
  return ActionIdCompletion.findMatches(injector.actionExecutor.getActionIdList(""), prefix)
}


internal fun selectMatch(completion: CommandLineCompletion, forward: Boolean): String? {
  return if (forward) completion.nextMatch() else completion.previousMatch()
}

private fun applySingleMatch(commandLine: VimCommandLine, originalText: String, completionStart: Int, match: String) {
  val prefix = originalText.substring(0, completionStart)
  val newText = prefix + match
  commandLine.setText(newText)
  commandLine.caret.offset = newText.length
}

internal fun applyMatch(commandLine: VimCommandLine, completion: CommandLineCompletion, match: String) {
  val prefix = completion.originalText.substring(0, completion.completionStart)
  val newText = prefix + match
  completion.updateExpectedText(newText)
  commandLine.setText(newText)
  commandLine.caret.offset = newText.length
  commandLine.selectCompletionItem(completion.currentIndex)
}
