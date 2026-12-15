/*
 * Copyright 2003-2023 The IdeaVim authors
 *
 * Use of this source code is governed by an MIT-style
 * license that can be found in the LICENSE.txt file or at
 * https://opensource.org/licenses/MIT.
 */

package org.jetbrains.plugins.ideavim.extension.multiplecursors

import com.intellij.openapi.application.ApplicationManager
import com.maddyhome.idea.vim.api.injector
import com.maddyhome.idea.vim.newapi.vim
import com.maddyhome.idea.vim.state.mode.Mode
import com.maddyhome.idea.vim.state.mode.SelectionType
import org.jetbrains.plugins.ideavim.SkipNeovimReason
import org.jetbrains.plugins.ideavim.TestWithoutNeovim
import org.jetbrains.plugins.ideavim.VimBehaviorDiffers
import org.jetbrains.plugins.ideavim.VimTestCase
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInfo

class VimMultipleCursorsExtensionTest : VimTestCase() {

  @BeforeEach
  override fun setUp(testInfo: TestInfo) {
    super.setUp(testInfo)
    enableExtensions("multiple-cursors")
  }

  @Test
  fun testNotWholeOccurrence() {
    val before = """Int
      |Integer
      |I${c}nt
      |Integer
      |Integer
      |Int
      |Intger
    """.trimMargin()
    configureByText(before)

    typeText(injector.parser.parseKeys("g<C-n>" + "<C-n>".repeat(before.count { it == '\n' } - 1)))

    val after = """${s}Int$se
      |Integer
      |${s}Int$se
      |${s}Int${se}eger
      |${s}Int${se}eger
      |${s}Int$se
      |${s}Int${se}ger
    """.trimMargin()
    assertState(after)
  }

  @Test
  fun testSelectSubstring() {
    val before = """q${c}we
      |asdqweasd
      |qwe
      |asd
    """.trimMargin()
    configureByText(before)

    typeText(injector.parser.parseKeys("g<C-n>".repeat(3)))

    val after = """${s}qwe$se
      |asd${s}qwe${se}asd
      |${s}qwe$se
      |asd
    """.trimMargin()
    assertState(after)
  }

  @Test
  fun testSelectSingleOccurrence() {
    val before = """q${c}we
      |asd
      |zxc
      |cvb
      |dfg
      |rty
    """.trimMargin()
    configureByText(before)

    typeText(injector.parser.parseKeys("<C-n>".repeat(4)))

    val after = """${s}qwe$se
      |asd
      |zxc
      |cvb
      |dfg
      |rty
    """.trimMargin()
    assertState(after)
  }

  @Test
  fun testSelectionWithMultipleCarets() {
    val before = """qwe
      |sdfgdfs${c}fdasfg
      |${c}dfkjsghdfs
      |gkj dhfs
      |dfsgdf${c}dfkgh dfs
    """.trimMargin()
    configureByText(before)

    typeText(injector.parser.parseKeys("<C-n>"))
    assertState(before)
  }

  @Test
  fun testSelectAll() {
    val before = """qwe
      |asd
      |q${c}we
      |asd
      |qwe
    """.trimMargin()
    configureByText(before)

    typeText(injector.parser.parseKeys("<Plug>AllWholeOccurrences"))

    val after = """${s}qwe$se
      |asd
      |${s}qwe$se
      |asd
      |${s}qwe$se
    """.trimMargin()
    assertState(after)
  }

  @Test
  fun testSelectAllNotWhole() {
    val before = """Int
      |Integer
      |I${c}nt
      |Integer
      |Integer
      |Int
      |Intger
    """.trimMargin()
    configureByText(before)

    typeText(injector.parser.parseKeys("<Plug>AllOccurrences"))
    val after = """${s}Int$se
      |${s}Int${se}eger
      |${s}Int$se
      |${s}Int${se}eger
      |${s}Int${se}eger
      |${s}Int$se
      |${s}Int${se}ger
    """.trimMargin()
    assertState(after)
  }

  @Test
  fun testSelectAllSingleOccurrence() {
    val before = """qwe
      |asd
      |z${c}xc
      |adgf
      |dfgh
      |awe
      |td
      |gfhsd
      |fg
    """.trimMargin()
    configureByText(before)

    typeText(injector.parser.parseKeys("<Plug>AllOccurrences"))

    val after = before.replace("z${c}xc", "${s}zxc$se")
    assertState(after)
  }

