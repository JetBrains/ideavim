/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.group.copy

import com.intellij.openapi.editor.impl.EditorId
import com.maddyhome.idea.vim.group.rpc.VimRemoteApiResolver
import com.maddyhome.idea.vim.put.PutCaretPlacement
import fleet.rpc.RemoteApi
import fleet.rpc.Rpc
import fleet.rpc.remoteApiDescriptor
import kotlinx.serialization.Serializable
import org.jetbrains.annotations.ApiStatus

/**
 * The IDE paste on the backend of split mode, with the text the frontend gives instead of the clipboard it syncs.
 *
 * The paste reaches the document of the frontend only after the call returns, so the backend places the caret and
 * tells where the put text is.
 */
@Rpc
@ApiStatus.Internal
interface PasteRemoteApi : RemoteApi<Unit> {
  /** Pastes [text] at [offset]. Null if the text can only be pasted through the clipboard. */
  suspend fun paste(
    editorId: EditorId,
    text: String,
    offset: Int,
    caretPlacement: PutCaretPlacement,
    isInsertMode: Boolean,
  ): PastedText?

  companion object {
    @JvmStatic
    suspend fun getInstance(): PasteRemoteApi {
      return VimRemoteApiResolver.resolve(remoteApiDescriptor<PasteRemoteApi>())
    }
  }
}

/** The positions of the first and the last character of the put text */
@Serializable
data class PastedText(val start: PastedPosition, val last: PastedPosition)

@Serializable
data class PastedPosition(val line: Int, val column: Int)
