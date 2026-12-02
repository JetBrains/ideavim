/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.split

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * With `clipboard=ideaput` a put goes through the IDE paste, which the backend performs with the register text. The
 * system clipboard has to be the same afterwards.
 */
class PutClipboardSplitTest : IdeaVimStarterTestBase() {

  override fun ideaVimRcContent(): String = "set clipboard=ideaput\n"

  @Test
  fun `put with ideaput keeps the system clipboard`() {
    openFile(createFile("src/PutClipboard1.txt", "first line\nsecond line\n"))

    typeVim("yy")
    pause()
    setSystemClipboard("EXTERNAL")
    pause()

    typeVim("p")
    assertEditorContains("first line\nfirst line\nsecond line", "The yanked line should be put")
    pause(2000)

    assertEquals("EXTERNAL", systemClipboardText()) { "The put should not change the system clipboard" }
  }

  @Test
  fun `put with ideaput leaves the caret on the put text and is undone at once`() {
    openFile(createFile("src/PutClipboard2.txt", "alpha beta\n"))

    typeVim("yiw")
    pause()
    setSystemClipboard("EXTERNAL")
    pause()

    typeVim("P")
    assertEditorContains("alphaalpha beta", "The yanked word should be put")
    pause()
    typeVim("x")
    assertEditorContains("alphalpha beta", "The caret should be on the last character of the put text")

    typeVim("uu")
    assertEditorContains("alpha beta\n", "Two undos should undo the x and the put")
    assertEditorNotContains("alphaalpha")
    assertEquals("EXTERNAL", systemClipboardText()) { "The put should not change the system clipboard" }
  }

  @Test
  fun `put with ideaput sets the change marks`() {
    openFile(createFile("src/PutClipboard3.txt", "one two\n"))

    typeVim("yiw")
    typeVim("w")
    typeVim("P")
    assertEditorContains("one onetwo", "The yanked word should be put")
    pause()
    typeVim("`[x")
    assertEditorContains("one netwo", "The [ mark should be on the first character of the put text")
  }

  @Test
  fun `linewise put with ideaput leaves the caret on the first non-blank of the put line`() {
    openFile(createFile("src/PutClipboard4.txt", "  first\nsecond\n"))

    typeVim("yy")
    typeVim("j")
    typeVim("p")
    assertEditorContains("  first\nsecond\n  first\n", "The yanked line should be put")
    pause()
    typeVim("x")
    assertEditorContains("  first\nsecond\n  irst\n", "The caret should be on the first non-blank of the put line")
  }
}
