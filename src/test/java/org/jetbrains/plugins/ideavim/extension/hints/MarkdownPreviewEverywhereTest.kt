/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.extension.hints

import com.intellij.openapi.actionSystem.ex.ActionUtil
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.service
import com.maddyhome.idea.vim.VimPlugin
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.extension.hints.MarkdownPreviewEverywhere
import com.maddyhome.idea.vim.extension.hints.createMarkdownPreviewMappings
import com.maddyhome.idea.vim.extension.hints.findMarkdownPreviewBrowser
import com.maddyhome.idea.vim.vimscript.model.datatypes.VimString
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.awt.KeyboardFocusManager
import java.beans.PropertyChangeEvent
import javax.swing.JPanel

class MarkdownPreviewEverywhereTest : VimTestCase() {

  @Test
  fun `test default mappings`() {
    val mappings = createMarkdownPreviewMappings()
    for (keys in listOf("j", "k", "<C-D>", "<C-U>", "<C-F>", "<C-B>", "gg", "G", "/")) {
      assertNotNull(mappings[injector.parser.parseKeys(keys)], "`$keys` should be mapped by default")
    }
  }

  @Test
  fun `test mappings can be changed with variables`() {
    VimPlugin.getVariableService().storeGlobalVariable("MarkdownPreviewMapScrollDown", VimString("<C-N>"))
    val mappings = createMarkdownPreviewMappings()
    assertNull(mappings[injector.parser.parseKeys("j")], "`j` should not be mapped after remapping it to <C-N>")
    assertNotNull(mappings[injector.parser.parseKeys("<C-N>")], "<C-N> should scroll down after remapping")
  }

  @Test
  fun `test component outside of a browser is not a markdown preview`() {
    onEdt {
      val component = JPanel()
      assertNull(findMarkdownPreviewBrowser(component))

      val extension = MarkdownPreviewEverywhere()
      extension.focusListener.propertyChange(focusOwnerChange(from = null, to = component))
      assertFalse(
        ActionUtil.getActions(component).contains(service<MarkdownPreviewEverywhere.MarkdownPreviewDispatcher>()),
        "Scroll keys must not be registered outside of the Markdown preview",
      )
    }
  }

  private fun focusOwnerChange(from: Any?, to: Any?) =
    PropertyChangeEvent(KeyboardFocusManager.getCurrentKeyboardFocusManager(), "focusOwner", from, to)

  private fun onEdt(block: () -> Unit) {
    ApplicationManager.getApplication().invokeAndWait(block)
  }
}
