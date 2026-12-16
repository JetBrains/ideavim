/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.api

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.DisabledOnOs
import org.junit.jupiter.api.condition.OS
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.absolutePathString
import kotlin.io.path.createDirectories
import kotlin.io.path.createDirectory
import kotlin.io.path.createFile
import kotlin.test.assertEquals

@DisabledOnOs(OS.WINDOWS, disabledReason = "Every file is executable on Windows")
class ShellCommandCompletionTest {

  @TempDir
  lateinit var tempDir: Path

  private fun createDir(name: String, vararg executables: String, plainFiles: List<String> = emptyList()): String {
    val dir = tempDir.resolve(name).createDirectories()
    executables.forEach { dir.resolve(it).createFile().toFile().setExecutable(true) }
    plainFiles.forEach { dir.resolve(it).createFile() }
    return dir.absolutePathString()
  }

  @Test
  fun `test finds executables starting with prefix`() {
    val bin = createDir("bin", "git", "gitk", "grep")
    assertEquals(listOf("git", "gitk"), ShellCommandCompletion.findExecutables("gi", listOf(bin), emptyList()))
  }

  @Test
  fun `test empty prefix finds all executables`() {
    val bin = createDir("bin", "ls", "cat")
    assertEquals(listOf("cat", "ls"), ShellCommandCompletion.findExecutables("", listOf(bin), emptyList()))
  }

  @Test
  fun `test skips files that are not executable`() {
    val bin = createDir("bin", "git", plainFiles = listOf("gitconfig"))
    assertEquals(listOf("git"), ShellCommandCompletion.findExecutables("git", listOf(bin), emptyList()))
  }

  @Test
  fun `test skips directories`() {
    val bin = createDir("bin", "git")
    tempDir.resolve("bin/gitdir").createDirectory().toFile().setExecutable(true)
    assertEquals(listOf("git"), ShellCommandCompletion.findExecutables("git", listOf(bin), emptyList()))
  }

  @Test
  fun `test merges directories without duplicates`() {
    val bin = createDir("bin", "git", "ls")
    val usrBin = createDir("usr-bin", "git", "less")
    assertEquals(
      listOf("git", "less", "ls"),
      ShellCommandCompletion.findExecutables("", listOf(bin, usrBin), emptyList()),
    )
  }

  @Test
  fun `test ignores missing and relative directories`() {
    val bin = createDir("bin", "git")
    assertEquals(
      listOf("git"),
      ShellCommandCompletion.findExecutables("", listOf("relative/bin", "$bin/missing", bin), emptyList()),
    )
  }

  @Test
  fun `test ignores invalid directories`() {
    val bin = createDir("bin", "git")
    assertEquals(listOf("git"), ShellCommandCompletion.findExecutables("", listOf("/inv\u0000alid", bin), emptyList()))
  }

  @Test
  fun `test skips hidden executables unless prefix starts with a dot`() {
    val bin = createDir("bin", "git", ".hidden")
    assertEquals(listOf("git"), ShellCommandCompletion.findExecutables("", listOf(bin), emptyList()))
    assertEquals(listOf(".hidden"), ShellCommandCompletion.findExecutables(".", listOf(bin), emptyList()))
  }

  @Test
  fun `test keeps only files with an executable extension when extensions are given`() {
    val bin = createDir("bin", "git.exe", "git.txt", "gitk.BAT")
    assertEquals(
      listOf("git.exe", "gitk.BAT"),
      ShellCommandCompletion.findExecutables("git", listOf(bin), listOf(".exe", ".bat")),
    )
  }
}
