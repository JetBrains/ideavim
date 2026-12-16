/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.action.ex

import com.maddyhome.idea.vim.api.ActionIdCompletion
import com.maddyhome.idea.vim.vimscript.model.commands.ExCommandTree

internal enum class CompletionKind {
  COMMAND_NAME,
  FILE,
  SHELL_COMMAND,
  ACTION_ID,
}

/**
 * What Tab should complete on a partially-typed ex command line: the [prefix] of the word before the caret,
 * which starts at [completionStart], and the [kind] of the candidates for it.
 *
 *  - [CompletionKind.COMMAND_NAME]: the command name, e.g. `:vs` -> `:vsplit`.
 *  - [CompletionKind.FILE]: a file argument, e.g. `:edit fo` -> `:edit foo.txt` or `:!cat fo` -> `:!cat foo.txt`.
 *  - [CompletionKind.SHELL_COMMAND]: the program of a `:!` or `:read !` shell command, e.g. `:!gi` -> `:!git`.
 *  - [CompletionKind.ACTION_ID]: an IDE action ID, see [ActionIdCompletion],
 *    e.g. `:action Ref` or `:nmap x <Action>(Ref` -> `ReformatCode`.
 */
internal data class CompletionRequest(
  val kind: CompletionKind,
  val prefix: String,
  val completionStart: Int,
)

/**
 * Returns what to complete at the end of [text], or null when there is nothing to complete.
 *
 * [exCommands] tell which commands take a file or a shell command as their argument.
 */
internal fun parseCommandLineForCompletion(
  text: String,
  exCommands: ExCommandTree,
): CompletionRequest? {
  ActionIdCompletion.findPrefix(text)?.let {
    return CompletionRequest(CompletionKind.ACTION_ID, it.prefix, it.startOffset)
  }

  val trimmed = text.trimStart()
  if (trimmed.isEmpty()) return null

  val leadingSpacesLength = text.length - trimmed.length
  findShellCommandBang(trimmed, exCommands)?.let { return parseShellCommand(trimmed, it, leadingSpacesLength) }

  val commandName = extractCommandName(trimmed) ?: return null

  return if (isCommandNameOnly(trimmed, commandName)) {
    parseCommandName(commandName, leadingSpacesLength)
  } else {
    parseArgument(trimmed, commandName, leadingSpacesLength, exCommands)
  }
}

private fun isCommandNameOnly(trimmed: String, commandName: String): Boolean =
  commandName.length == trimmed.length

private fun parseCommandName(commandName: String, leadingSpacesLength: Int): CompletionRequest? {
  if (isExplicitBangForm(commandName)) return null
  return CompletionRequest(CompletionKind.COMMAND_NAME, commandName, leadingSpacesLength)
}

private fun parseArgument(
  trimmed: String,
  commandName: String,
  leadingSpacesLength: Int,
  exCommands: ExCommandTree,
): CompletionRequest? {
  val commandLength = commandName.length
  if (!hasArgumentSeparator(trimmed, commandLength)) return null
  if (exCommands.getCommand(commandName.removeSuffix("!"))?.fileArgument != true) return null

  val argStart = skipSpaces(trimmed, commandLength)
  return CompletionRequest(CompletionKind.FILE, trimmed.substring(argStart), leadingSpacesLength + argStart)
}

private fun findShellCommandBang(trimmed: String, exCommands: ExCommandTree): Int? {
  val commandEnd = trimmed.indexOfFirst { !it.isLetter() }.takeIf { it != -1 } ?: trimmed.length
  val commandName = trimmed.substring(0, commandEnd)
  if (commandName.isNotEmpty() && exCommands.getCommand(commandName)?.shellCommandArgument != true) return null
  val bang = skipSpaces(trimmed, commandEnd)
  return bang.takeIf { bang < trimmed.length && trimmed[bang] == '!' }
}

/**
 * The program name is looked up on `PATH`, unless it is a path. Its arguments are files.
 */
private fun parseShellCommand(trimmed: String, bang: Int, leadingSpacesLength: Int): CompletionRequest {
  val programStart = skipSpaces(trimmed, bang + 1)
  val wordStart = maxOf(trimmed.lastIndexOf(' ') + 1, programStart)
  val word = trimmed.substring(wordStart)
  val kind = if (wordStart == programStart && '/' !in word) CompletionKind.SHELL_COMMAND else CompletionKind.FILE
  return CompletionRequest(kind, word, leadingSpacesLength + wordStart)
}

/**
 * A trailing bang means the user has committed to a specific command form;
 * completing the name (e.g. `vs!` -> `vsplit`) would silently change their intent.
 */
private fun isExplicitBangForm(commandName: String): Boolean = commandName.endsWith('!')

private fun extractCommandName(text: String): String? {
  var end = 0
  while (end < text.length && (text[end].isLetter() || text[end] == '!')) {
    end++
  }
  if (end == 0) return null
  return text.substring(0, end)
}

private fun hasArgumentSeparator(text: String, offset: Int): Boolean {
  return offset < text.length && text[offset] == ' '
}

private fun skipSpaces(text: String, from: Int): Int {
  var i = from
  while (i < text.length && text[i] == ' ') i++
  return i
}
