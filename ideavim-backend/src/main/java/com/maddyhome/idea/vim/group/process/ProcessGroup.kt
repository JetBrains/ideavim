/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */
package com.maddyhome.idea.vim.group.process

import com.intellij.execution.ExecutionException
import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.execution.process.AnsiEscapeDecoder
import com.intellij.execution.process.CapturingProcessHandler
import com.intellij.execution.process.OSProcessHandler
import com.intellij.execution.process.ProcessEvent
import com.intellij.execution.process.ProcessListener
import com.intellij.execution.process.ProcessOutputTypes
import com.intellij.openapi.diagnostic.debug
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.progress.ProcessCanceledException
import com.intellij.openapi.progress.ProgressIndicatorProvider
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.project.ProjectManager
import com.intellij.openapi.project.guessProjectDir
import com.intellij.openapi.roots.ProjectRootManager
import com.intellij.openapi.util.Key
import com.intellij.openapi.vfs.VfsUtil
import com.intellij.platform.project.ProjectId
import com.intellij.platform.project.findProjectOrNull
import com.intellij.util.execution.ParametersListUtil
import com.intellij.util.text.CharSequenceReader
import com.maddyhome.idea.vim.api.GlobalOptions
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.api.VimProcessGroupBase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.BufferedWriter
import java.io.IOException
import java.io.OutputStreamWriter


class ProcessGroup : VimProcessGroupBase() {

  @Throws(ExecutionException::class, ProcessCanceledException::class)
  override fun executeCommand(
    editor: VimEditor,
    command: String,
    input: CharSequence?,
    currentDirectoryPath: String?,
    options: GlobalOptions,
  ): String? {
    val project = try {
      ProjectId.deserializeFromString(editor.projectId).findProjectOrNull()
    } catch (_: Exception) {
      null
    }
    val result = executeCommandImpl(
      command, input, currentDirectoryPath, project,
      options.shell, options.shellcmdflag, options.shellxescape, options.shellxquote,
    )
    lastExitCode = result.exitCode
    return result.output
  }

  /**
   * Entry point used by [ProcessRemoteApiImpl] for RPC calls from the thin client.
   * Shell options are passed from the frontend because `injector` is not initialized
   * on the backend in split mode.
   */
  fun executeCommand(
    command: String,
    input: String?,
    currentDirectoryPath: String?,
    shell: String,
    shellcmdflag: String,
    shellxescape: String,
    shellxquote: String,
  ): ProcessResult {
    val project = ProjectManager.getInstance().openProjects.firstOrNull()
    return executeCommandImpl(
      command,
      input,
      currentDirectoryPath,
      project,
      shell,
      shellcmdflag,
      shellxescape,
      shellxquote
    )
  }

  private fun executeCommandImpl(
    command: String,
    input: CharSequence?,
    currentDirectoryPath: String?,
    project: Project?,
    shell: String,
    shellcmdflag: String,
    shellxescape: String,
    shellxquote: String,
  ): ProcessResult {
    return ProgressManager.getInstance().runProcessWithProgressSynchronously<ProcessResult, ExecutionException>(
      {
        val commandLine = createCommandLine(command, currentDirectoryPath, shell, shellcmdflag, shellxescape, shellxquote)
        val handler = CapturingProcessHandler(commandLine)
        handler.addProcessListener(object : ProcessListener {
          override fun startNotified(event: ProcessEvent) {
            try {
              // Close stdin even when there is nothing to write. Without EOF, a command that reads stdin, such as
              // `:!sort`, would block forever. Vim hands such a command its terminal; we have none, like Neovim.
              BufferedWriter(OutputStreamWriter(handler.processInput)).use { writer ->
                if (input != null) {
                  CharSequenceReader(input).transferTo(writer)
                }
              }
            } catch (e: IOException) {
              logger.error(e)
            }
          }
        })

        val progressIndicator = ProgressIndicatorProvider.getInstance().progressIndicator
        val output = handler.runProcessWithProgressIndicator(progressIndicator)

        if (output.isCancelled) {
          // TODO: Vim will use whatever text has already been written to stdout
          // For whatever reason, we're not getting any here, so just throw an exception
          throw ProcessCanceledException()
        }

        // If the process writes to the filesystem, refresh the VFS so that the changes are visible
        if (project != null) {
          refreshVfs(project)
        }

        ProcessResult(
          output = (output.stderr + output.stdout).replace("\u001B\\[[;\\d]*m".toRegex(), ""),
          exitCode = handler.exitCode,
        )
      }, "IdeaVim - !$command", true, project
    )
  }

