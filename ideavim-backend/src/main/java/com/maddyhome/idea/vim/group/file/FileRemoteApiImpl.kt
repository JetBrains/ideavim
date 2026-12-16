/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.group.file

import com.intellij.execution.configurations.PathEnvironmentVariableUtil
import com.intellij.ide.scratch.ScratchRootType
import com.intellij.ide.vfs.VirtualFileId
import com.intellij.ide.vfs.virtualFile
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.readAction
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.diagnostic.debug
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.impl.EditorId
import com.intellij.openapi.editor.impl.findEditorOrNull
import com.intellij.openapi.fileTypes.PlainTextLanguage
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.OpenFileDescriptor
import com.intellij.openapi.fileEditor.TextEditor
import com.intellij.openapi.fileEditor.ex.FileEditorManagerEx
import com.intellij.openapi.fileEditor.impl.EditorsSplitters
import com.intellij.openapi.project.Project
import com.intellij.openapi.roots.ProjectRootManager
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.openapi.vfs.VfsUtil
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.vfs.VirtualFileManager
import com.intellij.platform.project.ProjectId
import com.intellij.platform.project.findProjectOrNull
import com.intellij.psi.search.FilenameIndex
import com.intellij.psi.search.ProjectScope
import com.maddyhome.idea.vim.api.ShellCommandCompletion
import com.maddyhome.idea.vim.api.VimFile
import com.maddyhome.idea.vim.group.findVirtualFile
import com.maddyhome.idea.vim.group.onEdt
import com.maddyhome.idea.vim.helper.EngineMessageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets
import kotlin.io.path.Path

/**
 * RPC handler for [FileRemoteApi].
 * Contains all file operation logic directly — no intermediate service layer.
 *
 * Read-only methods use [readAction]; mutating methods use [onEdt].
 *
 * **Options are never read here** — they are resolved on the frontend and passed
 * as explicit parameters (e.g. [saveFile]'s `saveAll` flag).
 */
internal class FileRemoteApiImpl : FileRemoteApi {

  override suspend fun findFile(filename: String, projectId: ProjectId?): String? = readAction {
    val project = projectId?.findProjectOrNull() ?: return@readAction null
    findFile(filename, project)?.path
  }

  override suspend fun openFile(filename: String, projectId: ProjectId?, focusEditor: Boolean): String? = onEdt {
    val project = projectId?.findProjectOrNull() ?: return@onEdt "No project found"
    val file = findFile(filename, project) ?: createFile(filename, project)

    if (file != null) {
      FileEditorManager.getInstance(project)
        .openFile(file, focusEditor)
      null
    } else {
      EngineMessageHelper.message("message.open.file.not.found", filename)
    }
  }

  override suspend fun closeCurrentFile(projectId: ProjectId?, virtualFileId: VirtualFileId?) =
    onEdt {
      val project = projectId?.findProjectOrNull() ?: return@onEdt
      val fileEditorManager = FileEditorManagerEx.getInstanceEx(project)
      val window = fileEditorManager.currentWindow
      val currentFile = fileEditorManager.currentFile

      if (currentFile != null && window != null) {
        window.closeFile(currentFile)
        window.requestFocus(true)
        if (!ApplicationManager.getApplication().isUnitTestMode) {
          EditorsSplitters.focusDefaultComponentInSplittersIfPresent(project)
        }
      } else {
        val vf = virtualFileId?.virtualFile()
        if (vf != null) {
          fileEditorManager.closeFile(vf)
        }
      }
    }

  override suspend fun closeFile(number: Int, projectId: ProjectId?) = onEdt {
    val project = projectId?.findProjectOrNull() ?: return@onEdt
    val fileEditorManager = FileEditorManagerEx.getInstanceEx(project)
    val window = fileEditorManager.currentWindow
    val editors = fileEditorManager.openFiles
    if (window != null) {
      if (number >= 0 && number < editors.size) {
        fileEditorManager.closeFile(editors[number], window)
      }
    }
    if (!ApplicationManager.getApplication().isUnitTestMode) {
      EditorsSplitters.focusDefaultComponentInSplittersIfPresent(project)
    }
  }

  override suspend fun selectFile(count: Int, projectId: ProjectId?): Boolean = onEdt {
    var idx = count
    val project = projectId?.findProjectOrNull() ?: return@onEdt false
    val fem = FileEditorManager.getInstance(project)
    val editors = fem.openFiles
    if (idx == VimFile.LAST_FILE_SENTINEL) {
      idx = editors.size - 1
    }
    if (idx < 0 || idx >= editors.size) {
      return@onEdt false
    }
    fem.openFile(editors[idx], true)
    true
  }

