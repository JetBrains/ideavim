/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.api

import com.maddyhome.idea.vim.mark.DiffSide
import com.maddyhome.idea.vim.mark.Jump
import com.maddyhome.idea.vim.mark.JumpSource
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class VimJumpServiceBaseTest {
  private val scope = "project"
  private val path = "/project/Changed.txt"
  private val rightSide = JumpSource.Diff("diff-1", DiffSide.RIGHT, isInFile = true)

  private val jumpService = object : VimJumpServiceBase() {
    override var lastJumpTimeStamp: Long = 0
    override fun includeCurrentCommandAsNavigation(editor: VimEditor) {}
  }

  @Test
  fun `test an edit shifts jumps to the current file once in each window`() {
    val revision = JumpSource.Diff("diff-1", DiffSide.LEFT, isInFile = false)
    val jumps = listOf(
      Jump(3, 2, path, "file"),
      Jump(3, 2, path, "file", rightSide),
      Jump(3, 2, path, "file", revision),
      Jump(3, 2, "/other.txt", "file"),
      Jump(1, 2, path, "file"),
    )
    jumps.forEach { jumpService.addJump(scope, it, true) }
    jumpService.inheritJumps(scope, "split")

    jumpService.shiftJumps(LineShift(path, "file", firstAffectedLine = 3, lineDelta = 1))

    assertEquals(listOf(4, 4, 3, 3, 1), jumpService.getJumps(scope).map { it.line })
    assertEquals(jumpService.getJumps(scope), jumpService.getJumps("split"))
  }

  @Test
  fun `test navigation follows the retained jump when a deletion merges jumps`() {
    for (line in listOf(2, 7, 3, 8)) {
      jumpService.addJump(scope, Jump(line, 0, path, "file"), true)
    }
    jumpService.getJump(scope, -4)

    jumpService.shiftJumps(LineShift(path, "file", firstAffectedLine = 2, lineDelta = -1))

    assertEquals(listOf(6, 2, 7), jumpService.getJumps(scope).map { it.line })
    assertEquals(1, jumpService.getJumpSpot(scope))
    assertEquals(7, jumpService.getJump(scope, 1)?.line)
  }

  @Test
  fun `test a jump to the same place replaces the older one`() {
    jumpService.addJump(scope, Jump(3, 0, path, "file", rightSide), true)
    jumpService.addJump(scope, Jump(3, 4, path, "file", rightSide), true)

    assertEquals(listOf(Jump(3, 4, path, "file", rightSide)), jumpService.getJumps(scope))
  }

  @Test
  fun `test the same line in a diff and in a plain editor are kept as two jumps`() {
    jumpService.addJump(scope, Jump(3, 0, path, "file", rightSide), true)
    jumpService.addJump(scope, Jump(3, 0, path, "file", JumpSource.File), true)

    assertEquals(
      listOf(Jump(3, 0, path, "file", rightSide), Jump(3, 0, path, "file", JumpSource.File)),
      jumpService.getJumps(scope),
    )
  }

  @Test
  fun `test removing a plain file jump keeps the diff jump on the same line`() {
    jumpService.addJump(scope, Jump(3, 0, path, "file", rightSide), true)
    jumpService.addJump(scope, Jump(3, 0, path, "file", JumpSource.File), true)

    jumpService.removeJump(scope, Jump(3, 0, path, "file", JumpSource.File))

    assertEquals(listOf(Jump(3, 0, path, "file", rightSide)), jumpService.getJumps(scope))
  }

  @Test
  fun `test removing a jump removes it whatever its column`() {
    jumpService.addJump(scope, Jump(3, 2, path, "file"), true)

    jumpService.removeJump(scope, Jump(3, 0, path, "file"))

    assertEquals(emptyList(), jumpService.getJumps(scope))
  }
}