  fun streamCommand(
    command: String,
    currentDirectoryPath: String?,
    shell: String,
    shellcmdflag: String,
    shellxescape: String,
    shellxquote: String,
  ): Flow<ProcessResult> = flow {
    val project = ProjectManager.getInstance().openProjects.firstOrNull()
    val commandLine = createCommandLine(command, currentDirectoryPath, shell, shellcmdflag, shellxescape, shellxquote)
    val decoder = AnsiEscapeDecoder()
    val pending = StringBuilder()
    val updates = Channel<Unit>(Channel.CONFLATED)
    val handler = OSProcessHandler(commandLine.withRedirectErrorStream(true))
    handler.addProcessListener(object : ProcessListener {
      override fun onTextAvailable(event: ProcessEvent, outputType: Key<*>) {
        if (outputType == ProcessOutputTypes.SYSTEM) return
        decoder.escapeText(event.text, outputType) { text, _ ->
          synchronized(pending) { pending.append(text) }
          updates.trySend(Unit)
        }
      }

      override fun processTerminated(event: ProcessEvent) {
        updates.close()
      }
    })
    handler.startNotify()
    try {
      handler.processInput.close()
      // Batch on the backend so a burst of lines doesn't require one RPC and repaint per line.
      for (update in updates) {
        val text = synchronized(pending) { pending.toString().also { pending.clear() } }
        if (text.isEmpty()) continue
        emit(ProcessResult(output = text))
        if (!handler.isProcessTerminated) delay(50)
      }
    } finally {
      if (!handler.isProcessTerminated) handler.destroyProcess()
    }
    if (project != null) refreshVfs(project)
    emit(ProcessResult(exitCode = handler.exitCode))
  }.flowOn(Dispatchers.IO)

  private fun createCommandLine(
    command: String,
    currentDirectoryPath: String?,
    shell: String,
    shellcmdflag: String,
    shellxescape: String,
    shellxquote: String,
  ): GeneralCommandLine {
    // This is a much simplified version of how Vim does this. We're using stdin/stdout directly, while Vim will
    // redirect to temp files ('shellredir' and 'shelltemp') or use pipes. We don't support 'shellquote', because we're
    // not handling redirection, but we do use 'shellxquote' and 'shellxescape', because these have defaults that work
    // better with Windows. We also don't bother using ShellExecute for Windows commands beginning with `start`.
    // Finally, we're also not bothering with the crazy space and backslash handling of the 'shell' options content.

    // For Win32. See :help 'shellxescape'
    val escapedCommand = if (shellxquote == "(") doEscape(command, shellxescape, "^")
    else command
    // Required for Win32+cmd.exe, defaults to "(". See :help 'shellxquote'
    val quotedCommand = if (shellxquote == "(") "($escapedCommand)"
    else (if (shellxquote == "\"(") "\"($escapedCommand)\""
    else shellxquote + escapedCommand + shellxquote)

    val commands = ArrayList<String>()
    commands.add(shell)
    if (shellcmdflag.isNotEmpty()) {
      // Note that Vim also does a simple whitespace split for multiple parameters
      commands.addAll(ParametersListUtil.parse(shellcmdflag))
    }
    commands.add(quotedCommand)

    logger.debug { "shell=$shell shellcmdflag=$shellcmdflag command=$quotedCommand" }

    val commandLine = GeneralCommandLine(commands)
    if (currentDirectoryPath != null) {
      commandLine.setWorkDirectory(currentDirectoryPath)
    }
    return commandLine
  }

  @Suppress("SameParameterValue")
  private fun doEscape(original: String, charsToEscape: String, escapeChar: String): String {
    var result = original
    for (c in charsToEscape.toCharArray()) {
      result = result.replace("" + c, escapeChar + c)
    }
    return result
  }

  private fun refreshVfs(project: Project) {
    val roots = buildList {
      project.guessProjectDir()?.let(::add)
      addAll(ProjectRootManager.getInstance(project).contentRoots)
    }.distinct()

    VfsUtil.markDirtyAndRefresh(true, true, true, *roots.toTypedArray())
  }

  companion object {
    private val logger = logger<ProcessGroup>()
  }
}