  override suspend fun selectNextFile(count: Int, projectId: ProjectId?) = onEdt {
    val project = projectId?.findProjectOrNull() ?: return@onEdt
    val fem = FileEditorManager.getInstance(project)
    val editors = fem.openFiles
    val current = fem.selectedFiles.getOrNull(0) ?: return@onEdt
    for (i in editors.indices) {
      if (editors[i] == current) {
        val pos = (i + (count % editors.size) + editors.size) % editors.size
        fem.openFile(editors[pos], true)
      }
    }
  }

  override suspend fun buildFileInfoMessage(editorId: EditorId, fullPath: Boolean): String? =
    readAction {
      val editor = editorId.findEditorOrNull() ?: return@readAction null
      val project = editor.project ?: return@readAction null
      buildFileInfoMessage(editor, project, fullPath)
    }

  override suspend fun getFileName(
    editorId: EditorId,
    fullPath: Boolean,
  ): String? {
    return readAction {
      val editor = editorId.findEditorOrNull() ?: return@readAction null
      val project = editor.project ?: return@readAction null
      val vf = editor.virtualFile ?: return@readAction null
      bufferName(fullPath, vf, project)
    }
  }

  override suspend fun getBufferName(virtualFileId: VirtualFileId, projectId: ProjectId?, fullPath: Boolean): String? {
    return readAction {
      val vf = virtualFileId.virtualFile() ?: return@readAction null
      val project = projectId?.findProjectOrNull() ?: return@readAction null
      bufferName(fullPath, vf, project)
    }
  }

  private fun bufferName(
    fullPath: Boolean,
    vf: VirtualFile,
    project: Project,
  ): String {
    if (fullPath) {
      return vf.path
    }
    val root = ProjectRootManager.getInstance(project).fileIndex.getContentRootForFile(vf)
    if (root != null) {
      return vf.path.substring(root.path.length + 1)
    }
    return vf.path
  }

  override suspend fun selectEditor(
    projectId: ProjectId,
    documentPath: String,
    protocol: String,
    line: Int?,
    column: Int?,
  ): Boolean =
    onEdt {
      val virtualFile = findVirtualFile(documentPath, protocol) ?: return@onEdt false
      val project = projectId.findProjectOrNull() ?: return@onEdt false
      val fMgr = FileEditorManager.getInstance(project)
      // Opening the file at the position places the caret here. In split mode the frontend gets the editor later, too
      // late to place the caret itself
      val feditors = if (line != null) {
        fMgr.openFileEditor(OpenFileDescriptor(project, virtualFile, line, column ?: 0), true)
      } else {
        fMgr.openFile(virtualFile, true).toList()
      }
      val first = feditors.firstOrNull()
      if (first is TextEditor) !first.editor.isDisposed else false
    }

  override suspend fun listFilesForCompletion(pathPrefix: String, projectId: ProjectId?): List<String> = readAction {
    val basePath = projectId?.findProjectOrNull()?.basePath
    FileCompletionHelper.listMatchingFiles(pathPrefix, basePath)
  }

  override suspend fun listShellCommandsForCompletion(commandPrefix: String, projectId: ProjectId?): List<String> {
    val executables = withContext(Dispatchers.IO) {
      ShellCommandCompletion.findExecutables(
        commandPrefix,
        pathDirectories(),
        PathEnvironmentVariableUtil.getWindowsExecutableFileExtensions(),
      )
    }
    return (executables + listProjectDirectories(commandPrefix, projectId)).sortedWith(String.CASE_INSENSITIVE_ORDER)
  }

  private fun pathDirectories(): List<String> =
    PathEnvironmentVariableUtil.getPathVariableValue()?.let { PathEnvironmentVariableUtil.getPathDirs(it) }.orEmpty()

  private suspend fun listProjectDirectories(prefix: String, projectId: ProjectId?): List<String> =
    listFilesForCompletion(prefix, projectId).filter { it.endsWith('/') && ShellCommandCompletion.isVisible(it, prefix) }

