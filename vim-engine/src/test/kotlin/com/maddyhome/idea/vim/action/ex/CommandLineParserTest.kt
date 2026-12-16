/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.action.ex

import com.maddyhome.idea.vim.vimscript.model.commands.ExCommandTree
import com.maddyhome.idea.vim.vimscript.model.commands.LazyExCommandInstance
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CommandLineParserTest {

  private val exCommands = ExCommandTree().apply {
    addCommand("e[dit]", command(fileArgument = true))
    addCommand("so[urce]", command(fileArgument = true))
    addCommand("r[ead]", command(fileArgument = true, shellCommandArgument = true))
    addCommand("w[rite]", command(fileArgument = true, shellCommandArgument = true))
    addCommand("nm[ap]", command())
  }

  private fun command(fileArgument: Boolean = false, shellCommandArgument: Boolean = false) =
    LazyExCommandInstance(
      "",
      javaClass.classLoader,
      fileArgument = fileArgument,
      shellCommandArgument = shellCommandArgument,
    )

  private fun parse(text: String) = parseCommandLineForCompletion(text, exCommands)

  @Test
  fun `test parse simple command with argument`() {
    assertEquals(CompletionRequest(CompletionKind.FILE, "foo.txt", 5), parse("edit foo.txt"))
  }

  @Test
  fun `test parse abbreviated command`() {
    assertEquals(CompletionRequest(CompletionKind.FILE, "foo.txt", 2), parse("e foo.txt"))
  }

  @Test
  fun `test parse command with path argument`() {
    assertEquals(CompletionRequest(CompletionKind.FILE, "src/main/", 5), parse("edit src/main/"))
  }

  @Test
  fun `test parse command with home path`() {
    assertEquals(CompletionRequest(CompletionKind.FILE, "~/.vim", 2), parse("e ~/.vim"))
  }

  @Test
  fun `test parse command with empty argument`() {
    assertEquals(CompletionRequest(CompletionKind.FILE, "", 5), parse("edit "))
  }

  @Test
  fun `test parse command with multiple spaces before argument`() {
    assertEquals(CompletionRequest(CompletionKind.FILE, "foo", 7), parse("edit   foo"))
  }

  @Test
  fun `test parse with leading whitespace`() {
    assertEquals(CompletionRequest(CompletionKind.FILE, "foo", 7), parse("  edit foo"))
  }

  @Test
  fun `test parse bang command`() {
    assertEquals(CompletionRequest(CompletionKind.FILE, "foo.txt", 6), parse("edit! foo.txt"))
  }

  @Test
  fun `test parse write command`() {
    assertEquals(CompletionRequest(CompletionKind.FILE, "output.txt", 2), parse("w output.txt"))
  }

  @Test
  fun `test parse source command with path`() {
    assertEquals(CompletionRequest(CompletionKind.FILE, "~/.ideavimrc", 7), parse("source ~/.ideavimrc"))
  }

  @Test
  fun `test parse read file argument`() {
    assertEquals(CompletionRequest(CompletionKind.FILE, "fo", 2), parse("r fo"))
  }

  @Test
  fun `test parse returns null for argument of command without file completion`() {
    assertNull(parse("nmap x y"))
  }

  @Test
  fun `test parse returns null for argument of unknown command`() {
    assertNull(parse("foo bar"))
  }

  @Test
  fun `test parse command name only`() {
    assertEquals(CompletionRequest(CompletionKind.COMMAND_NAME, "edit", 0), parse("edit"))
  }

  @Test
  fun `test parse single letter abbreviation`() {
    assertEquals(CompletionRequest(CompletionKind.COMMAND_NAME, "e", 0), parse("e"))
  }

  @Test
  fun `test parse partial abbreviation`() {
    assertEquals(CompletionRequest(CompletionKind.COMMAND_NAME, "vs", 0), parse("vs"))
  }

  @Test
  fun `test parse command name with leading whitespace`() {
    assertEquals(CompletionRequest(CompletionKind.COMMAND_NAME, "vs", 2), parse("  vs"))
  }

  @Test
  fun `test parse mixed case command name preserved`() {
    assertEquals(CompletionRequest(CompletionKind.COMMAND_NAME, "tabN", 0), parse("tabN"))
  }

  @Test
  fun `test parse returns null for empty text`() {
    assertNull(parse(""))
  }

  @Test
  fun `test parse returns null for whitespace only`() {
    assertNull(parse("   "))
  }

  @Test
  fun `test parse returns null for non-letter start`() {
    assertNull(parse("123"))
  }

  @Test
  fun `test parse shell command without program`() {
    assertEquals(CompletionRequest(CompletionKind.SHELL_COMMAND, "", 1), parse("!"))
  }

  @Test
  fun `test parse shell command program name`() {
    assertEquals(CompletionRequest(CompletionKind.SHELL_COMMAND, "gi", 1), parse("!gi"))
  }

  @Test
  fun `test parse shell command program name after spaces`() {
    assertEquals(CompletionRequest(CompletionKind.SHELL_COMMAND, "gi", 4), parse(" !  gi"))
  }

  @Test
  fun `test parse shell command program given as a path`() {
    assertEquals(CompletionRequest(CompletionKind.FILE, "/usr/bin/gi", 2), parse("! /usr/bin/gi"))
  }

  @Test
  fun `test parse shell command argument`() {
    assertEquals(CompletionRequest(CompletionKind.FILE, "fo", 5), parse("!cat fo"))
  }

  @Test
  fun `test parse shell command completes only the last argument`() {
    assertEquals(CompletionRequest(CompletionKind.FILE, "/tmp/b", 14), parse("!diff /tmp/a  /tmp/b"))
  }

  @Test
  fun `test parse shell command with empty argument`() {
    assertEquals(CompletionRequest(CompletionKind.FILE, "", 5), parse("!cat "))
  }

  @Test
  fun `test parse read shell command program name`() {
    assertEquals(CompletionRequest(CompletionKind.SHELL_COMMAND, "gi", 3), parse("r !gi"))
  }

  @Test
  fun `test parse read shell command with bang attached`() {
    assertEquals(CompletionRequest(CompletionKind.SHELL_COMMAND, "gi", 2), parse("r!gi"))
  }

  @Test
  fun `test parse read shell command argument`() {
    assertEquals(CompletionRequest(CompletionKind.FILE, "fo", 10), parse("read !cat fo"))
  }

  @Test
  fun `test parse write shell command program name`() {
    assertEquals(CompletionRequest(CompletionKind.SHELL_COMMAND, "gi", 4), parse("w  !gi"))
  }

  @Test
  fun `test parse write shell command argument`() {
    assertEquals(CompletionRequest(CompletionKind.FILE, "fo", 7), parse("w !cat fo"))
  }

  @Test
  fun `test parse other command with bang argument is not a shell command`() {
    assertEquals(CompletionRequest(CompletionKind.FILE, "!fo", 5), parse("edit !fo"))
  }

  @Test
  fun `test parse returns null for bang form without space`() {
    assertNull(parse("vs!"))
  }

  @Test
  fun `test parse returns null for command followed by non-space chars`() {
    assertNull(parse("foo123"))
  }

  @Test
  fun `test parse unclosed action notation`() {
    assertEquals(CompletionRequest(CompletionKind.ACTION_ID, "Ref", 16), parse("nmap x <Action>(Ref"))
  }

  @Test
  fun `test parse action notation with empty prefix`() {
    assertEquals(CompletionRequest(CompletionKind.ACTION_ID, "", 16), parse("nmap x <Action>("))
  }

  @Test
  fun `test parse action notation is case insensitive`() {
    assertEquals(CompletionRequest(CompletionKind.ACTION_ID, "Ref", 16), parse("nmap x <action>(Ref"))
  }

  @Test
  fun `test parse action command argument`() {
    assertEquals(CompletionRequest(CompletionKind.ACTION_ID, "Ref", 7), parse("action Ref"))
  }

  @Test
  fun `test parse closed action notation is not an action id`() {
    assertNull(parse("nmap x <Action>(ReformatCode)"))
  }

  @Test
  fun `test parse action notation followed by space is not an action id`() {
    assertNull(parse("nmap x <Action>(Ref oo"))
  }
}
