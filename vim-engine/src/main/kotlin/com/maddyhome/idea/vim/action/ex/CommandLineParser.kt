/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.action.ex

import com.maddyhome.idea.vim.api.ActionIdCompletion

/**
 * Parsed completion context for a partially-typed ex command line. Used for Tab completion
 * context detection.
 *
 *  - [CommandNameCompletionContext]: the user is still typing the command name
 *    (e.g. `:vs` -> complete to `:vsplit`).
 *  - [ArgumentCompletionContext]: a command name plus a separator has been typed,
 *    so completion targets the argument (e.g. `:edit foo` -> complete file paths).
 *  - [ActionIdCompletionContext]: the caret is on an IDE action ID, see [ActionIdCompletion]
 *    (e.g. `:action Ref` or `:nmap x <Action>(Ref` -> `ReformatCode`).
 *  - [ShellCommandCompletionContext]: the last word of a `:!` or `:read !` shell command, either the program
 *    (e.g. `:!gi` -> `:!git`) or one of its arguments (e.g. `:!cat fo` -> `:!cat foo.txt`).
 */
internal sealed interface CommandLineCompletionContext {
  val completionStart: Int
}

internal data class CommandNameCompletionContext(
  val prefix: String,
  override val completionStart: Int,
) : CommandLineCompletionContext

internal data class ArgumentCompletionContext(
  val commandName: String,
  val argumentPrefix: String,
  override val completionStart: Int,
) : CommandLineCompletionContext

internal data class ActionIdCompletionContext(
  val prefix: String,
  override val completionStart: Int,
) : CommandLineCompletionContext

internal data class ShellCommandCompletionContext(
  val prefix: String,
  val isProgramName: Boolean,
  override val completionStart: Int,
) : CommandLineCompletionContext {
  val isProgramOnPath: Boolean
    get() = isProgramName && '/' !in prefix
}

internal fun parseCommandLineForCompletion(text: String): CommandLineCompletionContext? {
  ActionIdCompletion.findPrefix(text)?.let { return ActionIdCompletionContext(it.prefix, it.startOffset) }

  val trimmed = text.trimStart()
  if (trimmed.isEmpty()) return null

  val leadingSpacesLength = text.length - trimmed.length
  findShellCommandBang(trimmed)?.let { return parseShellCommandContext(trimmed, it, leadingSpacesLength) }

  val commandName = extractCommandName(trimmed) ?: return null

  return if (isCommandNameOnly(trimmed, commandName)) {
    parseCommandNameContext(commandName, leadingSpacesLength)
  } else {
    parseArgumentContext(trimmed, commandName, leadingSpacesLength)
  }
}

private fun isCommandNameOnly(trimmed: String, commandName: String): Boolean =
  commandName.length == trimmed.length

private fun parseCommandNameContext(commandName: String, leadingSpacesLength: Int): CommandNameCompletionContext? {
  if (isExplicitBangForm(commandName)) return null
  return CommandNameCompletionContext(commandName, leadingSpacesLength)
}

private fun parseArgumentContext(
  trimmed: String,
  commandName: String,
  leadingSpacesLength: Int,
): ArgumentCompletionContext? {
  val commandLength = commandName.length
  if (!hasArgumentSeparator(trimmed, commandLength)) return null

  val argStart = skipSpaces(trimmed, commandLength)
  val argPrefix = trimmed.substring(argStart)
  return ArgumentCompletionContext(commandName, argPrefix, leadingSpacesLength + argStart)
}

private fun findShellCommandBang(trimmed: String): Int? {
  val commandEnd = trimmed.indexOfFirst { !it.isLetter() }.takeIf { it != -1 } ?: trimmed.length
  val commandName = trimmed.substring(0, commandEnd)
  if (commandName.isNotEmpty() && !"read".startsWith(commandName)) return null
  val bang = skipSpaces(trimmed, commandEnd)
  return bang.takeIf { bang < trimmed.length && trimmed[bang] == '!' }
}

private fun parseShellCommandContext(
  trimmed: String,
  bang: Int,
  leadingSpacesLength: Int,
): ShellCommandCompletionContext {
  val programStart = skipSpaces(trimmed, bang + 1)
  val wordStart = maxOf(trimmed.lastIndexOf(' ') + 1, programStart)
  return ShellCommandCompletionContext(
    prefix = trimmed.substring(wordStart),
    isProgramName = wordStart == programStart,
    completionStart = leadingSpacesLength + wordStart,
  )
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
