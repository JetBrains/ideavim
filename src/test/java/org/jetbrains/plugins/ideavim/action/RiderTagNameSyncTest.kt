/*
 * Copyright 2003-2026 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action

import com.intellij.idea.TestFor
import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.util.Disposer
import com.maddyhome.idea.vim.KeyHandler
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.listener.pairedTagSyncEP
import com.maddyhome.idea.vim.newapi.vim
import com.maddyhome.idea.vim.riderFrontend.RiderTagNameSync
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInfo
import kotlin.test.assertEquals

@TestWithoutNeovim(
  reason = SkipNeovimReason.SEE_DESCRIPTION,
  description = "Simultaneous tag name editing is an IDE feature with no Neovim equivalent",
)
@TestFor(issues = ["VIM-4398"])
class RiderTagNameSyncTest : VimTestCase() {
  private lateinit var riderModule: Disposable

  @BeforeEach
  override fun setUp(testInfo: TestInfo) {
    super.setUp(testInfo)
    riderModule = Disposer.newDisposable(fixture.testRootDisposable)
    pairedTagSyncEP.point.registerExtension(RiderTagNameSync(), riderModule)
  }

  @Test
  fun `test deleting to the end of the opening tag name`() {
    doRazorTest("de", "<Edit${c}Form>\n  ...\n</EditForm>", "<Edit${c}>\n  ...\n</Edit>")
  }

  @Test
  fun `test deleting the name in the closing tag`() {
    doRazorTest("de", "<EditForm>\n  ...\n</${c}EditForm>", "<>\n  ...\n</${c}>")
  }

  @Test
  fun `test deleting the whole name`() {
    doRazorTest("diw", "<Edit${c}Form>\n  ...\n</EditForm>", "<${c}>\n  ...\n</>")
  }

  @Test
  fun `test swapping characters`() {
    doRazorTest("xp", "<${c}EditForm>\n  ...\n</EditForm>", "<d${c}EitForm>\n  ...\n</dEitForm>")
  }

  @Test
  fun `test replacing a character`() {
    doRazorTest("rX", "<${c}EditForm>\n  ...\n</EditForm>", "<${c}XditForm>\n  ...\n</XditForm>")
  }

  @Test
  fun `test changing case`() {
    doRazorTest("gUiw", "<${c}EditForm>\n  ...\n</EditForm>", "<${c}EDITFORM>\n  ...\n</EDITFORM>")
  }

  @Test
  fun `test deleting a visual selection`() {
    doRazorTest("vlld", "<${c}EditForm>\n  ...\n</EditForm>", "<${c}tForm>\n  ...\n</tForm>")
  }

  @Test
  fun `test changing the name`() {
    doRazorTest("cwdiv<Esc>", "<${c}EditForm>\n  ...\n</EditForm>", "<di${c}v>\n  ...\n</div>")
  }

  @Test
  fun `test changing the name in the closing tag`() {
    doRazorTest("ciwdiv<Esc>", "<EditForm>\n  ...\n</Edit${c}Form>", "<div>\n  ...\n</di${c}v>")
  }

  @Test
  fun `test changing the name and typing an attribute`() {
    doRazorTest("cwdiv id=\"a\"<Esc>", "<${c}EditForm>\n  ...\n</EditForm>", "<div id=\"a${c}\">\n  ...\n</div>")
  }

  @Test
  fun `test deleting a word in Insert mode`() {
    doRazorTest("ea<C-W>div<Esc>", "<${c}EditForm>\n  ...\n</EditForm>", "<di${c}v>\n  ...\n</div>")
  }

  @Test
  fun `test repeating a change of the name`() {
    doRazorTest("cwdiv<Esc>j0l.", "<${c}Foo>a</Foo>\n<Quux>b</Quux>", "<div>a</div>\n<di${c}v>b</div>")
  }

  @Test
  fun `test undo restores both names`() {
    doRazorTest("xu", "<${c}EditForm>\n  ...\n</EditForm>", "<${c}EditForm>\n  ...\n</EditForm>")
  }

  @Test
  fun `test one undo restores both names after a change`() {
    doRazorTest("cwdiv<Esc>u", "<${c}EditForm>\n  ...\n</EditForm>", "<${c}EditForm>\n  ...\n</EditForm>")
  }

  // In Rider the completion popup consumes Escape, and IdeaVim leaves Insert mode when the popup is closed
  @Test
  fun `test changing the name when Escape closes the completion popup`() {
    configureByTextX("Example.razor", "<${c}EditForm>\n  ...\n</EditForm>")
    typeText("cwdiv")
    ApplicationManager.getApplication().invokeAndWait {
      val editor = fixture.editor.vim
      editor.exitInsertMode(injector.executionContextManager.getEditorExecutionContext(editor))
      KeyHandler.getInstance().reset(editor)
    }
    assertState("<di${c}v>\n  ...\n</div>")
    typeText("u")
    assertState("<${c}EditForm>\n  ...\n</EditForm>")
  }

  @Test
  fun `test typing a new name after deleting the old one`() {
    doRazorTest("diwidiv<Esc>", "<Edit${c}Form>\n  ...\n</EditForm>", "<di${c}v>\n  ...\n</div>")
  }

  @Test
  fun `test typing a new name in the other tag after deleting the old one`() {
    doRazorTest("diwjjlidiv<Esc>", "<${c}Foo>\n...\n</Foo>", "<div>\n...\n</di${c}v>")
  }

  @Test
  fun `test putting a new name after deleting the old one`() {
    doRazorTest("xP", "<${c}b>a</b>", "<${c}b>a</b>")
  }

  @Test
  fun `test next change of the closing tag is mirrored as well`() {
    doRazorTest("cwdiv<Esc>jjciwspan<Esc>", "<${c}Foo>\n...\n</Foo>", "<span>\n...\n</spa${c}n>")
  }

  @Test
  fun `test leaving Insert mode in another editor`() {
    configureByTextX("Example.razor", "<${c}Foo>a</Foo>")
    val razor = fixture.editor.document
    typeText("cwdiv")
    configureByTextX("Other.txt", "text")
    typeText("<Esc>")
    assertEquals("<div>a</div>", razor.text)
  }

  @Test
  fun `test nested tags with the same name`() {
    doRazorTest("x", "<${c}div><div>a</div><div/></div>", "<${c}iv><div>a</div><div/></iv>")
  }

  @Test
  fun `test self-closing tag with a lambda`() {
    doRazorTest(
      "x",
      """<${c}Foo><Foo OnClick="() => Bar()" /></Foo>""",
      """<${c}oo><Foo OnClick="() => Bar()" /></oo>""",
    )
  }

  @Test
  fun `test tag whose name starts with the changed name`() {
    doRazorTest("x", "<${c}Foo><FooBar>a</FooBar></Foo>", "<${c}oo><FooBar>a</FooBar></oo>")
  }

  @Test
  fun `test changing both names with one command`() {
    doRazorTest(":s/[a-z]/x/g<CR>", "<${c}Foo>a</Foo>", "${c}<Fxx>x</Fxx>")
  }

  @Test
  fun `test changing one name with a substitute command`() {
    doRazorTest(":s/Foo/Bar/<CR>", "${c}<Foo>a</Foo>", "${c}<Bar>a</Bar>")
  }

  @Test
  fun `test changing both names with multiple carets`() {
    doRazorTest("x", "<${c}Foo>a</${c}Foo>", "<${c}oo>a</${c}oo>")
  }

  @Test
  fun `test deleting an attribute`() {
    doRazorTest("dw", "<Foo ${c}Bar=\"a\">a</Foo>", "<Foo ${c}=\"a\">a</Foo>")
  }

  @Test
  fun `test tag without a pair`() {
    doRazorTest("x", "<div><${c}br></div>", "<div><${c}r></div>")
  }

  @Test
  fun `test other files are left alone`() {
    doTest("x", "<${c}Foo>a</Foo>", "<${c}oo>a</Foo>", fileName = "Example.txt")
  }

  @Test
  fun `test other IDEs are left alone`() {
    Disposer.dispose(riderModule)
    doRazorTest("x", "<${c}Foo>a</Foo>", "<${c}oo>a</Foo>")
  }

  private fun doRazorTest(keys: String, before: String, after: String) {
    doTest(keys, before, after, fileName = "Example.razor")
  }
}