  override suspend fun createFile(
    filename: String,
    projectId: ProjectId?,
    content: String?,
  ) {
    val project = projectId?.findProjectOrNull() ?: return
    onEdt {
      WriteCommandAction.runWriteCommandAction(project) {
        val file = createFile(filename, project)
        content?.toByteArray()?.let { file?.setBinaryContent(it) }
      }
    }
  }

  override suspend fun createScratchFile(projectId: ProjectId?): String? = onEdt {
    val project = projectId?.findProjectOrNull() ?: return@onEdt null
    ScratchRootType.getInstance().createScratchFile(project, "scratch.txt", PlainTextLanguage.INSTANCE, "")?.path
  }

  override suspend fun readResource(resource: String): String? = javaClass.classLoader
    .getResourceAsStream(resource)
    ?.use { it.readBytes().toString(StandardCharsets.UTF_8) }

  // ======================== Private helpers ========================
  private fun findFile(filename: String, project: Project): VirtualFile? {
    if (filename.startsWith("~/") || filename.startsWith("~\\")) {
      val relativePath = filename.substring(2)
      val dir = System.getProperty("user.home")
      logger.debug { "home dir file" }
      logger.debug { "looking for $relativePath in $dir" }
      return LocalFileSystem.getInstance().refreshAndFindFileByNioFile(Path(dir, relativePath))
    }

    val basePath = project.basePath
    if (basePath != null) {
      val baseDir = LocalFileSystem.getInstance().refreshAndFindFileByNioFile(Path(basePath))
      baseDir?.findFileByRelativePath(filename)?.let { return it }
    }

    VirtualFileManager.getInstance().findFileByNioPath(Path(filename))?.let { return it }

    findByNameInContentRoots(filename, project)?.let { return it }

    findByNameInProject(filename, project)?.let { return it }

    return null
  }

  private fun buildFileInfoMessage(editor: Editor, project: Project, fullPath: Boolean): String {
    val msg = StringBuilder()
    val vf = editor.virtualFile
    if (vf != null) {
      msg.append('"')
      val fileName = bufferName(fullPath, vf, project)
      msg.append(fileName)
      msg.append("\" ")
    } else {
      msg.append("\"[No File]\" ")
    }

    if (!editor.document.isWritable) {
      msg.append("[RO] ")
    } else if (FileDocumentManager.getInstance().isDocumentUnsaved(editor.document)) {
      msg.append("[+] ")
    }

    val logicalPosition = editor.caretModel.logicalPosition
    val lline = logicalPosition.line
    val total = editor.document.lineCount
    val pct = if (total > 0) (lline.toFloat() / total.toFloat() * 100f + 0.5).toInt() else 0

    msg.append("line ").append(lline + 1).append(" of ").append(total)
    msg.append(" --").append(pct).append("%-- ")

    msg.append("col ").append(logicalPosition.column + 1)

    return msg.toString()
  }

  private fun findByNameInContentRoots(filename: String, project: Project): VirtualFile? {
    var found: VirtualFile? = null
    val prm = ProjectRootManager.getInstance(project)
    val roots = prm.contentRoots
    for (i in roots.indices) {
      logger.debug { "root[$i] = ${roots[i].path}" }
      found = roots[i].findFileByRelativePath(filename)
      if (found != null) {
        break
      }
    }
    return found
  }

  private fun findByNameInProject(filename: String, project: Project): VirtualFile? {
    val projectScope = ProjectScope.getProjectScope(project)
    val names = FilenameIndex.getVirtualFilesByName(filename, projectScope)
    return names.firstOrNull()
  }

  private fun createFile(filename: String, project: Project): VirtualFile? {
    val path = when {
      filename.startsWith("~/") || filename.startsWith("~\\") -> {
        val home = System.getProperty("user.home")
        Path(home, filename.substring(2))
      }

      Path(filename).isAbsolute -> Path(filename)
      else -> {
        val basePath = project.basePath ?: return null
        Path(basePath, filename)
      }
    }

    return try {
      WriteCommandAction.writeCommandAction(project)
        .withName("Create File")
        .compute<VirtualFile?, Exception> {
          val parentDir = VfsUtil.createDirectoryIfMissing(path.parent.toString())
            ?: return@compute null
          logger.debug { "creating new file: $path" }
          parentDir.createChildData(this, path.fileName.toString())
        }
    } catch (e: Exception) {
      logger.warn("Failed to create file '$filename': ${e.message}")
      null
    }
  }

  companion object {
    private val logger = Logger.getInstance(FileRemoteApiImpl::class.java.name)
  }
}
