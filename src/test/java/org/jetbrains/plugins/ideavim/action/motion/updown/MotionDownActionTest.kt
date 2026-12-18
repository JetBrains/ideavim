/*
 * Copyright 2003-2023 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

@file:Suppress("RemoveCurlyBracesFromTemplate")

package org.jetbrains.plugins.ideavim.action.motion.updown

import com.intellij.codeInsight.daemon.impl.HintRenderer
import com.intellij.idea.TestFor
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.editor.CustomFoldRegion
import com.intellij.openapi.editor.CustomFoldRegionRenderer
import com.intellij.openapi.editor.markup.TextAttributes
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.state.mode.Mode
import com.maddyhome.idea.vim.state.mode.SelectionType
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Test
import java.awt.Graphics2D
import java.awt.geom.Rectangle2D

/**
 * @author Alex Plate
 */
class MotionDownActionTest : VimTestCase() {
  @Test
  fun `test motion down with CTRL-J`() {
    doTest(
      "<C-J>",
      """
        |Lorem ipsum
        |
        |Lorem ${c}ipsum dolor sit amet,
        |consectetur adipiscing elit
        |Sed in orci mauris.
        |Cras id tellus in ex imperdiet egestas.
      """.trimMargin(),
      """
        |Lorem ipsum
        |
        |Lorem ipsum dolor sit amet,
        |consec${c}tetur adipiscing elit
        |Sed in orci mauris.
        |Cras id tellus in ex imperdiet egestas.
      """.trimMargin(),
    )
  }

  @Test
  fun `test motion down with CTRL-J in Visual`() {
    doTest(
      "v<C-J>",
      """
        |Lorem ipsum
        |
        |Lorem ${c}ipsum dolor sit amet,
        |consectetur adipiscing elit
        |Sed in orci mauris.
        |Cras id tellus in ex imperdiet egestas.
      """.trimMargin(),
      """
        |Lorem ipsum
        |
        |Lorem ${s}ipsum dolor sit amet,
        |consec${c}t${se}etur adipiscing elit
        |Sed in orci mauris.
        |Cras id tellus in ex imperdiet egestas.
      """.trimMargin(),
      Mode.VISUAL(SelectionType.CHARACTER_WISE),
    )
  }

  @Test
  fun `test motion down with CTRL-J in Operator-pending`() {
    doTest(
      "d<C-J>",
      """
        |Lorem ipsum
        |
        |Lorem ${c}ipsum dolor sit amet,
        |consectetur adipiscing elit
        |Sed in orci mauris.
        |Cras id tellus in ex imperdiet egestas.
      """.trimMargin(),
      """
        |Lorem ipsum
        |
        |${c}Sed in orci mauris.
        |Cras id tellus in ex imperdiet egestas.
      """.trimMargin(),
    )
  }

  @Test
  fun `test motion down in visual block mode`() {
    val keys = "<C-V>2kjjj"
    val before = """
            A Discovery

            I |found| it in a legendary land
            al|l roc|ks and lavender and tufted grass,
            wh|${c}ere i|t was settled on some sodden sand
            ha|rd by| the torrent of a mountain pass.
    """.trimIndent()
    val after = """
            A Discovery

            I |found| it in a legendary land
            al|l roc|ks and lavender and tufted grass,
            wh|${s}e${se}re i|t was settled on some sodden sand
            ha|${s}r${se}d by| the torrent of a mountain pass.
    """.trimIndent()
    doTest(keys, before, after, Mode.VISUAL(SelectionType.BLOCK_WISE))
  }

  @Test
  fun `test motion down in visual block mode with dollar motion`() {
    val keys = "<C-V>\$jj"
    val before = """
            A Discovery

            I |${c}found it in a legendary land
            al|l rocks and lavender and tufted grass,
            wh|ere it was settled on some sodden sand[additional Chars]
            hard by the torrent of a mountain pass.
    """.trimIndent()
    val after = """
            A Discovery

            I |${s}found it in a legendary lan${c}d${se}
            al|${s}l rocks and lavender and tufted grass${c},${se}
            wh|${s}ere it was settled on some sodden sand[additional Chars]${c}${se}
            hard by the torrent of a mountain pass.
    """.trimIndent()
    doTest(keys, before, after, Mode.VISUAL(SelectionType.BLOCK_WISE))
  }

  @Test
  fun `test motion down in visual block mode with dollar motion2`() {
    val keys = "i<C-O>d<ESC>"
    val before = """
            A Discovery

            I |${c}found it in a legendary land
            al|l rocks and lavender and tufted grass,
            wh|ere it was settled on some sodden sand[additional Chars]
            hard by the torrent of a mountain pass.
    """.trimIndent()
    """
            A Discovery

            I |${s}found it in a legendary lan${c}d${se}
            al|${s}l rocks and lavender and tufted grass${c},${se}
            wh|${s}ere it was settled on some sodden sand[additional Chars]${c}${se}
            hard by the torrent of a mountain pass.
    """.trimIndent()
    configureByTextX("aa.txt", before)
    typeText(keys)
//    println("Mode: " + mode())
//    doTest(keys, before, after, MyMode.VISUAL(SelectionType.BLOCK_WISE))
  }

