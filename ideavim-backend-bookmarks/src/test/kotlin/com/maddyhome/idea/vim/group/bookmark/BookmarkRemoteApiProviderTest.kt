/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package com.maddyhome.idea.vim.group.bookmark

import com.intellij.platform.rpc.backend.RemoteApiProvider
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.lang.reflect.Proxy

// VIM-4394
class BookmarkRemoteApiProviderTest {
  private val apiOnlyClassLoader = object : ClassLoader(javaClass.classLoader) {
    override fun loadClass(name: String, resolve: Boolean): Class<*> {
      if (name.startsWith("com.intellij.ide.bookmark.providers.")) throw ClassNotFoundException(name)
      return super.loadClass(name, resolve)
    }
  }

  @Test
  fun `implementation is visible from the module classloader`() {
    assertTrue(isBookmarksImplementationVisible(javaClass.classLoader))
  }

  @Test
  fun `implementation is not visible when only the API is`() {
    assertFalse(isBookmarksImplementationVisible(apiOnlyClassLoader))
  }

  @Test
  fun `provider registers when the platform sink cannot see the bookmarks implementation`() {
    val registeredDescriptors = mutableListOf<Any>()
    val platformSink = Proxy.newProxyInstance(apiOnlyClassLoader, arrayOf(RemoteApiProvider.Sink::class.java)) { _, _, args ->
      registeredDescriptors.add(args[0])
      null
    } as RemoteApiProvider.Sink

    with(BookmarkRemoteApiProvider()) { platformSink.remoteApis() }

    assertEquals(1, registeredDescriptors.size)
  }
}