  @VimBehaviorDiffers(
    shouldBeFixed = false,
    description = "Vim does not have native support for multiple cursors, so vim-multiple-cursors fakes it and " +
      "keeps a track of selections added as part of additional cursors. It will only remove selections from these " +
      "additional cursors. IdeaVim has native support, so doesn't track if a selection is due to an additional cursor " +
      "so IdeaVim will remove arbitrary selections, while vim-multiple-cursors do not.",
  )
  @Test
  fun testRemoveSelectionVisualMode() {
    val before = """q${s}we
      |dsgkldfjs ldfl gkjsdsl kj
      |dsfg dhjs${se}dafkljgh
      |dfkjsg
    """.trimMargin()
    val editor = configureByText(before)
    ApplicationManager.getApplication().invokeAndWait {
      editor.vim.mode = Mode.VISUAL(SelectionType.CHARACTER_WISE)
    }

    typeText(injector.parser.parseKeys("<C-p>"))

    val after = """qwe
      |dsgkldfjs ldfl gkjsdsl kj
      |dsfg dhjsdafkljgh
      |dfkjsg
    """.trimMargin()
    assertState(after)
  }

  @Test
  fun testRemoveSubSelection() {
    val before = """Int
      |kekInteger
      |lolInteger
    """.trimMargin()
    configureByText(before)

    typeText(injector.parser.parseKeys("g<C-n>" + "<C-n>".repeat(2) + "<C-p>"))

    val after = """${s}Int$se
      |kek${s}Int${se}eger
      |lolInteger
    """.trimMargin()
    assertState(after)
  }

  @Test
  fun testSelectTwice() {
    val before = """qwe
      |asd
      |qwe
      |asd
      |qwe
    """.trimMargin()
    configureByText(before)

    typeText(injector.parser.parseKeys("<C-n>".repeat(3)))
    assertMode(Mode.VISUAL(SelectionType.CHARACTER_WISE))
    typeText(injector.parser.parseKeys("<C-p>".repeat(3)))
    assertMode(Mode.NORMAL())
    typeText(injector.parser.parseKeys("<C-n>".repeat(2)))

    val after = """${s}qwe$se
      |asd
      |${s}qwe$se
      |asd
      |qwe
    """.trimMargin()
    assertState(after)
  }

  @Test
  fun testSkipSelectionSubstring() {
    val before = """qw${c}e
      |asdqweasd
      |ads
      |asdqweasd
      |qwe
    """.trimMargin()
    configureByText(before)

    typeText(injector.parser.parseKeys("g<C-n>" + "<C-x>" + "<C-n>".repeat(2)))

    val after = """qwe
      |asd${s}qwe${se}asd
      |ads
      |asd${s}qwe${se}asd
      |${s}qwe$se
    """.trimMargin()
    assertState(after)
  }

  @Test
  fun testSkipSelectionVisualMode() {
    val before = """q${s}we
      |dsgkldfjs ldfl gkjsdsl kj
      |dsfg dhjs${se}dafkljgh
      |dfkjsg
    """.trimMargin()
    val editor = configureByText(before)
    ApplicationManager.getApplication().invokeAndWait {
      editor.vim.mode = Mode.VISUAL(SelectionType.CHARACTER_WISE)
    }

    typeText(injector.parser.parseKeys("<C-x>"))
    assertMode(Mode.VISUAL(SelectionType.CHARACTER_WISE))
    assertState(before)
  }

  @Test
  fun testAddSelectionVisualMode() {
    val before = """jdfsg sdf${c}dfkgjhfkgkldfjsg
      |dfkjghdfsgs
      |dflsgsdfgh
    """.trimMargin()
    configureByText(before)

    typeText(injector.parser.parseKeys("vjl" + "<C-n>"))
    val after = """jdfsg sdf${c}dfkgjhfkgkldfjsg
                        |dfkjghdfs${c}gs
                        |dflsgsdfgh
    """.trimMargin()
    assertState(after)
  }