  @Test
  @Disabled
  fun `test motion down in visual block mode with dollar motion3`() {
    val keys = "v"
    val before = """
            A Discovery

            I |${c}found it in a legendary land
            al|l rocks and lavender and tufted grass,
            wh|ere it was settled on some sodden sand[additional Chars]
            hard by the torrent of a mountain pass.
    """.trimIndent()
    """
            A Discovery

            I |${s}found it in a legendary lan${c}d${se}
            al|${s}l rocks and lavender and tufted grass${c},${se}
            wh|${s}ere it was settled on some sodden sand[additional Chars]${c}${se}
            hard by the torrent of a mountain pass.
    """.trimIndent()
    configureByTextX("aa.txt", before)
    typeText(keys)
    println("register " + this.register("'<"))
    println("Mode: " + mode())
    typeText("h")
    println("register " + this.register("'<"))
    typeText(":")
    println("register " + this.register("'<"))
//    println("Mode: " + mode())
//    doTest(keys, before, after, MyMode.VISUAL(SelectionType.BLOCK_WISE))
  }

  @Test
  fun `test last column after line deletion`() {
    val keys = listOf("Vd", "j")
    val before = """
            I found it in a ${c}legendary land
            
            all rocks and lavender and tufted grass,
    """.trimIndent()
    val after = """
            
            ${c}all rocks and lavender and tufted grass,
    """.trimIndent()
    doTest(keys, before, after, Mode.NORMAL())
  }

  @Test
  fun `test with inlays - move down from line with preceding inlay keeps screen column`() {
    val keys = injector.parser.parseKeys("j")
    val before = """
            I found it in a ${c}legendary land
            all rocks and lavender and tufted grass,
    """.trimIndent()
    val after = """
            I found it in a legendary land
            all rocks and lavende${c}r and tufted grass,
    """.trimIndent()
    configureByText(before)
    addInlay(offset = 2, relatesToPrecedingText = false, widthInColumns = 5)
    typeText(keys)
    assertState(after)
  }

  @Test
  fun `test with inlays - move down onto line with preceding inlay keeps screen column`() {
    val keys = injector.parser.parseKeys("j")
    val before = """
            I found it in a ${c}legendary land
            all rocks and lavender and tufted grass,
    """.trimIndent()
    val after = """
            I found it in a legendary land
            all rocks a${c}nd lavender and tufted grass,
    """.trimIndent()
    configureByText(before)
    addInlay(before.indexOf("rocks"), relatesToPrecedingText = false, widthInColumns = 5)
    typeText(keys)
    assertState(after)
  }

  @Test
  fun `test with inlays - move down from line with preceding inlay to line with preceding inlay`() {
    val keys = injector.parser.parseKeys("j")
    val before = """
            I found it in a ${c}legendary land
            all rocks and lavender and tufted grass,
    """.trimIndent()
    val after = """
            I found it in a legendary land
            all rocks and la${c}vender and tufted grass,
    """.trimIndent()
    configureByText(before)
    ApplicationManager.getApplication().invokeAndWait {
      fixture.editor.inlayModel.addInlineElement(before.indexOf("rocks"), HintRenderer("Hello"))
      fixture.editor.inlayModel.addInlineElement(before.indexOf("found"), HintRenderer("Hello"))
    }
    typeText(keys)
    assertState(after)
  }

  @Test
  fun `test with inlays - move down from long line with inlay to correct column`() {
    val keys = injector.parser.parseKeys("j")
    val before = """
            I found it in a legendary ${c}land
            all rocks and lavender
    """.trimIndent()
    val after = """
            I found it in a legendary land
            all rocks and lavende${c}r
    """.trimIndent()
    configureByText(before)
    ApplicationManager.getApplication().invokeAndWait {
      fixture.editor.inlayModel.addInlineElement(before.indexOf("found"), HintRenderer("Hello"))
    }
    typeText(keys)
    assertState(after)
  }

  @Test
  fun `test with inlays - move down from line with inlay and back to correct column`() {
    val keys = injector.parser.parseKeys("jk")
    val before = """
            I found it in a legendary ${c}land
            all rocks and lavender
    """.trimIndent()
    val after = """
            I found it in a legendary ${c}land
            all rocks and lavender
    """.trimIndent()
    configureByText(before)
    ApplicationManager.getApplication().invokeAndWait {
      fixture.editor.inlayModel.addInlineElement(before.indexOf("found"), HintRenderer("Hello"))
    }
    typeText(keys)
    assertState(after)
  }

