/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.group.file

import com.intellij.ide.vfs.VirtualFileId
import com.intellij.openapi.editor.impl.EditorId
import com.intellij.platform.project.ProjectId
import com.maddyhome.idea.vim.group.rpc.VimRemoteApiResolver
import fleet.rpc.RemoteApi
import fleet.rpc.Rpc
import fleet.rpc.remoteApiDescriptor
import org.jetbrains.annotations.ApiStatus

/**
 * RPC interface for all [VimFile][com.maddyhome.idea.vim.api.VimFile] operations.
 *
 * Called from the frontend via [rpc] to forward file operations to the backend
 * where [FileRemoteApiImpl] handles VFS, PSI, editors, and documents.
 *
 * Uses platform RPC IDs ([ProjectId], [EditorId], [VirtualFileId]) for cross-process
 * identity transfer instead of string-based lookups.
 */
@Rpc
@ApiStatus.Internal
interface FileRemoteApi : RemoteApi<Unit> {

  suspend fun findFile(filename: String, projectId: ProjectId?): String?

  /**
   * Opens a file on the backend.
   * @return null on success, or an error message to display on the frontend
   */
  suspend fun openFile(filename: String, projectId: ProjectId?, focusEditor: Boolean = true): String?
  suspend fun closeCurrentFile(projectId: ProjectId?, virtualFileId: VirtualFileId?)
  suspend fun closeFile(number: Int, projectId: ProjectId?)
  suspend fun selectFile(count: Int, projectId: ProjectId?): Boolean
  suspend fun selectNextFile(count: Int, projectId: ProjectId?)
  suspend fun buildFileInfoMessage(editorId: EditorId, fullPath: Boolean): String?
  suspend fun getBufferName(virtualFileId: VirtualFileId, projectId: ProjectId?, fullPath: Boolean): String?
  suspend fun getFileName(editorId: EditorId, fullPath: Boolean): String?
  /** Opens the file, with its caret at [line] and [column] if they are given */
  suspend fun selectEditor(
    projectId: ProjectId,
    documentPath: String,
    protocol: String,
    line: Int?,
    column: Int?,
  ): Boolean
  suspend fun listFilesForCompletion(pathPrefix: String, projectId: ProjectId?): List<String>
  suspend fun listShellCommandsForCompletion(commandPrefix: String, projectId: ProjectId?): List<String>
  suspend fun createFile(filename: String, projectId: ProjectId?, content: String?)

  /** @return the path of the new empty scratch file, or null when it could not be created */
  suspend fun createScratchFile(projectId: ProjectId?): String?

  /**
   * Reads a resource bundled with the plugin as UTF-8 text.
   *
   * Unlike the other methods here this does not touch the VFS — [resource] is a classpath
   * path, not a file path. Needed because the thin-client frontend cannot read the plugin's
   * bundled resources.
   *
   * @return the resource content, or null when there is no such resource
   */
  suspend fun readResource(resource: String): String?

  companion object {
    @JvmStatic
    suspend fun getInstance(): FileRemoteApi {
      return VimRemoteApiResolver.resolve(remoteApiDescriptor<FileRemoteApi>())
    }
  }
}