  @Test
  fun testNextOccurrenceCaseSensitive() {
    val before = """@TestWithoutNeovim(reason = SkipNeovimReason.PLUGIN)
fun getCellType(${c}pos: VisualPosition): CellType {
    if (pos in snakeCells) {
      return CellType.SNAKE
    }
    val char = getCharAt(pos)
    return when {
      char.isWhitespace() || pos in eatenCells -> CellType.EMPTY
      char in ANTI_PYTHON_CHARS -> CellType.FOOD
      else -> CellType.WALL
    }
    }"""
    configureByText(before)

    typeText(commandToKeys("set ignorecase"))
    typeText(injector.parser.parseKeys("g<C-n><C-n><C-n>"))
    val after = """@TestWithoutNeovim(reason = SkipNeovimReason.PLUGIN)
fun getCellType(${s}pos$se: VisualPosition): CellType {
    if (${s}pos$se in snakeCells) {
      return CellType.SNAKE
    }
    val char = getCharAt(${s}pos$se)
    return when {
      char.isWhitespace() || pos in eatenCells -> CellType.EMPTY
      char in ANTI_PYTHON_CHARS -> CellType.FOOD
      else -> CellType.WALL
    }
    }"""
    assertState(after)
  }

  @TestWithoutNeovim(SkipNeovimReason.PLUGIN)
  @Test
  fun `test with tabs`() {
    val before = """
  I found it in a legendary land
  ...${c}all rocks and lavender and tufted grass,
  ...all it was settled on some sodden sand
  ...all by the torrent of a mountain pass
    """.trimIndent().dotToTab()
    val keys = listOf("vll", "<C-N>", "<C-N>")
    val after = """
  I found it in a legendary land
  ...${s}al${c}l$se rocks and lavender and tufted grass,
  ...${s}al${c}l$se it was settled on some sodden sand
  ...${s}al${c}l$se by the torrent of a mountain pass
    """.trimIndent().dotToTab()
    doTest(keys, before, after, Mode.VISUAL(SelectionType.CHARACTER_WISE))
  }

  @Test
  fun `test pattern is always case sensitive`() {
    val before = """test ${c}Test tEst TeSt tEST Test test Test test"""
    configureByText(before)

    typeText(commandToKeys("set ignorecase"))
    typeText(injector.parser.parseKeys("<C-n><C-n><C-n><C-n>"))
    val after = """test ${s}Test$se tEst TeSt tEST ${s}Test$se test ${s}Test$se test"""
    assertState(after)
  }

  @Test
  fun `test pattern is case sensitive regardless of VM_case_setting`() {
    // g:VM_case_setting belongs to the visual-multi extension, which shares the implementation with this one
    val before = "${c}foo Foo foo"
    configureByText(before)
    enterCommand("let g:VM_case_setting = 'ignore'")

    typeText(injector.parser.parseKeys("<C-n><C-n>"))

    assertState("${s}foo$se Foo ${s}foo$se")
  }

  @Test
  fun `test ignores regex in search pattern`() {
    val before = "test ${s}t.*st${c}$se toast tallest t.*st"
    val editor = configureByText(before)
    ApplicationManager.getApplication().invokeAndWait {
      editor.vim.mode = Mode.VISUAL(SelectionType.CHARACTER_WISE)
    }

    typeText(injector.parser.parseKeys("<C-n><C-n>"))
    val after = "test ${s}t.*st$se toast tallest ${s}t.*st$se"
    assertState(after)
  }

  @Test
  fun `test handles backslash in search pattern`() {
    val before = "Fields${s}\\IntegerField${c}$se('ID') ssssIntegerField Fields\\IntegerField('ENTITY_ID')"
    val editor = configureByText(before)
    ApplicationManager.getApplication().invokeAndWait {
      editor.vim.mode = Mode.VISUAL(SelectionType.CHARACTER_WISE)
    }

    typeText(injector.parser.parseKeys("<C-n>"))
    val after = "Fields${s}\\IntegerField$se('ID') ssssIntegerField Fields${s}\\IntegerField$se('ENTITY_ID')"
    assertState(after)
  }