  @Test
  fun `test motion up down without inlays`() {
    val keys = injector.parser.parseKeys("jk")
    val before = """
            I found ${c}it in a legendary land
            all rocks and lavender
    """.trimIndent()
    val after = """
            I found ${c}it in a legendary land
            all rocks and lavender
    """.trimIndent()
    configureByText(before)
    typeText(keys)
    assertState(after)
  }

  @Test
  fun `test with inlays - long line moving onto shorter line with inlay before caret`() {
    val keys = injector.parser.parseKeys("j")
    val before = """
            I found it in a legendary ${c}land
            all rocks and lavender
    """.trimIndent()
    val after = """
            I found it in a legendary land
            all rocks and lavende${c}r
    """.trimIndent()
    configureByText(before)
    addInlay(before.indexOf("rocks"), relatesToPrecedingText = false, widthInColumns = 5)
    typeText(keys)
    assertState(after)
  }

  @Test
  fun `test with inlays - long line moving onto shorter line with trailing inlay`() {
    val keys = injector.parser.parseKeys("j")
    val before = """
            I found it in a legendary la${c}nd
            all rocks and lavender
            and tufted grass,
    """.trimIndent()
    val after = """
            I found it in a legendary land
            all rocks and lavende${c}r
            and tufted grass,
    """.trimIndent()
    configureByText(before)
    val inlayOffset = fixture.editor.document.getLineEndOffset(1)
    ApplicationManager.getApplication().invokeAndWait {
      fixture.editor.inlayModel.addInlineElement(inlayOffset, HintRenderer("Hello"))
    }
    typeText(keys)
    assertState(after)
  }

  @Test
  fun `test with inlays - move down onto line with inlay and back to correct column`() {
    val keys = injector.parser.parseKeys("jk")
    val before = """
            I found it in a legendary ${c}land
            all rocks and lavender
    """.trimIndent()
    val after = """
            I found it in a legendary ${c}land
            all rocks and lavender
    """.trimIndent()
    configureByText(before)
    ApplicationManager.getApplication().invokeAndWait {
      fixture.editor.inlayModel.addInlineElement(before.indexOf("rocks"), HintRenderer("Hello"))
    }
    typeText(keys)
    assertState(after)
  }

  @TestFor(issues = ["VIM-4007"])
  @Test
  fun `test with inlays - move down from visual column of inlay instead of visual column of character`() {
    doTest(
      listOf("j"),
      """
        |A Discovery
        |${c}
        |I found it in a legendary land
        |all rocks and lavender and tufted grass,
        |where it was settled on some sodden sand
        |hard by the torrent of a mountain pass.
      """.trimMargin(),
      """
        |A Discovery
        |
        |${c}I found it in a legendary land
        |all rocks and lavender and tufted grass,
        |where it was settled on some sodden sand
        |hard by the torrent of a mountain pass.
      """.trimMargin()
    ) {
      // When an inlay is inserted at an offset, a visual column is inserted for it before the offset. When IdeaVim
      // moves the caret, it tries to keep the caret on text characters, so skips the visual column of the inlay.
      // (Normal IntelliJ editor will move the caret to either side of the inlay - so the logical position stays the
      // same, but the visual position changes).
      // However, if IdeaVim doesn't move the caret, or if the inlay is added after the caret was last moved, it might
      // be positioned on the wrong visual column for the offset. VIM-4007 shows this scenario by opening a file on
      // a blank line, then IntelliJ adds an inlay for LLM code generation. Because the caret was on the wrong visual
      // column, the calculation to move to up to the same column resulted in a negative number.
      // This puts the caret on the wrong visual column (the inlay, not the text character).
      addInlay(12, true, 10)
      assertVisualPosition(1, 0)
    }
  }

  @Test
  fun `test motion to the last empty line`() {
    doTest(
      "j",
      """
            I found it in a legendary ${c}land
            
      """.trimIndent(),
      """
            I found it in a legendary land
            ${c}
      """.trimIndent(),
      Mode.NORMAL(),
    )
  }

  @Test
  fun `test move on two empty strings`() {
    doTest(
      "\$j",
      """
            |${c}
            |
      """.trimMargin(),
      """
            |
            |${c}
      """.trimMargin(),
      Mode.NORMAL(),
    )
  }

  @TestFor(issues = ["VIM-4390"])
  @Test
  fun `test with inlays - move down keeps screen column when padding inlay aligns table cells`() {
    configureByText(
      """
        || a | ${c}b |
        || long text | c |
      """.trimMargin()
    )
    addInlay(offset = "| a ".length, relatesToPrecedingText = true, widthInColumns = 8)
    typeText("j")
    assertState(
      """
        || a | b |
        || long text | ${c}c |
      """.trimMargin()
    )
  }

