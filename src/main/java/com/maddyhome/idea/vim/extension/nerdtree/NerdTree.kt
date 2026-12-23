/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.extension.nerdtree

import com.intellij.ide.projectView.ProjectView
import com.intellij.ide.projectView.impl.ProjectViewImpl
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.components.serviceIfCreated
import com.intellij.openapi.project.Project
import com.intellij.openapi.project.ProjectManager
import com.intellij.openapi.startup.ProjectActivity
import com.intellij.openapi.wm.ToolWindowId
import com.intellij.openapi.wm.ex.ToolWindowManagerEx
import com.intellij.ui.treeStructure.Tree
import com.maddyhome.idea.vim.VimPlugin
import com.maddyhome.idea.vim.api.ExecutionContext
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.common.CommandAliasHandler
import com.maddyhome.idea.vim.diagnostic.vimLogger
import com.maddyhome.idea.vim.ex.ranges.Range
import com.maddyhome.idea.vim.extension.VimExtension
import com.maddyhome.idea.vim.extension.VimExtensionFacade
import com.maddyhome.idea.vim.newapi.ij
import com.maddyhome.idea.vim.newapi.vim
import java.awt.KeyboardFocusManager
import java.beans.PropertyChangeListener
import java.util.concurrent.locks.ReentrantReadWriteLock
import javax.swing.KeyStroke
import javax.swing.SwingUtilities
import kotlin.concurrent.read
import kotlin.concurrent.write

/**
 * Features and issues:
 * - Files are opened with "open with a single click"
 * - Enable mappings in project view for regilar commands "j", "k", etc.
 * - Support more regular commands (gg, G, etc.)
 * - Support ex commands in project view (https://youtrack.jetbrains.com/issue/VIM-1042#focus=Comments-27-4654338.0-0)
 * - Add label after pressing `/`
 * - Write UI tests
 */

/**
 * Key      Description                                                  help-tag~
 * '+' means supported
 *
 * + o........Open files, directories and bookmarks......................|NERDTree-o|
 * + go.......Open selected file, but leave cursor in the NERDTree......|NERDTree-go|
 *            Open selected bookmark dir in current NERDTree
 * + t........Open selected node/bookmark in a new tab...................|NERDTree-t|
 * + T........Same as 't' but keep the focus on the current tab..........|NERDTree-T|
 * + i........Open selected file in a split window.......................|NERDTree-i|
 * + gi.......Same as i, but leave the cursor on the NERDTree...........|NERDTree-gi|
 * + s........Open selected file in a new vsplit.........................|NERDTree-s|
 * + gs.......Same as s, but leave the cursor on the NERDTree...........|NERDTree-gs|
 * <CR>.....User-definable custom open action.......................|NERDTree-<CR>|
 * + O........Recursively open the selected directory....................|NERDTree-O|
 * + x........Close the current nodes parent.............................|NERDTree-x|
 * + X........Recursively close all children of the current node.........|NERDTree-X|
 * e........Edit the current dir.......................................|NERDTree-e|
 *
 * double-click....same as |NERDTree-o|.
 * middle-click....same as |NERDTree-i| for files, and |NERDTree-e| for dirs.
 *
 * D........Delete the current bookmark ...............................|NERDTree-D|
 *
 * + P........Jump to the root node......................................|NERDTree-P|
 * + p........Jump to current nodes parent...............................|NERDTree-p|
 * + K........Jump up inside directories at the current tree depth.......|NERDTree-K|
 * + J........Jump down inside directories at the current tree depth.....|NERDTree-J|
 * + <C-J>....Jump down to next sibling of the current directory.......|NERDTree-C-J|
 * + <C-K>....Jump up to previous sibling of the current directory.....|NERDTree-C-K|
 *
 * C........Change the tree root to the selected dir...................|NERDTree-C|
 * u........Move the tree root up one directory........................|NERDTree-u|
 * U........Same as 'u' except the old root node is left open..........|NERDTree-U|
 * + r........Recursively refresh the current directory..................|NERDTree-r|
 * + R........Recursively refresh the current root.......................|NERDTree-R|
 * + m........Display the NERDTree menu..................................|NERDTree-m|
 * cd.......Change the CWD to the dir of the selected node............|NERDTree-cd|
 * CD.......Change tree root to the CWD...............................|NERDTree-CD|
 *
 * I........Toggle whether hidden files displayed......................|NERDTree-I|
 * f........Toggle whether the file filters are used...................|NERDTree-f|
 * F........Toggle whether files are displayed.........................|NERDTree-F|
 * B........Toggle whether the bookmark table is displayed.............|NERDTree-B|
 *
 * + q........Close the NERDTree window..................................|NERDTree-q|
 * + A........Zoom (maximize/minimize) the NERDTree window...............|NERDTree-A|
 * ?........Toggle the display of the quick help.......................|NERDTree-?|
 */
