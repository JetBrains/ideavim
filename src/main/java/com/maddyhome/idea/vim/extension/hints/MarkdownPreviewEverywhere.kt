/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.extension.hints

import com.intellij.openapi.actionSystem.ActionManager
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.PlatformDataKeys
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.service
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.TextEditorWithPreview
import com.intellij.openapi.project.ProjectManager
import com.intellij.ui.jcef.JBCefBrowser
import com.intellij.ui.jcef.JBCefBrowserBase
import com.maddyhome.idea.vim.VimPlugin
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.extension.ShortcutDispatcher
import com.maddyhome.idea.vim.extension.VimExtension
import com.maddyhome.idea.vim.newapi.vim
import com.maddyhome.idea.vim.vimscript.model.datatypes.VimString
import java.awt.Component
import java.awt.KeyboardFocusManager
import java.awt.event.KeyEvent
import java.beans.PropertyChangeListener
import javax.swing.JComponent
import javax.swing.KeyStroke
import javax.swing.SwingUtilities

internal typealias MarkdownPreviewAction = (AnActionEvent, JBCefBrowser) -> Unit

internal class MarkdownPreviewEverywhere : VimExtension {
  companion object {
    const val PLUGIN_NAME = "MarkdownPreviewEverywhere"
  }

  override fun getName() = PLUGIN_NAME

  private var registeredComponent: JComponent? = null

  val focusListener = PropertyChangeListener { evt ->
    val newFocusOwner = evt.newValue as? JComponent
    val oldFocusOwner = evt.oldValue as? JComponent
    val dispatcher = service<MarkdownPreviewDispatcher>()
    if (oldFocusOwner != null && oldFocusOwner === registeredComponent) {
      dispatcher.unregisterCustomShortcutSet(oldFocusOwner)
      registeredComponent = null
    }
    if (newFocusOwner != null && findMarkdownPreviewBrowser(newFocusOwner) != null) {
      dispatcher.reloadMappings()
      dispatcher.register(newFocusOwner)
      registeredComponent = newFocusOwner
    }
  }

  override fun init() {
    KeyboardFocusManager.getCurrentKeyboardFocusManager().addPropertyChangeListener("focusOwner", focusListener)
  }

  override fun dispose() {
    KeyboardFocusManager.getCurrentKeyboardFocusManager().removePropertyChangeListener("focusOwner", focusListener)
    registeredComponent?.let { service<MarkdownPreviewDispatcher>().unregisterCustomShortcutSet(it) }
    registeredComponent = null
    super.dispose()
  }

  @Service
  internal class MarkdownPreviewDispatcher :
    ShortcutDispatcher<MarkdownPreviewAction>(PLUGIN_NAME, createMarkdownPreviewMappings(), MarkdownPreviewListener) {

    fun reloadMappings() = setMappings(createMarkdownPreviewMappings())

    override fun update(e: AnActionEvent) {
      e.presentation.isEnabled = true
      if ((e.inputEvent as? KeyEvent)?.keyCode == KeyEvent.VK_ESCAPE) {
        e.presentation.isEnabled = keyStrokes.isNotEmpty()
        keyStrokes.clear()
      }
    }

    override fun getActionUpdateThread() = ActionUpdateThread.EDT
  }
}

private object MarkdownPreviewListener : ShortcutDispatcher.Listener<MarkdownPreviewAction> {
  override fun onMatch(e: AnActionEvent, keyStrokes: MutableList<KeyStroke>, data: MarkdownPreviewAction) {
    keyStrokes.clear()
    val browser = findMarkdownPreviewBrowser(e.getData(PlatformDataKeys.CONTEXT_COMPONENT)) ?: return
    data(e, browser)
  }

  override fun onInvalid(e: AnActionEvent, keyStrokes: MutableList<KeyStroke>) {
    keyStrokes.clear()
    injector.messages.indicateError()
  }
}

internal fun findMarkdownPreviewBrowser(component: Component?): JBCefBrowser? {
  val browser = findBrowser(component) ?: return null
  if (!SwingUtilities.isDescendingFrom(component, browser.cefBrowser.uiComponent)) return null
  val isMarkdownPreview = ProjectManager.getInstance().openProjects.any { project ->
    FileEditorManager.getInstance(project).allEditors.any { editor ->
      editor is TextEditorWithPreview &&
        editor.file?.fileType?.name == MARKDOWN_FILE_TYPE &&
        SwingUtilities.isDescendingFrom(browser.component, editor.previewEditor.component)
    }
  }
  return if (isMarkdownPreview) browser else null
}

private fun findBrowser(component: Component?): JBCefBrowser? {
  var current = component
  while (current != null) {
    val browser = (current as? JComponent)?.getClientProperty(JBCefBrowserBase.JBCEFBROWSER_INSTANCE_PROP)
    if (browser is JBCefBrowser) return browser
    current = current.parent
  }
  return null
}

private const val MARKDOWN_FILE_TYPE = "Markdown"
private const val LINE_SCROLL_PX = 40

internal fun createMarkdownPreviewMappings(): Map<List<KeyStroke>, MarkdownPreviewAction> {
  val mappings = mutableMapOf<List<KeyStroke>, MarkdownPreviewAction>()

  fun register(variable: String, defaultMapping: String, action: MarkdownPreviewAction) {
    val mapping = (VimPlugin.getVariableService().getGlobalVariableValue(variable) as? VimString)?.value
      ?: defaultMapping
    mappings[injector.parser.parseKeys(mapping)] = action
  }

  fun scroll(js: String): MarkdownPreviewAction = { _, browser ->
    browser.cefBrowser.executeJavaScript(js, browser.cefBrowser.url, 0)
  }

  register("MarkdownPreviewMapScrollDown", "j", scroll("window.scrollBy(0, $LINE_SCROLL_PX)"))
  register("MarkdownPreviewMapScrollUp", "k", scroll("window.scrollBy(0, -$LINE_SCROLL_PX)"))
  register("MarkdownPreviewMapScrollHalfPageDown", "<C-D>", scroll("window.scrollBy(0, window.innerHeight / 2)"))
  register("MarkdownPreviewMapScrollHalfPageUp", "<C-U>", scroll("window.scrollBy(0, -window.innerHeight / 2)"))
  register("MarkdownPreviewMapScrollPageDown", "<C-F>", scroll("window.scrollBy(0, window.innerHeight)"))
  register("MarkdownPreviewMapScrollPageUp", "<C-B>", scroll("window.scrollBy(0, -window.innerHeight)"))
  register("MarkdownPreviewMapScrollTop", "gg", scroll("window.scrollTo(0, 0)"))
  register(
    "MarkdownPreviewMapScrollBottom",
    "G",
    scroll("window.scrollTo(0, document.documentElement.scrollHeight)"),
  )
  register("MarkdownPreviewMapFind", "/") { event, _ ->
    val action = ActionManager.getInstance().getAction("Markdown.Preview.Find") ?: return@register
    injector.actionExecutor.executeAction(null, action.vim, event.dataContext.vim)
  }
  mappings[injector.parser.parseKeys("<ESC>")] = { _, _ -> }

  return mappings
}