  @Test
  fun `test handles double backslash in search pattern`() {
    val before = "test ${s}\\\\hello${c}$se world \\\\hello again"
    val editor = configureByText(before)
    ApplicationManager.getApplication().invokeAndWait {
      editor.vim.mode = Mode.VISUAL(SelectionType.CHARACTER_WISE)
    }

    typeText(injector.parser.parseKeys("<C-n>"))
    val after = "test ${s}\\\\hello$se world ${s}\\\\hello$se again"
    assertState(after)
  }

  @Test
  fun `test handles backslash at end of search pattern`() {
    val before = "path${s}test\\${c}$se file path test\\ dir"
    val editor = configureByText(before)
    ApplicationManager.getApplication().invokeAndWait {
      editor.vim.mode = Mode.VISUAL(SelectionType.CHARACTER_WISE)
    }

    typeText(injector.parser.parseKeys("<C-n>"))
    val after = "path${s}test\\$se file path ${s}test\\$se dir"
    assertState(after)
  }

  @Test
  fun `test AllOccurrences with backslash`() {
    val before = "Fields${s}\\Item${c}$se('ID') Fields\\Item('NAME') ssssItem Fields\\Item('ID2')"
    val editor = configureByText(before)
    ApplicationManager.getApplication().invokeAndWait {
      editor.vim.mode = Mode.VISUAL(SelectionType.CHARACTER_WISE)
    }

    typeText(injector.parser.parseKeys("<Plug>AllOccurrences"))
    val after = "Fields${s}\\Item$se('ID') Fields${s}\\Item$se('NAME') ssssItem Fields${s}\\Item$se('ID2')"
    assertState(after)
  }

  @Test
  fun `test adding multicaret after linewise selection`() {
    val before = """
      ${c}Lorem ipsum dolor sit amet,
      consectetur adipiscing elit
      Sed in orci mauris.
      Cras id tellus in ex imperdiet egestas. 
    """.trimIndent()

    val after = """
      ${c}Lorem ipsum dolor sit amet,
      ${c}consectetur adipiscing elit
      ${c}Sed in orci mauris.
      Cras id tellus in ex imperdiet egestas. 
    """.trimIndent()
    doTest("Vjj<C-n>", before, after)
  }

  @Test
  fun `test adding multicaret after linewise selection till the last line`() {
    val before = """
      ${c}Lorem ipsum dolor sit amet,
      consectetur adipiscing elit
      Sed in orci mauris.
      Cras id tellus in ex imperdiet egestas. 
    """.trimIndent()
    val after = """
      ${c}Lorem ipsum dolor sit amet,
      ${c}consectetur adipiscing elit
      ${c}Sed in orci mauris.
      ${c}Cras id tellus in ex imperdiet egestas. 
    """.trimIndent()
    doTest("Vjjj<C-n>", before, after)
  }

  @Test
  fun `test adding multicaret after linewise selection moving up`() {
    val before = """
      Lorem ipsum dolor sit amet,
      consectetur adipiscing elit
      ${c}Sed in orci mauris.
      Cras id tellus in ex imperdiet egestas.
    """.trimIndent()

    val after = """
      ${c}Lorem ipsum dolor sit amet,
      ${c}consectetur adipiscing elit
      ${c}Sed in orci mauris.
      Cras id tellus in ex imperdiet egestas.
    """.trimIndent()
    doTest("Vkk<C-n>", before, after)
  }

  @Test
  fun `test adding multicaret after linewise selection moving up from down`() {
    val before = """
      Lorem ipsum dolor sit amet,
      consectetur adipiscing elit
      Sed in orci mauris.
      ${c}Cras id tellus in ex imperdiet egestas.
    """.trimIndent()

    val after = """
      Lorem ipsum dolor sit amet,
      ${c}consectetur adipiscing elit
      ${c}Sed in orci mauris.
      ${c}Cras id tellus in ex imperdiet egestas.
    """.trimIndent()
    doTest("Vkk<C-n>", before, after)
  }

  @Test
  fun `test adding multicaret after linewise selection moving up to empty lines`() {
    val before = """
      Lorem ipsum dolor sit amet,
      consectetur adipiscing elit
      
      
      
      Sed in orci mauris.
      ${c}Cras id tellus in ex imperdiet egestas.
    """.trimIndent()

    val after = """
      Lorem ipsum dolor sit amet,
      consectetur adipiscing elit
      
      $c
      $c
      ${c}Sed in orci mauris.
      ${c}Cras id tellus in ex imperdiet egestas.
    """.trimIndent()
    doTest("Vkkk<C-n>", before, after)
  }