internal class NerdTree : VimExtension {
  override fun getName(): String = PLUGIN_NAME

  override fun init() {
    LOG.info("IdeaVim: Initializing NERDTree extension. Disable this extension if you observe a strange behaviour of the project tree. E.g. moving down on 'j'")
    lock.write {
      enabled = true

      VimExtensionFacade.addCommand("NERDTreeFocus", IjCommandHandler("ActivateProjectToolWindow"))
      VimExtensionFacade.addCommand("NERDTree", IjCommandHandler("ActivateProjectToolWindow"))
      VimExtensionFacade.addCommand("NERDTreeToggle", ToggleHandler())
      VimExtensionFacade.addCommand("NERDTreeClose", CloseHandler())
      VimExtensionFacade.addCommand("NERDTreeFind", IjCommandHandler("SelectInProjectView"))
      VimExtensionFacade.addCommand("NERDTreeRefreshRoot", IjCommandHandler("Synchronize"))
    }
    ProjectManager.getInstance().openProjects.forEach(::installDispatcher)
    KeyboardFocusManager.getCurrentKeyboardFocusManager().addPropertyChangeListener("focusOwner", focusListener)
  }

  override fun dispose() {
    KeyboardFocusManager.getCurrentKeyboardFocusManager().removePropertyChangeListener("focusOwner", focusListener)
    lock.write {
      enabled = false
      // TODO remove ex-commands
      ProjectManager.getInstance().openProjects.forEach { project ->
        val dispatcher = project.serviceIfCreated<NerdDispatcher>() ?: return@forEach
        val component = (ProjectView.getInstance(project) as ProjectViewImpl).component
        if (component != null) {
          dispatcher.unregisterCustomShortcutSet(component)
        } else {
          LOG.error("$project: project view component is null")
        }
      }
    }
    super.dispose()
  }

  class IjCommandHandler(private val actionId: String) : CommandAliasHandler {
    override fun execute(command: String, range: Range, editor: VimEditor, context: ExecutionContext) {
      NerdTreeAction.callAction(editor, actionId)
    }
  }

  class ToggleHandler : CommandAliasHandler {
    override fun execute(command: String, range: Range, editor: VimEditor, context: ExecutionContext) {
      val project = editor.ij.project ?: return
      val toolWindow = ToolWindowManagerEx.getInstanceEx(project).getToolWindow(ToolWindowId.PROJECT_VIEW) ?: return
      if (toolWindow.isVisible) {
        toolWindow.hide()
      } else {
        NerdTreeAction.callAction(editor, "ActivateProjectToolWindow")
      }
    }
  }

  class CloseHandler : CommandAliasHandler {
    override fun execute(command: String, range: Range, editor: VimEditor, context: ExecutionContext) {
      val project = editor.ij.project ?: return
      val toolWindow = ToolWindowManagerEx.getInstanceEx(project).getToolWindow(ToolWindowId.PROJECT_VIEW) ?: return
      if (toolWindow.isVisible) {
        toolWindow.hide()
      }
    }
  }

