/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.group.bookmark

import com.intellij.platform.rpc.backend.RemoteApiProvider
import fleet.rpc.remoteApiDescriptor

/**
 * Registers [BookmarkRemoteApiImpl] as the backend RPC handler for [BookmarkRemoteApi].
 *
 * This exact class ships in two content modules that share this source:
 * - `IdeaVIM.ideavim-backend-bookmarks` depends on `intellij.platform.bookmarks` and is only
 *   enabled on IDEs where that module exists (2026.2+, where the bookmarks implementation was moved
 *   out of the monolith into a separate plugin module; the API, e.g. `BookmarksManager`, stayed in core).
 * - `IdeaVIM.ideavim-backend-bookmarks-core` has no such dependency and is enabled everywhere;
 *   on 2026.1 and earlier the bookmark classes are part of platform core.
 *
 * To keep the two from double-registering, each instance registers only when the bookmarks
 * implementation is actually resolvable from *its own* classloader. On 2026.2+ that is true only for the
 * module-backed variant; on <=2026.1 only for the core-backed variant. Exactly one registers per
 * IDE, and neither ever hits [NoClassDefFoundError] because the impl is instantiated lazily and
 * only after this guard passes.
 */
internal class BookmarkRemoteApiProvider : RemoteApiProvider {
  override fun RemoteApiProvider.Sink.remoteApis() {
    // Not `javaClass`: inside this extension it is the platform's Sink, loaded by the platform classloader
    if (!isBookmarksImplementationVisible(BookmarkRemoteApiProvider::class.java.classLoader)) return
    remoteApi(remoteApiDescriptor<BookmarkRemoteApi>()) {
      BookmarkRemoteApiImpl()
    }
  }
}

internal fun isBookmarksImplementationVisible(classLoader: ClassLoader): Boolean = try {
  // `initialize = false`: only check visibility, don't run the static initializer
  Class.forName("com.intellij.ide.bookmark.providers.LineBookmarkProvider", false, classLoader)
  true
} catch (_: Throwable) {
  false
}
