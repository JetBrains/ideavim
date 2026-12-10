/*
 * Copyright 2003-2023 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.action.copy

import com.intellij.codeInsight.editorActions.TextBlockTransferable
import com.intellij.ide.CopyPasteManagerEx
import com.intellij.ide.PasteProvider
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.DataContext
import com.intellij.openapi.application.ApplicationInfo
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.extensions.ExtensionPointName
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.util.BuildNumber
import com.intellij.testFramework.ExtensionTestUtil
import com.maddyhome.idea.vim.VimPlugin
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.group.copy.predatesRiderPasteFix
import com.maddyhome.idea.vim.ide.RiderProvider
import com.maddyhome.idea.vim.ide.riderEP
import com.maddyhome.idea.vim.newapi.vim
import com.maddyhome.idea.vim.state.mode.SelectionType
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.jetbrains.plugins.ideavim.annotations.TestWithoutPrimaryClipboard
import org.jetbrains.plugins.ideavim.rangeOf
import org.junit.jupiter.api.Assumptions.assumeFalse
import org.junit.jupiter.api.Test
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import java.awt.datatransfer.UnsupportedFlavorException
import java.awt.image.BufferedImage
import java.util.*
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * @author Alex Plate
 */
class PutViaIdeaTest : VimTestCase() {
  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT)
  @Test
  fun `test simple insert via idea`() {
    val before = "${c}Lorem ipsum dolor sit amet,"
    configureByText(before)
    enterCommand("set clipboard=ideaput")

    val vimEditor = fixture.editor.vim
    val context = injector.executionContextManager.getEditorExecutionContext(vimEditor)
    val registerService = injector.registerGroup
    registerService.storeText(vimEditor, context, '"', "legendary", SelectionType.CHARACTER_WISE)

    typeText("ve", "p")
    val after = "legendar${c}y ipsum dolor sit amet,"
    assertState(after)
  }

  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT)
  @Test
  fun `test insert several times`() {
    val before = "${c}I found it in a legendary land"
    configureByText(before)
    enterCommand("set clipboard=ideaput")

    val vimEditor = fixture.editor.vim
    val context = injector.executionContextManager.getEditorExecutionContext(vimEditor)
    val registerService = injector.registerGroup
    ApplicationManager.getApplication().runReadAction {
      registerService.storeText(
        vimEditor,
        context,
        vimEditor.primaryCaret(),
        before rangeOf "legendary",
        SelectionType.CHARACTER_WISE,
        false
      )
    }

    typeText("ppp")
    val after = "Ilegendarylegendarylegendar${c}y found it in a legendary land"
    assertState(after)
  }

  @Test
  fun `test insert doesn't clear existing elements`() {
    val randomUUID = UUID.randomUUID()
    val before = "${c}I found it in a legendary$randomUUID land"
    configureByText(before)
    enterCommand("set clipboard=ideaput")

    CopyPasteManager.getInstance().setContents(TextBlockTransferable("Fill", emptyList(), null))
    CopyPasteManager.getInstance().setContents(TextBlockTransferable("Buffer", emptyList(), null))

    VimPlugin.getRegister()
    val vimEditor = fixture.editor.vim
    val context = injector.executionContextManager.getEditorExecutionContext(vimEditor)
    val registerService = injector.registerGroup
    ApplicationManager.getApplication().runReadAction {
      registerService.storeText(
        vimEditor,
        context,
        vimEditor.primaryCaret(),
        before rangeOf "legendary$randomUUID",
        SelectionType.CHARACTER_WISE,
        false,
      )
    }

    val sizeBefore = CopyPasteManager.getInstance().allContents.size
    typeText("ve", "p")
    kotlin.test.assertEquals(sizeBefore, CopyPasteManager.getInstance().allContents.size)
  }

  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT)
  @Test
  fun `test put doesn't write the register text to the clipboard`() {
    configureByText("${c}Lorem ipsum")
    enterCommand("set clipboard=ideaput")
    CopyPasteManager.getInstance().setContents(StringSelection("dolor"))
    typeText("ye")
    val clipboardWrites = mutableListOf<String?>()
    CopyPasteManager.getInstance().addContentChangedListener(
      { _, newContent -> clipboardWrites += newContent?.getTransferData(DataFlavor.stringFlavor) as? String },
      fixture.testRootDisposable,
    )

    typeText("p")

    assertState("LLore${c}morem ipsum")
    assertEquals(emptyList(), clipboardWrites)
    assertEquals("dolor", CopyPasteManager.getInstance().contents?.getTransferData(DataFlavor.stringFlavor))
  }

  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT)
  @Test
  fun `test pasting from the plus register keeps the clipboard content`() {
    configureByText("${c}Lorem ipsum")
    enterCommand("set clipboard=ideaput")
    CopyPasteManager.getInstance().setContents(StringSelection("dolor"))

    typeText("\"+p")
    assertState("Ldolo${c}rorem ipsum")
    assertEquals("dolor", CopyPasteManager.getInstance().contents?.getTransferData(DataFlavor.stringFlavor))

    typeText("A <C-R>+")
    assertState("Ldolororem ipsum dolor${c}")
    assertEquals("dolor", CopyPasteManager.getInstance().contents?.getTransferData(DataFlavor.stringFlavor))
  }

  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT)
  @Test
  fun `test put keeps NUL characters`() {
    configureByText("${c}foo\u0000bar\nend\n")
    enterCommand("set clipboard=ideaput")

    typeText("yyjp")

    assertState("foo\u0000bar\nend\n${c}foo\u0000bar\n")
  }

  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT)
  @Test
  fun `test put in Rider doesn't write the register text to the clipboard`() {
    assumePlatformHasRiderPasteFix()
    pretendToBeRider()
    configureByText("${c}Lorem ipsum")
    enterCommand("set clipboard=ideaput")
    CopyPasteManager.getInstance().setContents(StringSelection("dolor"))
    typeText("ye")
    val clipboardWrites = mutableListOf<String?>()
    CopyPasteManager.getInstance().addContentChangedListener(
      { _, newContent -> clipboardWrites += newContent?.getTransferData(DataFlavor.stringFlavor) as? String },
      fixture.testRootDisposable,
    )

    typeText("p")

    assertState("LLore${c}morem ipsum")
    assertEquals(emptyList(), clipboardWrites)
  }

  @TestWithoutNeovim(SkipNeovimReason.NOT_VIM_TESTING)
  @Test
  fun `test only Rider 2026_3 builds before RIDER-144059 paste through the clipboard`() {
    assertTrue(predatesRiderPasteFix(buildNumber("263.7307.200")))
    assertTrue(predatesRiderPasteFix(buildNumber("263.7307.324")))
    assertFalse(predatesRiderPasteFix(buildNumber("263.7307.325")))
    assertFalse(predatesRiderPasteFix(buildNumber("262.9999.1")))
    assertFalse(predatesRiderPasteFix(buildNumber("271.1.1")))
  }

  private fun buildNumber(number: String) = checkNotNull(BuildNumber.fromString(number))

  private fun assumePlatformHasRiderPasteFix() {
    assumeFalse(predatesRiderPasteFix(ApplicationInfo.getInstance().build))
  }

  private fun pretendToBeRider() {
    val rider = object : RiderProvider {
      override fun isRider(): Boolean = true
    }
    riderEP.point.registerExtension(rider, fixture.testRootDisposable)
  }

  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT)
  @Test
  fun `test put pastes the register text when the clipboard holds an image`() {
    ExtensionTestUtil.maskExtensions(
      ExtensionPointName<PasteProvider>("com.intellij.customPasteProvider"),
      listOf(ClipboardImagePasteProvider()),
      fixture.testRootDisposable,
    )
    configureByText("${c}Lorem ipsum")
    enterCommand("set clipboard=ideaput")
    CopyPasteManager.getInstance().setContents(ImageTransferable())

    typeText("ye", "p")

    assertState("LLore${c}morem ipsum")
  }

  private class ImageTransferable : Transferable {
    override fun getTransferDataFlavors(): Array<DataFlavor> = arrayOf(DataFlavor.imageFlavor, DataFlavor.stringFlavor)
    override fun isDataFlavorSupported(flavor: DataFlavor): Boolean = flavor in transferDataFlavors
    override fun getTransferData(flavor: DataFlavor): Any = when (flavor) {
      DataFlavor.stringFlavor -> "image.png"
      DataFlavor.imageFlavor -> BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB)
      else -> throw UnsupportedFlavorException(flavor)
    }
  }

  // Reads the clipboard instead of the text to paste, as the image paste in Markdown does
  private class ClipboardImagePasteProvider : PasteProvider {
    override fun getActionUpdateThread(): ActionUpdateThread = ActionUpdateThread.BGT
    override fun isPastePossible(dataContext: DataContext): Boolean = true
    override fun isPasteEnabled(dataContext: DataContext): Boolean =
      CopyPasteManager.getInstance().areDataFlavorsAvailable(DataFlavor.imageFlavor)

    override fun performPaste(dataContext: DataContext) {
      val editor = CommonDataKeys.EDITOR.getData(dataContext) ?: return
      WriteCommandAction.runWriteCommandAction(editor.project) {
        editor.document.insertString(editor.caretModel.offset, "![image](image.png)")
      }
    }
  }

  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT)
  @Test
  fun `test insert block with newline`() {
    val before = """
            Lorem Ipsum
            $c
            Lorem ipsum dolor sit amet,

            Cras id tellus in ex imperdiet egestas.
    """.trimIndent()
    configureByText(before)
    enterCommand("set clipboard=ideaput")

    val vimEditor = fixture.editor.vim
    val context = injector.executionContextManager.getEditorExecutionContext(vimEditor)
    val registerService = injector.registerGroup
    ApplicationManager.getApplication().runReadAction {
      registerService.storeText(
        vimEditor,
        context,
        vimEditor.primaryCaret(),
        before rangeOf "\nLorem ipsum dolor sit amet,\n",
        SelectionType.CHARACTER_WISE,
        false,
      )
    }

    typeText("p")
    val after = """
            Lorem Ipsum
            
            Lorem ipsum dolor sit amet,
            
            Lorem ipsum dolor sit amet,
            
            Cras id tellus in ex imperdiet egestas.
    """.trimIndent()
    assertState(after)
  }

  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT)
  @TestWithoutPrimaryClipboard
  @Test
  fun `test insert block w1ith newline primary selection`() {
    val before = """
            A Discovery
            $c
            I found it in a legendary land

            hard by the torrent of a mountain pass.
    """.trimIndent()
    configureByText(before)
    enterCommand("set clipboard=ideaput")

    // For this particular test, we want to set exact this type of transferable
    CopyPasteManagerEx.getInstance().setContents(StringSelection("Hello"))

    typeText("\"+p", "\"+p")
    val after = """
            A Discovery
            HelloHello
            I found it in a legendary land
            
            hard by the torrent of a mountain pass.
    """.trimIndent()
    assertState(after)
  }

  @TestWithoutNeovim(SkipNeovimReason.DIFFERENT)
  @Test
  fun `test insert block w1ith newline clipboard selection`() {
    val before = """
            A Discovery
            $c
            I found it in a legendary land

            hard by the torrent of a mountain pass.
    """.trimIndent()
    configureByText(before)
    enterCommand("set clipboard=ideaput")

    // For this particular test, we want to set exact this type of transferable
    CopyPasteManagerEx.getInstance().setContents(StringSelection("Hello"))

    typeText("\"+p", "\"+p")
    val after = """
            A Discovery
            HelloHello
            I found it in a legendary land
            
            hard by the torrent of a mountain pass.
    """.trimIndent()
    assertState(after)
  }
}
