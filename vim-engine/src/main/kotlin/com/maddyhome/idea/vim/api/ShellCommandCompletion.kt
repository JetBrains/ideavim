/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.api

import java.io.IOException
import java.nio.file.DirectoryIteratorException
import java.nio.file.InvalidPathException
import java.nio.file.Path
import kotlin.io.path.Path
import kotlin.io.path.isDirectory
import kotlin.io.path.isExecutable
import kotlin.io.path.isRegularFile
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name

/**
 * Completion of the program name of a shell command, e.g. `:!gi` -> `git`.
 */
object ShellCommandCompletion {

  /**
   * Returns the names of the executables in [pathDirs] that start with [prefix], sorted case-insensitively.
   *
   * When [executableExtensions] is not empty (Windows `PATHEXT`), only files with one of them are executables.
   * Hidden files are skipped unless [prefix] starts with a dot.
   */
  fun findExecutables(prefix: String, pathDirs: List<String>, executableExtensions: List<String>): List<String> {
    return pathDirs
      .mapNotNull { toPathOrNull(it) }
      .filter { it.isAbsolute && it.isDirectory() }
      .flatMap { listExecutables(it, prefix, executableExtensions) }
      .distinct()
      .sortedWith(String.CASE_INSENSITIVE_ORDER)
  }

  private fun listExecutables(dir: Path, prefix: String, executableExtensions: List<String>): List<String> {
    val entries = try {
      dir.listDirectoryEntries()
    } catch (_: IOException) {
      return emptyList()
    } catch (_: DirectoryIteratorException) {
      return emptyList()
    }
    return entries
      .filter { it.name.startsWith(prefix, ignoreCase = true) && isVisible(it.name, prefix) }
      .filter { hasExecutableExtension(it.name, executableExtensions) }
      .filter { it.isRegularFile() && it.isExecutable() }
      .map { it.name }
  }

  fun isVisible(fileName: String, prefix: String): Boolean = prefix.startsWith('.') || !fileName.startsWith('.')

  private fun toPathOrNull(dir: String): Path? = try {
    Path(dir)
  } catch (_: InvalidPathException) {
    null
  }

  private fun hasExecutableExtension(fileName: String, executableExtensions: List<String>): Boolean {
    return executableExtensions.isEmpty() || executableExtensions.any { fileName.endsWith(it, ignoreCase = true) }
  }
}