  @TestFor(issues = ["VIM-4390"])
  @Test
  fun `test with inlays - move down keeps screen column with parameter hints of different widths`() {
    configureByText(
      """
        |outline(
        |    slot.x + ${c}left,
        |    slot.x + left + 16,
        |)
      """.trimMargin()
    )
    addInlay(offset = "outline(\n    ".length, relatesToPrecedingText = false, widthInColumns = "x = ".length)
    addInlay(
      offset = "outline(\n    slot.x + left,\n    ".length,
      relatesToPrecedingText = false,
      widthInColumns = "width = ".length,
    )
    typeText("j")
    assertState(
      """
        |outline(
        |    slot.x + left,
        |    slot.${c}x + left + 16,
        |)
      """.trimMargin()
    )
  }

  @Test
  fun `test with inlays - move down ignores inlay inside collapsed fold`() {
    configureByText(
      """
        |foo(bar(x), ${c}yyyyyy)
        |abcdefghijklmnopqrstuvwxyz
      """.trimMargin()
    )
    addCollapsedFold("bar(x)", "...")
    addInlay(offset = "foo(bar(".length, relatesToPrecedingText = false, widthInColumns = 6)
    typeText("j")
    assertState(
      """
        |foo(bar(x), yyyyyy)
        |abcdefghi${c}jklmnopqrstuvwxyz
      """.trimMargin()
    )
  }

  @Test
  fun `test with inlays - move down counts inlay after multiline fold`() {
    configureByText(
      """
        |aa{
        |bb
        |}cc(x, ${c}yyyyyy)
        |abcdefghijklmnopqrstuvwxyz
      """.trimMargin()
    )
    addCollapsedFold("{\nbb\n}", "{...}")
    addInlay(offset = "aa{\nbb\n}cc(".length, relatesToPrecedingText = false, widthInColumns = 6)
    typeText("j")
    assertState(
      """
        |aa{
        |bb
        |}cc(x, yyyyyy)
        |abcdefghijklmnopqrs${c}tuvwxyz
      """.trimMargin()
    )
  }

  private fun addCollapsedFold(text: String, placeholder: String) {
    val start = fixture.editor.document.text.indexOf(text)
    ApplicationManager.getApplication().invokeAndWait {
      val foldingModel = fixture.editor.foldingModel
      foldingModel.runBatchFoldingOperation {
        foldingModel.addFoldRegion(start, start + text.length, placeholder)!!.isExpanded = false
      }
    }
  }

  @Test
  fun `test preserve column position between kj`() {
    doTest(
      "kj", """
      line
      line${c}long
    """.trimIndent(),
      """
      line
      line${c}long
    """.trimIndent()
    )
  }

  @Test
  fun `test preserve column position between kj 2 columns`() {
    doTest(
      "kj", """
      line
      linel${c}ong
    """.trimIndent(),
      """
      line
      linel${c}ong
    """.trimIndent()
    )
  }

  @TestWithoutNeovim(SkipNeovimReason.FOLDING)
  @Test
  fun `test count motion down counts rendered doc comment as one line`() {
    configureByText(
      """
        |${c}class Foo {
        |    /**
        |     * Alpha doc.
        |     */
        |    int alpha;
        |
        |    /**
        |     * Beta doc.
        |     */
        |    int beta;
        |
        |    /**
        |     * Gamma doc.
        |     */
        |    int gamma;
        |    int delta;
        |}
      """.trimMargin(),
    )
    renderDocComment(1, 3)
    renderDocComment(6, 8)
    renderDocComment(11, 13)

    typeText("8j")

    assertState(
      """
        |class Foo {
        |    /**
        |     * Alpha doc.
        |     */
        |    int alpha;
        |
        |    /**
        |     * Beta doc.
        |     */
        |    int beta;
        |
        |    /**
        |     * Gamma doc.
        |     */
        |${c}    int gamma;
        |    int delta;
        |}
      """.trimMargin(),
    )
  }

  private fun renderDocComment(startLine: Int, endLine: Int) {
    ApplicationManager.getApplication().invokeAndWait {
      val editor = fixture.editor
      editor.foldingModel.runBatchFoldingOperation {
        editor.foldingModel.addCustomLinesFolding(
          startLine,
          endLine,
          object : CustomFoldRegionRenderer {
            override fun calcWidthInPixels(region: CustomFoldRegion) = 100
            override fun calcHeightInPixels(region: CustomFoldRegion) = editor.lineHeight
            override fun paint(
              region: CustomFoldRegion,
              g: Graphics2D,
              targetRegion: Rectangle2D,
              textAttributes: TextAttributes,
            ) {
            }
          },
        )
      }
    }
  }
}
