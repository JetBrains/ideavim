/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.rider

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledOnOs
import org.junit.jupiter.api.condition.OS

/** VIM-2129 */
abstract class RiderPutTestBase : IdeaVimRiderTestBase() {

  @AfterEach
  fun resetMode() {
    esc()
  }

  @Test
  fun `put leaves the clipboard untouched`() {
    setText(TEXT, caretAt = "World")
    setClipboard(CLIPBOARD)
    val historyBefore = clipboardHistory()

    typeVim("yiwP")

    assertText("Console.WriteLine(\"Hello, WorldWorld!\");\n")
    assertEquals(historyBefore, clipboardHistory())
  }

  @Test
  fun `put from the clipboard register after a put pastes the clipboard`() {
    setText(TEXT, caretAt = "World")
    setClipboard(CLIPBOARD)

    typeVim("yiwP")
    assertText("Console.WriteLine(\"Hello, WorldWorld!\");\n")
    typeVim("\"+P")

    assertText("Console.WriteLine(\"Hello, WorlclipdWorld!\");\n")
  }

  @Test
  fun `IDE paste after a put pastes the clipboard`() {
    setText(TEXT, caretAt = "World")
    setClipboard(CLIPBOARD)

    typeVim("yiwP")
    assertText("Console.WriteLine(\"Hello, WorldWorld!\");\n")
    invokeEditorAction("EditorPaste")

    assertText("Console.WriteLine(\"Hello, WorlclipdWorld!\");\n")
  }

  companion object {
    private const val TEXT = "Console.WriteLine(\"Hello, World!\");\n"
    private const val CLIPBOARD = "clip"
  }
}

class RiderPutTest : RiderPutTestBase()

@EnabledOnOs(OS.LINUX)
class RiderSplitPutTest : RiderPutTestBase() {
  override val splitMode: Boolean = true
}