  class NerdStartupActivity : ProjectActivity {
    override suspend fun execute(project: Project) {
      installDispatcher(project)
    }
  }

  @Service(Service.Level.PROJECT)
  class NerdDispatcher : AbstractDispatcher(PLUGIN_NAME, ::createMappings) {
    companion object {
      fun getInstance(project: Project): NerdDispatcher {
        return project.service<NerdDispatcher>()
      }
    }
  }

  companion object {
    const val PLUGIN_NAME = "NERDTree"
    private val LOG = vimLogger<NerdTree>()
  }
}

private fun createMappings(): Map<List<KeyStroke>, NerdTreeAction> = createNavigationMappings().toMutableMap().apply {
  // File opening actions use injector.file.openFile() which routes through RPC in split mode:
  //   monolith:    injector.file → IjFileGroup.openFile() → rpc() → FileRemoteApiImpl (local)
  //   split mode:  injector.file → IjFileGroup.openFile() → rpc() → FileRemoteApiImpl (backend)
  register(
    "NERDTreeMapActivateNode",
    "o",
    NerdTreeAction { event, tree ->
      val file = event.getData(CommonDataKeys.VIRTUAL_FILE)
      if (file == null || file.isDirectory) {
        // Directory or unknown node — expand/collapse (pure frontend)
        val row = tree.selectionRows?.getOrNull(0) ?: return@NerdTreeAction
        if (tree.isExpanded(row)) tree.collapseRow(row) else tree.expandRow(row)
      } else {
        // File — open via injector which routes through RPC in split mode
        injector.file.openFile(file.path, event.dataContext.vim)
        closeEditorTree()
      }
    },
  )
  register(
    "NERDTreeMapPreview",
    "go",
    NerdTreeAction { event, _ ->
      // Open file but keep focus on NERDTree (focusEditor = false)
      val file = event.getData(CommonDataKeys.VIRTUAL_FILE) ?: return@NerdTreeAction
      if (file.isDirectory) return@NerdTreeAction
      injector.file.openFile(file.path, event.dataContext.vim, focusEditor = false)
    },
  )
  register(
    "NERDTreeMapOpenInTab",
    "t",
    NerdTreeAction { event, _ ->
      // FIXME: 22.01.2021 Doesn't work correct
      val file = event.getData(CommonDataKeys.VIRTUAL_FILE) ?: return@NerdTreeAction
      if (file.isDirectory) return@NerdTreeAction
      injector.file.openFile(file.path, event.dataContext.vim)
    },
  )
  register(
    "NERDTreeMapOpenInTabSilent",
    "T",
    NerdTreeAction { event, _ ->
      // FIXME: 22.01.2021 Doesn't work correct
      val file = event.getData(CommonDataKeys.VIRTUAL_FILE) ?: return@NerdTreeAction
      if (file.isDirectory) return@NerdTreeAction
      injector.file.openFile(file.path, event.dataContext.vim, focusEditor = false)
    },
  )

  // Split actions: use injector.window which routes through RPC in split mode.
  // TODO: 21.01.2021 Should open in left split
  register(
    "NERDTreeMapOpenVSplit",
    "s",
    NerdTreeAction { event, _ ->
      val file = event.getData(CommonDataKeys.VIRTUAL_FILE) ?: return@NerdTreeAction
      if (file.isDirectory) return@NerdTreeAction
      injector.window.splitWindowVertical(event.dataContext.vim, file.path)
    },
  )
  // TODO: 21.01.2021 Should open in above split
  register(
    "NERDTreeMapOpenSplit",
    "i",
    NerdTreeAction { event, _ ->
      val file = event.getData(CommonDataKeys.VIRTUAL_FILE) ?: return@NerdTreeAction
      if (file.isDirectory) return@NerdTreeAction
      injector.window.splitWindowHorizontal(event.dataContext.vim, file.path)
    },
  )
  register(
    "NERDTreeMapPreviewVSplit",
    "gs",
    NerdTreeAction { event, tree ->
      val file = event.getData(CommonDataKeys.VIRTUAL_FILE) ?: return@NerdTreeAction
      if (file.isDirectory) return@NerdTreeAction
      injector.window.splitWindowVertical(event.dataContext.vim, file.path, focusNew = false)
      tree.requestFocus()
    },
  )
  register(
    "NERDTreeMapPreviewSplit",
    "gi",
    NerdTreeAction { event, tree ->
      val file = event.getData(CommonDataKeys.VIRTUAL_FILE) ?: return@NerdTreeAction
      if (file.isDirectory) return@NerdTreeAction
      injector.window.splitWindowHorizontal(event.dataContext.vim, file.path, focusNew = false)
      tree.requestFocus()
    },
  )
  register(
    "NERDTreeMapRefresh",
    "r",
    NerdTreeAction.ij("SynchronizeCurrentFile"),
  )
  register("NERDTreeMapToggleHidden", "I", NerdTreeAction.ij("ProjectView.ShowExcludedFiles"))
  register("NERDTreeMapNewFile", "n", NerdTreeAction.ij("NewFile"))
  register("NERDTreeMapNewDir", "N", NerdTreeAction.ij("NewDir"))
  register("NERDTreeMapDelete", "d", NerdTreeAction.ij($$"$Delete"))
  register("NERDTreeMapCut", "<C-x>", NerdTreeAction.ij($$"$Cut"))
  register("NERDTreeMapCopy", "y", NerdTreeAction.ij($$"$Copy"))
  register("NERDTreeMapPaste", "v", NerdTreeAction.ij($$"$Paste"))
  register("NERDTreeMapRename", "<C-r>", NerdTreeAction.ij("RenameElement"))
  register("NERDTreeMapRefreshRoot", "R", NerdTreeAction.ij("Synchronize"))
  register("NERDTreeMapMenu", "m", NerdTreeAction.ij("ShowPopupMenu"))
  register("NERDTreeMapQuit", "q", NerdTreeAction.ij("HideActiveWindow"))
  register(
    "NERDTreeMapToggleZoom",
    "A",
    NerdTreeAction.ij("MaximizeToolWindow"),
  )
}

