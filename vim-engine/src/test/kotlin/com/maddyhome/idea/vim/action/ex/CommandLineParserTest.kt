/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.action.ex

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class CommandLineParserTest {

  @Test
  fun `test parse simple command with argument`() {
    val result = assertIs<ArgumentCompletionContext>(parseCommandLineForCompletion("edit foo.txt"))
    assertEquals("edit", result.commandName)
    assertEquals("foo.txt", result.argumentPrefix)
    assertEquals(5, result.completionStart)
  }

  @Test
  fun `test parse abbreviated command`() {
    val result = assertIs<ArgumentCompletionContext>(parseCommandLineForCompletion("e foo.txt"))
    assertEquals("e", result.commandName)
    assertEquals("foo.txt", result.argumentPrefix)
    assertEquals(2, result.completionStart)
  }

  @Test
  fun `test parse command with path argument`() {
    val result = assertIs<ArgumentCompletionContext>(parseCommandLineForCompletion("edit src/main/"))
    assertEquals("edit", result.commandName)
    assertEquals("src/main/", result.argumentPrefix)
    assertEquals(5, result.completionStart)
  }

  @Test
  fun `test parse command with home path`() {
    val result = assertIs<ArgumentCompletionContext>(parseCommandLineForCompletion("e ~/.vim"))
    assertEquals("e", result.commandName)
    assertEquals("~/.vim", result.argumentPrefix)
    assertEquals(2, result.completionStart)
  }

  @Test
  fun `test parse command with empty argument`() {
    val result = assertIs<ArgumentCompletionContext>(parseCommandLineForCompletion("edit "))
    assertEquals("edit", result.commandName)
    assertEquals("", result.argumentPrefix)
    assertEquals(5, result.completionStart)
  }

  @Test
  fun `test parse command with multiple spaces before argument`() {
    val result = assertIs<ArgumentCompletionContext>(parseCommandLineForCompletion("edit   foo"))
    assertEquals("edit", result.commandName)
    assertEquals("foo", result.argumentPrefix)
    assertEquals(7, result.completionStart)
  }

  @Test
  fun `test parse with leading whitespace`() {
    val result = assertIs<ArgumentCompletionContext>(parseCommandLineForCompletion("  edit foo"))
    assertEquals("edit", result.commandName)
    assertEquals("foo", result.argumentPrefix)
    assertEquals(7, result.completionStart)
  }

  @Test
  fun `test parse bang command`() {
    val result = assertIs<ArgumentCompletionContext>(parseCommandLineForCompletion("edit! foo.txt"))
    assertEquals("edit!", result.commandName)
    assertEquals("foo.txt", result.argumentPrefix)
    assertEquals(6, result.completionStart)
  }

  @Test
  fun `test parse write command`() {
    val result = assertIs<ArgumentCompletionContext>(parseCommandLineForCompletion("w output.txt"))
    assertEquals("w", result.commandName)
    assertEquals("output.txt", result.argumentPrefix)
    assertEquals(2, result.completionStart)
  }

  @Test
  fun `test parse source command with path`() {
    val result = assertIs<ArgumentCompletionContext>(parseCommandLineForCompletion("source ~/.ideavimrc"))
    assertEquals("source", result.commandName)
    assertEquals("~/.ideavimrc", result.argumentPrefix)
    assertEquals(7, result.completionStart)
  }

  @Test
  fun `test parse command name only returns command-name context`() {
    val result = assertIs<CommandNameCompletionContext>(parseCommandLineForCompletion("edit"))
    assertEquals("edit", result.prefix)
    assertEquals(0, result.completionStart)
  }

  @Test
  fun `test parse single letter abbreviation returns command-name context`() {
    val result = assertIs<CommandNameCompletionContext>(parseCommandLineForCompletion("e"))
    assertEquals("e", result.prefix)
    assertEquals(0, result.completionStart)
  }

  @Test
  fun `test parse partial abbreviation returns command-name context`() {
    val result = assertIs<CommandNameCompletionContext>(parseCommandLineForCompletion("vs"))
    assertEquals("vs", result.prefix)
    assertEquals(0, result.completionStart)
  }

  @Test
  fun `test parse command name with leading whitespace`() {
    val result = assertIs<CommandNameCompletionContext>(parseCommandLineForCompletion("  vs"))
    assertEquals("vs", result.prefix)
    assertEquals(2, result.completionStart)
  }

  @Test
  fun `test parse mixed case command name preserved`() {
    val result = assertIs<CommandNameCompletionContext>(parseCommandLineForCompletion("tabN"))
    assertEquals("tabN", result.prefix)
    assertEquals(0, result.completionStart)
  }

  @Test
  fun `test parse returns null for empty text`() {
    assertNull(parseCommandLineForCompletion(""))
  }

  @Test
  fun `test parse returns null for whitespace only`() {
    assertNull(parseCommandLineForCompletion("   "))
  }

  @Test
  fun `test parse returns null for non-letter start`() {
    assertNull(parseCommandLineForCompletion("123"))
  }

  @Test
  fun `test parse shell command without program returns program context`() {
    assertEquals(ShellCommandCompletionContext("", true, 1), parseCommandLineForCompletion("!"))
  }

  @Test
  fun `test parse shell command program name`() {
    assertEquals(ShellCommandCompletionContext("gi", true, 1), parseCommandLineForCompletion("!gi"))
  }

  @Test
  fun `test parse shell command program name after spaces`() {
    assertEquals(ShellCommandCompletionContext("gi", true, 4), parseCommandLineForCompletion(" !  gi"))
  }

  @Test
  fun `test parse shell command argument`() {
    assertEquals(ShellCommandCompletionContext("fo", false, 5), parseCommandLineForCompletion("!cat fo"))
  }

  @Test
  fun `test parse shell command completes only the last argument`() {
    assertEquals(
      ShellCommandCompletionContext("/tmp/b", false, 14),
      parseCommandLineForCompletion("!diff /tmp/a  /tmp/b"),
    )
  }

  @Test
  fun `test parse shell command with empty argument`() {
    assertEquals(ShellCommandCompletionContext("", false, 5), parseCommandLineForCompletion("!cat "))
  }

  @Test
  fun `test parse read shell command program name`() {
    assertEquals(ShellCommandCompletionContext("gi", true, 3), parseCommandLineForCompletion("r !gi"))
  }

  @Test
  fun `test parse read shell command with bang attached`() {
    assertEquals(ShellCommandCompletionContext("gi", true, 2), parseCommandLineForCompletion("r!gi"))
  }

  @Test
  fun `test parse read shell command argument`() {
    assertEquals(ShellCommandCompletionContext("fo", false, 10), parseCommandLineForCompletion("read !cat fo"))
  }

  @Test
  fun `test parse read file argument is not a shell command`() {
    assertIs<ArgumentCompletionContext>(parseCommandLineForCompletion("r fo"))
  }

  @Test
  fun `test parse other command with bang argument is not a shell command`() {
    assertIs<ArgumentCompletionContext>(parseCommandLineForCompletion("edit !fo"))
  }

  @Test
  fun `test parse returns null for bang form without space`() {
    assertNull(parseCommandLineForCompletion("vs!"))
    assertNull(parseCommandLineForCompletion("edit!"))
  }

  @Test
  fun `test parse returns null for command followed by non-space chars`() {
    assertNull(parseCommandLineForCompletion("foo123"))
  }

  @Test
  fun `test parse unclosed action notation returns action id context`() {
    val result = assertIs<ActionIdCompletionContext>(parseCommandLineForCompletion("nmap x <Action>(Ref"))
    assertEquals("Ref", result.prefix)
    assertEquals(16, result.completionStart)
  }

  @Test
  fun `test parse action notation with empty prefix`() {
    val result = assertIs<ActionIdCompletionContext>(parseCommandLineForCompletion("nmap x <Action>("))
    assertEquals("", result.prefix)
    assertEquals(16, result.completionStart)
  }

  @Test
  fun `test parse action notation is case insensitive`() {
    val result = assertIs<ActionIdCompletionContext>(parseCommandLineForCompletion("nmap x <action>(Ref"))
    assertEquals("Ref", result.prefix)
  }

  @Test
  fun `test parse closed action notation falls back to argument context`() {
    assertIs<ArgumentCompletionContext>(parseCommandLineForCompletion("nmap x <Action>(ReformatCode)"))
  }

  @Test
  fun `test parse action notation followed by space falls back to argument context`() {
    assertIs<ArgumentCompletionContext>(parseCommandLineForCompletion("nmap x <Action>(Ref oo"))
  }
}