  @Test
  fun `test adding multicaret after linewise selection moving down to empty lines`() {
    val before = """
      ${c}Lorem ipsum dolor sit amet,
      consectetur adipiscing elit
      
      
      
      Sed in orci mauris.
      Cras id tellus in ex imperdiet egestas.
    """.trimIndent()

    val after = """
      ${c}Lorem ipsum dolor sit amet,
      ${c}consectetur adipiscing elit
      $c
      $c
      
      Sed in orci mauris.
      Cras id tellus in ex imperdiet egestas.
    """.trimIndent()
    doTest("Vjjj<C-n>", before, after)
  }

  // Default key mappings. These match the original terryma/vim-multiple-cursors plugin.

  @Test
  fun `test ctrl-n default mapping starts and adds next whole occurrence`() {
    val before = """q${c}we
      |asd
      |qwe
      |asd
      |qwe
    """.trimMargin()
    configureByText(before)

    typeText(injector.parser.parseKeys("<C-n><C-n>"))

    val after = """${s}qwe$se
      |asd
      |${s}qwe$se
      |asd
      |qwe
    """.trimMargin()
    assertState(after)
  }

  @Test
  fun `test g ctrl-n default mapping adds next occurrence without word boundaries`() {
    val before = """q${c}we
      |asdqweasd
      |qwe
      |asd
    """.trimMargin()
    configureByText(before)

    typeText(injector.parser.parseKeys("g<C-n>".repeat(3)))

    val after = """${s}qwe$se
      |asd${s}qwe${se}asd
      |${s}qwe$se
      |asd
    """.trimMargin()
    assertState(after)
  }

  @Test
  fun `test alt-n default mapping selects all whole occurrences`() {
    val before = """qwe
      |asd
      |q${c}we
      |asd
      |qwe
    """.trimMargin()
    configureByText(before)

    typeText(injector.parser.parseKeys("<A-n>"))

    val after = """${s}qwe$se
      |asd
      |${s}qwe$se
      |asd
      |${s}qwe$se
    """.trimMargin()
    assertState(after)
  }

  @Test
  fun `test g alt-n default mapping selects all occurrences without word boundaries`() {
    val before = """Int
      |Integer
      |I${c}nt
      |Integer
      |Integer
      |Int
      |Intger
    """.trimMargin()
    configureByText(before)

    typeText(injector.parser.parseKeys("g<A-n>"))

    val after = """${s}Int$se
      |${s}Int${se}eger
      |${s}Int$se
      |${s}Int${se}eger
      |${s}Int${se}eger
      |${s}Int$se
      |${s}Int${se}ger
    """.trimMargin()
    assertState(after)
  }

  @Test
  fun `test ctrl-p default mapping removes occurrence`() {
    val before = """q${c}we
      |asd
      |qwe
      |asd
      |qwe
    """.trimMargin()
    configureByText(before)

    // Add three cursors, then remove the last one
    typeText(injector.parser.parseKeys("<C-n>".repeat(3) + "<C-p>"))

    val after = """${s}qwe$se
      |asd
      |${s}qwe$se
      |asd
      |qwe
    """.trimMargin()
    assertState(after)
  }

  @Test
  fun `test ctrl-x default mapping skips occurrence`() {
    val before = """q${c}we
      |asd
      |qwe
      |asd
      |qwe
    """.trimMargin()
    configureByText(before)

    // Select the first occurrence, skip it to the second, then add the third
    typeText(injector.parser.parseKeys("<C-n>" + "<C-x>" + "<C-n>"))

    val after = """qwe
      |asd
      |${s}qwe$se
      |asd
      |${s}qwe$se
    """.trimMargin()
    assertState(after)
  }

  // g:multi_cursor_use_default_mapping

  /**
   * Re-runs the extension's [init] with `g:multi_cursor_use_default_mapping = 0` so that the default key mappings are
   * not created. Toggling the option off and on again is what causes `init()` to re-read the variable.
   */
  private fun disableDefaultMappings() {
    enterCommand("set nomultiple-cursors")
    enterCommand("let g:multi_cursor_use_default_mapping = 0")
    enterCommand("set multiple-cursors")
  }

