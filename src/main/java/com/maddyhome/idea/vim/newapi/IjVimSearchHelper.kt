/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.newapi

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.progress.ProgressManager
import com.intellij.openapi.progress.util.PotemkinProgress
import com.intellij.openapi.project.Project
import com.maddyhome.idea.vim.api.ImmutableVimCaret
import com.maddyhome.idea.vim.api.VimEditor
import com.maddyhome.idea.vim.api.VimSearchHelperBase
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.common.TextRange
import com.maddyhome.idea.vim.helper.MessageHelper
import com.maddyhome.idea.vim.helper.PsiHelper
import com.maddyhome.idea.vim.helper.findMisspelledWords
import it.unimi.dsi.fastutil.ints.IntComparator
import it.unimi.dsi.fastutil.ints.IntComparators
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource


internal class IjVimSearchHelper : VimSearchHelperBase() {
  companion object {
    private val logger = Logger.getInstance(IjVimSearchHelper::class.java.name)
    private val QUICK_SEARCH_TIME_LIMIT = 200.milliseconds
  }

  /**
   * The search runs on the EDT, so it can only be interrupted through a progress that handles <Esc> itself. While it
   * exists, that progress swallows other keys, so it's only used to search again when a quick attempt takes too long.
   * Nested in another progress, such as a macro's, the search can't be interrupted.
   */
  override fun interruptibly(editor: VimEditor, search: (isCancelled: () -> Boolean) -> TextRange?): TextRange? {
    val project = editor.ij.project
    if (project == null || !canShowProgress()) return search { false }

    val deadline = TimeSource.Monotonic.markNow() + QUICK_SEARCH_TIME_LIMIT
    try {
      return search { deadline.hasPassedNow() }
    } catch (_: CancellationException) {
      return searchWithProgress(editor, project, search)
    }
  }

  private fun searchWithProgress(
    editor: VimEditor,
    project: Project,
    search: (isCancelled: () -> Boolean) -> TextRange?,
  ): TextRange? {
    val progress = PotemkinProgress(
      MessageHelper.message("search.progress.title"),
      project,
      null,
      MessageHelper.message("search.progress.stop"),
    )
    var result: TextRange? = null
    progress.runInSwingThread {
      result = try {
        search {
          progress.interact()
          progress.isCanceled
        }
      } catch (_: CancellationException) {
        null
      }
    }
    if (progress.isCanceled) {
      injector.messages.showErrorMessage(editor, injector.messages.message("message.search.interrupted"))
    }
    return result
  }

  private fun canShowProgress(): Boolean =
    ApplicationManager.getApplication().isDispatchThread && !ProgressManager.getInstance().hasProgressIndicator()

  override fun findMethodEnd(editor: VimEditor, caret: ImmutableVimCaret, count: Int): Int {
    // TODO add it to PsiService
    return PsiHelper.findMethodEnd(editor.ij, caret.ij.offset, count)
  }

  override fun findMethodStart(editor: VimEditor, caret: ImmutableVimCaret, count: Int): Int {
    // TODO add it to PsiService
    return PsiHelper.findMethodStart(editor.ij, caret.ij.offset, count)
  }

  override fun findMisspelledWord(editor: VimEditor, caret: ImmutableVimCaret, count: Int): Int {
    val startOffset: Int
    val endOffset: Int
    val skipCount: Int
    val offsetOrdering: IntComparator

    if (count < 0) {
      startOffset = 0
      endOffset = caret.offset - 1
      skipCount = -count - 1
      offsetOrdering = IntComparators.OPPOSITE_COMPARATOR
    } else {
      startOffset = caret.offset + 1
      endOffset = editor.ij.document.textLength
      skipCount = count - 1
      offsetOrdering = IntComparators.NATURAL_COMPARATOR
    }

    // TODO add it to PsiService
    return findMisspelledWords(editor.ij, startOffset, endOffset, skipCount, offsetOrdering)
  }
}