fun closeEditorTree() {
  val quitOnOpen = VimPlugin.getVariableService()
    .getGlobalVariableValue("NERDTreeQuitOnOpen")
    ?.toVimNumber()?.value ?: 0
  if (quitOnOpen == 1) {
    ProjectManager.getInstance().openProjects.forEach { project ->
      ToolWindowManagerEx.getInstanceEx(project).getToolWindow(ToolWindowId.PROJECT_VIEW)?.hide()
    }
  }
}


private val lock = ReentrantReadWriteLock()
private var enabled = false

/**
 * Reloads the mappings every time the project view gets focus, so the changed `g:NERDTreeMap*` variables are applied
 * without restarting the IDE.
 */
private val focusListener = PropertyChangeListener { evt ->
  val newFocusOwner = evt.newValue as? Tree ?: return@PropertyChangeListener
  lock.read {
    if (!enabled) return@PropertyChangeListener
    for (project in ProjectManager.getInstance().openProjects) {
      val component = (ProjectView.getInstance(project) as ProjectViewImpl).component ?: continue
      if (SwingUtilities.isDescendingFrom(newFocusOwner, component)) {
        val dispatcher = NerdTree.NerdDispatcher.getInstance(project)
        dispatcher.reloadMappings()
        dispatcher.register(component)
        return@PropertyChangeListener
      }
    }
  }
}

private fun installDispatcher(project: Project) {
  lock.read {
    if (!enabled) return
    val dispatcher = NerdTree.NerdDispatcher.getInstance(project)
    dispatcher.register((ProjectView.getInstance(project) as ProjectViewImpl).component)
  }
}