  @Test
  fun `test default mappings are not created when multi_cursor_use_default_mapping is zero`() {
    val before = """q${c}we
      |asd
      |qwe
    """.trimMargin()
    configureByText(before)
    disableDefaultMappings()

    // Without the default mapping, <C-n> must not start a multiple-cursors session (which would enter Visual mode)
    typeText(injector.parser.parseKeys("<C-n>"))
    assertMode(Mode.NORMAL())

    // The same applies to the select-all mapping
    typeText(injector.parser.parseKeys("<A-n>"))
    assertMode(Mode.NORMAL())
  }

  @Test
  fun `test plug mappings still available when default mappings disabled`() {
    val before = """qwe
      |asd
      |q${c}we
      |asd
      |qwe
    """.trimMargin()
    configureByText(before)
    disableDefaultMappings()

    // The <Plug> mappings are always registered, so the user can still bind them manually
    typeText(injector.parser.parseKeys("<Plug>AllWholeOccurrences"))

    val after = """${s}qwe$se
      |asd
      |${s}qwe$se
      |asd
      |${s}qwe$se
    """.trimMargin()
    assertState(after)
  }

  @Test
  fun `test can restore old alt based mappings when default mappings disabled`() {
    val before = """q${c}we
      |asd
      |qwe
      |asd
      |qwe
    """.trimMargin()
    configureByText(before)
    disableDefaultMappings()

    // Map the alt-based keys back to the "next" behaviour, as they were before the defaults changed
    enterCommand("nmap <A-n> <Plug>NextWholeOccurrence")
    enterCommand("xmap <A-n> <Plug>NextWholeOccurrence")

    typeText(injector.parser.parseKeys("<A-n><A-n>"))
    assertMode(Mode.VISUAL(SelectionType.CHARACTER_WISE))

    val after = """${s}qwe$se
      |asd
      |${s}qwe$se
      |asd
      |qwe
    """.trimMargin()
    assertState(after)
  }

  // Visual `I` and `A` are special in vim-multiple-cursors: they insert at the start or append after each selection,
  // not at the start or end of the line as in plain Vim. Ported from spec/multiple_cursors_spec.rb (VIM-2374)
  @Test
  fun `test I inserts at start of each selection`() {
    configureByText(
      """${c}hello world jan
      |hello world feb
      |hello world mar
      """.trimMargin(),
    )

    typeText(injector.parser.parseKeys("w<C-n><C-n><C-n>" + "Ibefore<Esc>"))

    assertState(
      """hello befor${c}eworld jan
      |hello befor${c}eworld feb
      |hello befor${c}eworld mar
      """.trimMargin(),
    )
  }

  @Test
  fun `test A appends after each selection`() {
    configureByText(
      """${c}hello world jan
      |hello world feb
      |hello world mar
      """.trimMargin(),
    )

    typeText(injector.parser.parseKeys("w<C-n><C-n><C-n>" + "Aafter<Esc>"))

    assertState(
      """hello worldafte${c}r jan
      |hello worldafte${c}r feb
      |hello worldafte${c}r mar
      """.trimMargin(),
    )
  }

  @Test
  fun `test I inserts at start of each resized selection`() {
    configureByText(
      """${c}hello world jan
      |hello world feb
      |hello world mar
      """.trimMargin(),
    )

    typeText(injector.parser.parseKeys("w<C-n><C-n><C-n>hhh" + "Ibefore<Esc>"))

    assertState(
      """hello befor${c}eworld jan
      |hello befor${c}eworld feb
      |hello befor${c}eworld mar
      """.trimMargin(),
    )
  }

  @Test
  fun `test A appends after each resized selection`() {
    configureByText(
      """${c}hello world jan
      |hello world feb
      |hello world mar
      """.trimMargin(),
    )

    typeText(injector.parser.parseKeys("w<C-n><C-n><C-n>hhh" + "Abefore<Esc>"))

    assertState(
      """hello wobefor${c}erld jan
      |hello wobefor${c}erld feb
      |hello wobefor${c}erld mar
      """.trimMargin(),
    )
  }

