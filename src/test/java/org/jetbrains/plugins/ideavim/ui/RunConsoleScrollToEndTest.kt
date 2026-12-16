/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.ui

import com.intellij.execution.filters.TextConsoleBuilderFactory
import com.intellij.execution.impl.ConsoleViewImpl
import com.intellij.execution.ui.ConsoleViewContentType
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.util.Disposer
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class RunConsoleScrollToEndTest : VimTestCase() {
  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `run console stays scrolled to the end with custom mappings`() {
    configureByText("")
    enterCommand("imap jj <Esc>")
    enterCommand("nmap j <Left>")
    enterCommand("nmap i <Up>")
    enterCommand("nmap k <Down>")
    enterCommand("nnoremap h i")
    enterCommand("let mapleader = ','")

    ApplicationManager.getApplication().invokeAndWait {
      val console = TextConsoleBuilderFactory.getInstance().createBuilder(fixture.project).console as ConsoleViewImpl
      Disposer.register(fixture.testRootDisposable, console)
      console.component
      repeat(500) { console.print("line ${it + 1}\n", ConsoleViewContentType.NORMAL_OUTPUT) }
      console.flushDeferredText()

      val editor = console.editor!!
      assertEquals(editor.document.textLength, editor.caretModel.offset)
    }
  }
}