  @Test
  fun `test I inserts at start of each not whole word selection`() {
    configureByText(
      """hello hi${c}bye world
      |hello hibye world
      |hello hibye world
      """.trimMargin(),
    )

    typeText(injector.parser.parseKeys("ve" + "g<C-n>".repeat(2)))
    typeText(injector.parser.parseKeys("Ibefore<Esc>"))

    assertState(
      """hello hibefor${c}ebye world
      |hello hibefor${c}ebye world
      |hello hibefor${c}ebye world
      """.trimMargin(),
    )
  }

  @Test
  fun `test I inserts at start of each selection on the same line`() {
    configureByText("foo ${c}qwe bar qwe")

    typeText(injector.parser.parseKeys("<C-n><C-n>" + "Ix<Esc>"))

    assertState("foo ${c}xqwe bar ${c}xqwe")
  }

  @Test
  fun `test I inserts at start of a single selection`() {
    configureByText("foo ${c}qwe bar")

    typeText(injector.parser.parseKeys("<C-n>" + "Ix<Esc>"))

    assertState("foo ${c}xqwe bar")
  }

  @Test
  fun `test I without multiple cursors keeps Vim meaning`() {
    configureByText("foo ${c}qwe bar")

    typeText(injector.parser.parseKeys("vl" + "Ix<Esc>"))

    assertState("${c}xfoo qwe bar")
  }

  @Test
  fun `test A without multiple cursors keeps Vim meaning`() {
    configureByText("foo ${c}qwe bar")

    typeText(injector.parser.parseKeys("vl" + "Ax<Esc>"))

    assertState("foo qwe bar${c}x")
  }

  @Test
  fun `test I does not override user mapping`() {
    configureByText("foo ${c}qwe bar")
    enterCommand("set nomultiple-cursors")
    enterCommand("xmap I <Esc>")
    enterCommand("set multiple-cursors")

    typeText(injector.parser.parseKeys("<C-n>" + "I"))

    assertState("foo qw${c}e bar")
    assertMode(Mode.NORMAL())
  }

  // 'wrapscan'

  @Test
  fun `test ctrl-n wraps around to the start of the file`() {
    val before = """qwe
      |asd
      |q${c}we
      |asd
    """.trimMargin()
    configureByText(before)

    typeText(injector.parser.parseKeys("<C-n><C-n>"))

    val after = """${s}qwe$se
      |asd
      |${s}qwe$se
      |asd
    """.trimMargin()
    assertState(after)
  }

  @Test
  fun `test ctrl-n does not wrap around with nowrapscan`() {
    val before = """qwe
      |asd
      |q${c}we
      |asd
    """.trimMargin()
    configureByText(before)
    enterCommand("set nowrapscan")

    typeText(injector.parser.parseKeys("<C-n><C-n>"))

    val after = """qwe
      |asd
      |${s}qwe$se
      |asd
    """.trimMargin()
    assertState(after)
  }

  @Test
  fun `test ctrl-n stops when all occurrences are selected`() {
    val before = """q${c}we
      |asd
      |qwe
    """.trimMargin()
    configureByText(before)

    // The third <C-n> wraps around to the first occurrence, which is already selected, so no caret is added
    typeText(injector.parser.parseKeys("<C-n>".repeat(3)))

    val after = """${s}qwe$se
      |asd
      |${s}qwe$se
    """.trimMargin()
    assertState(after)
  }

  @Test
  fun `test ctrl-x wraps around to the start of the file`() {
    val before = """qwe
      |asd
      |q${c}we
      |asd
    """.trimMargin()
    configureByText(before)

    typeText(injector.parser.parseKeys("<C-n><C-x>"))

    val after = """${s}qwe$se
      |asd
      |qwe
      |asd
    """.trimMargin()
    assertState(after)
  }

  @Test
  fun `test ctrl-x does not wrap around with nowrapscan`() {
    val before = """qwe
      |asd
      |q${c}we
      |asd
    """.trimMargin()
    configureByText(before)
    enterCommand("set nowrapscan")

    typeText(injector.parser.parseKeys("<C-n><C-x>"))

    val after = """qwe
      |asd
      |${s}qwe$se
      |asd
    """.trimMargin()
    assertState(after)
  }
}
