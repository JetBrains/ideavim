The Changelog
=============

History of changes in IdeaVim for the IntelliJ platform.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

Before version 1.7.0:  
Stable versions use X.Y format.  
EAP ([Early Access Program](https://jb.gg/ideavim-eap)) versions use X.Y.Z format.


Get an Early Access
-------------------

Would you like to try new features and fixes? Join the Early Access Program and
receive EAP builds as updates! Use the `Early Access Program` option in the status bar or
add this URL to "Settings | Plugins | Manage Plugin Repositories":
`https://plugins.jetbrains.com/plugins/eap/ideavim`

It is important to distinguish EAP from traditional pre-release software.
Please note that the quality of EAP versions may at times be way below even
usual beta standards.

## To Be Released

### Features:
* [VIM-1020](https://youtrack.jetbrains.com/issue/VIM-1020) Added [`:wincmd`](https://vimhelp.org/windows.txt.html#%3Awincmd). `:wincmd {arg}` works like `CTRL-W {arg}`, e.g. `:wincmd w` or `:wincmd 2 w`, and can be used in mappings from any mode
* [VIM-1417](https://youtrack.jetbrains.com/issue/VIM-1417) [`]p`](https://vimhelp.org/change.txt.html#%5Dp), `[p`, `]P` and `[P` now adjust the indent of the put lines to the current line, as in Vim, instead of keeping the indent they had when yanked
* [VIM-1646](https://youtrack.jetbrains.com/issue/VIM-1646) The output of `:!cmd` is now shown as it arrives, so long-running commands show their progress, and the exit status is reported when the command finishes

### Fixes:
* [VIM-4398](https://youtrack.jetbrains.com/issue/VIM-4398) Fixed only one tag of a pair being renamed in Razor, XAML and other markup files in Rider when changing a tag name with commands such as `ciw`, `de` or `xp`
* Fixed `ds'` of the `surround` extension doing nothing until another key was typed when matchup's `ds%`/`cs%` mappings are enabled. Also fixed `sneak` after an operator that starts a longer mapping
* [VIM-4396](https://youtrack.jetbrains.com/issue/VIM-4396) Fixed text deleted from Visual mode started in Insert mode (e.g. `i<C-O>vd`) not being stored in the registers
* [VIM-1681](https://youtrack.jetbrains.com/issue/VIM-1681) Fixed `<C-O>`, `g;` and the tag stack going to the wrong line after lines were inserted or deleted above the saved position
* [VIM-1694](https://youtrack.jetbrains.com/issue/VIM-1694) Fixed `<Esc>` on a selected live template field resuming Insert mode instead of returning to Normal mode. The typed text before the template is now repeated by `.`
* [VIM-4366](https://youtrack.jetbrains.com/issue/VIM-4366) Fixed `.` and macros repeating a truncated text, or an error, after accepting a completion with `Tab` that replaces the rest of the identifier
* [VIM-4388](https://youtrack.jetbrains.com/issue/VIM-4388) Fixed text typed in a live template or rename being repeated after `<Esc>` with the count of a previous command, which could freeze the IDE for large counts
* [VIM-4345](https://youtrack.jetbrains.com/issue/VIM-4345) Fixed an invalid mode after selecting text with the mouse while an operator such as `d` was pending
* [VIM-1302](https://youtrack.jetbrains.com/issue/VIM-1302) Fixed `M` moving one line below the middle in a short file
* [VIM-1594](https://youtrack.jetbrains.com/issue/VIM-1594) Fixed `:actionlist` showing mouse shortcuts as internal button and modifier values
* [VIM-4394](https://youtrack.jetbrains.com/issue/VIM-4394) Fixed an error when setting a global mark with `ideamarks` enabled in 2026.2 and newer
* [VIM-4399](https://youtrack.jetbrains.com/issue/VIM-4399) Fixed an error from search highlighting with `hlsearch` during bulk document updates
* [VIM-4258](https://youtrack.jetbrains.com/issue/VIM-4258) Fixed an error when changing the IDE theme after the output panel was shown
* [VIM-4393](https://youtrack.jetbrains.com/issue/VIM-4393) Fixed the IDE freezing on startup on macOS while IdeaVim checked the key repeat setting
* [VIM-4191](https://youtrack.jetbrains.com/issue/VIM-4191), [VIM-4192](https://youtrack.jetbrains.com/issue/VIM-4192) Fixed errors when moving the caret or typing after IdeaVim was disabled or uninstalled without an IDE restart, and an error from NERDTree while unloading

### Merged PRs:
* [2345](https://github.com/JetBrains/ideavim/pull/2345) by [1grzyb1](https://github.com/1grzyb1): VIM-4393 Read macOS key repeat setting off the EDT
* [2346](https://github.com/JetBrains/ideavim/pull/2346) by [1grzyb1](https://github.com/1grzyb1): VIM-4388 Reset executing command after it finishes
* [2348](https://github.com/JetBrains/ideavim/pull/2348) by [1grzyb1](https://github.com/1grzyb1): VIM-1302 Move M to the middle text line of a short file
* [2353](https://github.com/JetBrains/ideavim/pull/2353) by [1grzyb1](https://github.com/1grzyb1): VIM-1020 Add :wincmd
* [2356](https://github.com/JetBrains/ideavim/pull/2356) by [1grzyb1](https://github.com/1grzyb1): VIM-4394 Register bookmarks RPC only where the implementation is visible
* [2357](https://github.com/JetBrains/ideavim/pull/2357) by [1grzyb1](https://github.com/1grzyb1): VIM-1417 Adjust indent of put text in ]p and [p
* [2358](https://github.com/JetBrains/ideavim/pull/2358) by [1grzyb1](https://github.com/1grzyb1): VIM-4366 Record completions that replace the rest of the identifier
* [2368](https://github.com/JetBrains/ideavim/pull/2368) by [1grzyb1](https://github.com/1grzyb1): VIM-4345 Cancel pending operators on IDE selection changes
* [2369](https://github.com/JetBrains/ideavim/pull/2369) by [1grzyb1](https://github.com/1grzyb1): VIM-4258 Skip positioning inactive output panels on theme changes
* [2371](https://github.com/JetBrains/ideavim/pull/2371) by [1grzyb1](https://github.com/1grzyb1): VIM-1594 Show readable shortcuts in :actionlist
* [2373](https://github.com/JetBrains/ideavim/pull/2373) by [1grzyb1](https://github.com/1grzyb1): VIM-4192 Avoid creating the NERDTree dispatcher during disposal
* [2374](https://github.com/JetBrains/ideavim/pull/2374) by [1grzyb1](https://github.com/1grzyb1): VIM-1694 Return to Normal on the first Escape from a selected template field
* [2375](https://github.com/JetBrains/ideavim/pull/2375) by [1grzyb1](https://github.com/1grzyb1): VIM-1681 Keep jumps, tags and changes aligned with line edits
* [2376](https://github.com/JetBrains/ideavim/pull/2376) by [1grzyb1](https://github.com/1grzyb1): VIM-1646 Show shell command output as it arrives
* [2377](https://github.com/JetBrains/ideavim/pull/2377) by [1grzyb1](https://github.com/1grzyb1): VIM-4399 Refresh search highlights after a bulk update finishes
* [2378](https://github.com/JetBrains/ideavim/pull/2378) by [1grzyb1](https://github.com/1grzyb1): VIM-4396 Yank text deleted from Insert Visual mode
* [2383](https://github.com/JetBrains/ideavim/pull/2383) by [1grzyb1](https://github.com/1grzyb1): VIM-4191 Clean up editors before the plugin services are unloaded
* [2386](https://github.com/JetBrains/ideavim/pull/2386) by [1grzyb1](https://github.com/1grzyb1): VIM-4398 Rename both tags of a pair in Rider's markup files
* [2387](https://github.com/JetBrains/ideavim/pull/2387) by [1grzyb1](https://github.com/1grzyb1): Pass keys left after an abandoned mapping to waiting handlers

## 2.50.0, 2026-12-18

### Features:
* [VIM-2363](https://youtrack.jetbrains.com/issue/VIM-2363) New `lion` extension emulates [vim-lion](https://github.com/tommcdo/vim-lion). Enable it with `Plug 'tommcdo/vim-lion'`. `glip=` aligns the `=` signs of a paragraph by adding spaces before them, and `gLip:` aligns the text after the `:` signs. Works with any motion and in Visual mode, supports a count, `glip2,` to start at the second comma, `gl{motion}<Space>` to align words and `gl{motion}/` to align to a pattern. See the [documentation](https://github.com/JetBrains/ideavim/blob/master/doc/IdeaVim%20Plugins.md)
* [VIM-2726](https://youtrack.jetbrains.com/issue/VIM-2726) New `textobj-quote` extension emulates [vim-textobj-quote](https://github.com/preservim/vim-textobj-quote). Enable it with `Plug 'preservim/vim-textobj-quote'`. `iq`/`aq` select the text inside “double” quotes and `iQ`/`aQ` inside ‘single’ quotes, without and with the quotes, e.g. `ciq` or `daQ`. An apostrophe such as in `don’t` isn't taken for a closing quote. The keys and the quote characters can be changed with the `g:textobj#quote#doubleMotion`, `g:textobj#quote#singleMotion`, `g:textobj#quote#doubleDefault` and `g:textobj#quote#singleDefault` variables. `:Educate` turns straight quotes typed in Insert mode into typographic ones in the current buffer, `:NoEducate` and `:ToggleEducate` turn it off or switch it. See the [documentation](https://github.com/JetBrains/ideavim/blob/master/doc/IdeaVim%20Plugins.md)
* [VIM-4222](https://youtrack.jetbrains.com/issue/VIM-4222) New `matchup` extension emulates [vim-matchup](https://github.com/andymass/vim-matchup). Enable it with `Plug 'andymass/vim-matchup'`. `%` and `g%` jump between the words of a block, such as `if`, `else` and `end`, and land on the end of the word. `[%` and `]%` go to the start and the end of the surrounding block, `z%` goes inside the next one, and `i%`/`a%` select the inside of a block or the whole block, e.g. `di%` or `va%`. The words of the block under the cursor are highlighted, and the line of a match that is off screen is shown in a hint. With `let g:matchup_surround_enabled = 1`, `ds%` deletes the surrounding words and `cs%` replaces them. See the [documentation](https://github.com/JetBrains/ideavim/blob/master/doc/IdeaVim%20Plugins.md)
* [VIM-3200](https://youtrack.jetbrains.com/issue/VIM-3200) Added `<C-X>` to [NERDTree](https://github.com/JetBrains/ideavim/wiki/NERDTree-support), which cuts the selected file or directory so it can be moved by pasting it with `v`. Both keys can be changed with `g:NERDTreeMapCut` and `g:NERDTreeMapPaste`, e.g. to `x` and `p`
* [VIM-1971](https://youtrack.jetbrains.com/issue/VIM-1971) New `expand-region` extension emulates [vim-expand-region](https://github.com/terryma/vim-expand-region). Enable it with `Plug 'terryma/vim-expand-region'`. `+` selects the smallest text object around the caret and grows the selection to the next larger one on each press, `_` shrinks it back. The keys can be remapped with `<Plug>(expand_region_expand)` and `<Plug>(expand_region_shrink)`, and the text objects set with `g:expand_region_text_objects`. See the [documentation](https://github.com/JetBrains/ideavim/blob/master/doc/IdeaVim%20Plugins.md)
* [VIM-1193](https://youtrack.jetbrains.com/issue/VIM-1193) Added support for `all` and `insert` in [`'virtualedit'`](https://vimhelp.org/options.txt.html#%27virtualedit%27). With `:set virtualedit=all` the caret can move past the end of a line, and typing there fills the gap with spaces. `block` is not supported yet
* [VIM-3289](https://youtrack.jetbrains.com/issue/VIM-3289) Added [`:enew`](https://vimhelp.org/editing.txt.html#%3Aenew), [`:new`](https://vimhelp.org/windows.txt.html#%3Anew) and [`:vnew`](https://vimhelp.org/windows.txt.html#%3Avnew). They open a new empty scratch file in the current window or in a horizontal or vertical split. `:new file` and `:vnew file` split and open that file
* [VIM-3094](https://youtrack.jetbrains.com/issue/VIM-3094) [`@`](https://vimhelp.org/repeat.txt.html#v_%40) now plays a macro in Visual mode. In charwise and blockwise Visual the macro runs once on the selection, in linewise Visual it runs on each selected line. `@:` repeats the last command line on the selected range
* [VIM-945](https://youtrack.jetbrains.com/issue/VIM-945) Added [`<C-R><C-R>`](https://vimhelp.org/insert.txt.html#i_CTRL-R_CTRL-R), `<C-R><C-O>` and `<C-R><C-P>` in Insert mode to insert a register. Previously the register name typed after them was inserted as text
* [VIM-4389](https://youtrack.jetbrains.com/issue/VIM-4389) `<Tab>` after `:!` and `:r !` now completes program names and then file names. [`:w !cmd`](https://vimhelp.org/editing.txt.html#%3Aw_c) passes the buffer, or the given range, to `cmd` as input and shows its output instead of creating a file named `!cmd`
* [VIM-3383](https://youtrack.jetbrains.com/issue/VIM-3383) Operators now work with an Ex command as the motion, so custom text objects such as `onoremap in( :<C-U>normal! f(vi(<CR>` work with `cin(` and `din(`, and `.` repeats them
* [VIM-485](https://youtrack.jetbrains.com/issue/VIM-485) Added the [`'errorbells'`](https://vimhelp.org/options.txt.html#%27errorbells%27) option. As in Vim, error messages no longer ring the bell unless `:set errorbells`. Errors without a message, such as `k` on the first line, still ring it
* [VIM-1534](https://youtrack.jetbrains.com/issue/VIM-1534) New `'ideashiftclick'` option makes Shift+click in Visual mode move the end of the selection that is closer to the click, as in Vim. It is off by default — enable it with `:set ideashiftclick`
* [VIM-4146](https://youtrack.jetbrains.com/issue/VIM-4146) Vim now works in the Immediate window of the Rider debugger, under the `debug` value of `'ideaeditor'`. `<Enter>` evaluates the expression from any mode, and `<Up>`/`<Down>` go through its history

### Fixes:

* Fixed `%` of the `matchit` extension freezing the IDE for many seconds in files with tens of thousands of lines
* Fixed `p` sometimes pasting nothing from the `+` register on X11 for text copied in another application, so that only a second `p` worked
* Fixed text yanked blockwise with `"+y` being pasted characterwise on systems without a PRIMARY selection
* [VIM-4259](https://youtrack.jetbrains.com/issue/VIM-4259) Fixed `p` with `clipboard=ideaput` pasting the system clipboard instead of the register in remote development on 2026.3
* [VIM-4375](https://youtrack.jetbrains.com/issue/VIM-4375) Fixed the mode widget painting an opaque rectangle over the status bar when a terminal or agent tab is selected in the editor area
* Fixed mappings being applied to the character inserted with [`CTRL-V`](https://vimhelp.org/insert.txt.html#i_CTRL-V) or [`CTRL-K`](https://vimhelp.org/insert.txt.html#i_CTRL-K) in Insert mode. With `inoremap a b`, typing `<C-V>a` now inserts `a`
* [VIM-2852](https://youtrack.jetbrains.com/issue/VIM-2852) Fixed `}` and `{` skipping a line opened with `o`, `O` or Enter and left with `<Esc>` right away. The untouched indent of such a line is deleted again, unless "Keep indents on empty lines" is enabled in the code style
* [VIM-1897](https://youtrack.jetbrains.com/issue/VIM-1897), [VIM-2129](https://youtrack.jetbrains.com/issue/VIM-2129) Fixed `p` with `ideaput` in [`'clipboard'`](https://vimhelp.org/options.txt.html#%27clipboard%27) writing the register to the system clipboard for a moment. Clipboard managers such as Klipper or CopyQ no longer record every put, and the "clipboard is locked" popup no longer appears on Windows, also in Rider
* [VIM-2555](https://youtrack.jetbrains.com/issue/VIM-2555) Fixed `p` with `ideaput` turning NUL characters of the register into spaces on Linux and Windows
* [VIM-4110](https://youtrack.jetbrains.com/issue/VIM-4110) Fixed `:s` with the `g` flag matching text produced by its own replacements. `:s/^.//g` now deletes only the first character instead of the whole line
* [VIM-4005](https://youtrack.jetbrains.com/issue/VIM-4005) Fixed a search for `~` breaking searching and highlighting until restart. [`~`](https://vimhelp.org/pattern.txt.html#%2F~) in a pattern now matches the last substitute string, as in Vim
* [VIM-4384](https://youtrack.jetbrains.com/issue/VIM-4384) Fixed a `:s` in an autocommand, such as `autocmd BufWritePre * %s/\s\+$//e`, replacing the last search pattern, so `n` after saving searched for the wrong text and `:nohlsearch` was undone
* [VIM-2817](https://youtrack.jetbrains.com/issue/VIM-2817) Fixed special keys such as `"\<BS>"`, `"\<Left>"` or `"\<F1>"` in double-quoted strings. `let mapleader = "\<BS>"` now works, and these keys work in `:execute "normal ..."` and in macros set with `:let @a`
* [VIM-3300](https://youtrack.jetbrains.com/issue/VIM-3300) Fixed the keys after a window switch going to the old window. `nmap <C-H> <C-W>hifoo` and `:exe "normal \<C-W>wifoo"` now insert `foo` in the window they switch to
* [VIM-3244](https://youtrack.jetbrains.com/issue/VIM-3244) Fixed an "Editor is already disposed" error for a mapping that closes the editor and continues, such as `nmap X :q<CR>jk`. The remaining keys now go to the next selected editor
* [VIM-4116](https://youtrack.jetbrains.com/issue/VIM-4116) Fixed command-line mappings of characters typed with Shift or AltGr, such as `cmap % ...`, not running
* [VIM-2599](https://youtrack.jetbrains.com/issue/VIM-2599) Fixed Ctrl and Alt mappings of non-ASCII letters, such as `<M-æ>` or `<C-ą>`, never running
* [VIM-2243](https://youtrack.jetbrains.com/issue/VIM-2243) Fixed user mappings of keys listed in `'idealookupkeys'`, such as `inoremap <C-J> <Esc>`, being ignored while the completion popup is open
* [VIM-4147](https://youtrack.jetbrains.com/issue/VIM-4147) Fixed Ctrl+Shift+V (Paste from History) inserting `^V` in the command line and the search prompt instead of opening the clipboard history
* [VIM-2682](https://youtrack.jetbrains.com/issue/VIM-2682) Fixed the line opened with `O` getting the indent of the line above instead of the current one, or no indent below a blank line
* [VIM-1774](https://youtrack.jetbrains.com/issue/VIM-1774) Fixed the IDE highlighting the wrong brace pair with the block caret on `{` right after `)`
* [VIM-1055](https://youtrack.jetbrains.com/issue/VIM-1055) Fixed `d%` deleting whole lines after a counted `%` such as `50%`
* [VIM-4382](https://youtrack.jetbrains.com/issue/VIM-4382) Fixed `<C-E>` and `zt` jumping back and forth or getting stuck while sticky lines are shown
* [VIM-4381](https://youtrack.jetbrains.com/issue/VIM-4381) Fixed `:Ggrep` of the `fugitive` extension finding nothing in newer IDEs
* Fixed the caret position after `{count}r`. `3rX` now leaves the caret on the last replaced character, so `l` and `.` continue after it
* Fixed `.` after an insert started with `gi` going back to the old insert position. It now inserts at the caret, as in Vim
* [VIM-561](https://youtrack.jetbrains.com/issue/VIM-561) Fixed `g0`, `g^` and `g$` jumping to the first screen line of a soft-wrapped line
* [VIM-418](https://youtrack.jetbrains.com/issue/VIM-418) Fixed text objects with `selection=exclusive` dropping the last character, e.g. `va'` leaving out the closing quote
* [VIM-2742](https://youtrack.jetbrains.com/issue/VIM-2742) Fixed `ds(`, `ds[`, `ds{` and `ds<` of the `surround` extension keeping the spaces inside the brackets, as vim-surround removes them
* [VIM-2609](https://youtrack.jetbrains.com/issue/VIM-2609) Fixed `>>` and `<<` adding stray spaces after tabs when the editor and the code style use different tab sizes
* [VIM-2608](https://youtrack.jetbrains.com/issue/VIM-2608) Fixed a Visual block insert going one character too early on the following lines when they have collapsed folds or leading tabs
* [VIM-4332](https://youtrack.jetbrains.com/issue/VIM-4332) Fixed dark text on a dark background in the command line when using a light editor colour scheme in a dark IDE theme
* [VIM-4380](https://youtrack.jetbrains.com/issue/VIM-4380) Fixed an error when opening the diff viewer in 2026.3
* [VIM-1692](https://youtrack.jetbrains.com/issue/VIM-1692) Fixed `CTRL-W w` and `CTRL-W W` not moving to or from detached editor windows. `{count}CTRL-W w` now picks windows by their position
* [VIM-4013](https://youtrack.jetbrains.com/issue/VIM-4013) Fixed `p` on a collapsed fold putting the line inside the fold. It now goes below the fold, and `P` above it
* [VIM-1169](https://youtrack.jetbrains.com/issue/VIM-1169) Fixed `[{` and `]}` with a large count, such as `99[{`, jumping into the previous function instead of stopping at the outermost bracket
* [VIM-1124](https://youtrack.jetbrains.com/issue/VIM-1124) Fixed `:next` and `:previous` moving the focus to another split. They now cycle through the tabs of the current split
* [VIM-834](https://youtrack.jetbrains.com/issue/VIM-834) Fixed the Handler cell going blank on the first click in the shortcut conflicts table of the IdeaVim settings
* [VIM-777](https://youtrack.jetbrains.com/issue/VIM-777) Fixed motions and edits breaking argument placeholders in CLion. `h`, `l`, `r`, `p`, `dl`, `diw` and `<C-W>` now treat a collapsed placeholder as one character instead of expanding it
* [VIM-735](https://youtrack.jetbrains.com/issue/VIM-735) Fixed undo not bringing back lowercase marks removed with their line, and deleting a line removing its uppercase or numbered mark. Global marks now move to the next line, as in Vim
* [VIM-593](https://youtrack.jetbrains.com/issue/VIM-593) Fixed the text jumping on screen when opening or closing a fold with `zo` and `zc`
* [VIM-914](https://youtrack.jetbrains.com/issue/VIM-914) Fixed `:split` and `:vsplit` with a directory opening a split that couldn't be closed. They now report `"name" is a directory`
* [VIM-3605](https://youtrack.jetbrains.com/issue/VIM-3605) Fixed `*` and `#` jumping to the wrong words when [`'iskeyword'`](https://vimhelp.org/options.txt.html#%27iskeyword%27) contains characters such as `*` or `.`
* [VIM-3398](https://youtrack.jetbrains.com/issue/VIM-3398) Fixed an error from `gJ` with `'ideajoin'` enabled
* [VIM-3444](https://youtrack.jetbrains.com/issue/VIM-3444) Fixed the name suggestions of Introduce Variable closing after the first typed character in Select mode
* [VIM-3438](https://youtrack.jetbrains.com/issue/VIM-3438) Fixed an error from `]m` and `[m` in Java classes with Lombok annotations such as `@Slf4j`
* [VIM-3294](https://youtrack.jetbrains.com/issue/VIM-3294) Fixed `%` finding no match for a brace in an interpolated string such as `$"{ S(" ") } "`
* [VIM-2959](https://youtrack.jetbrains.com/issue/VIM-2959) Fixed a mouse drag that starts on the last character of a line leaving that character out of the selection

### Changes:
* [VIM-531](https://youtrack.jetbrains.com/issue/VIM-531) With soft wrap, `j`, `k`, `<Down>` and `<Up>` now move by lines of the file, as in Vim, so a Visual block over a wrapped line covers the right lines. `gj` and `gk` still move by screen lines

### Merged PRs:
* [2166](https://github.com/JetBrains/ideavim/pull/2166) by [1grzyb1](https://github.com/1grzyb1): VIM-4351 support C-O jump list in diff view
* [2173](https://github.com/JetBrains/ideavim/pull/2173) by [1grzyb1](https://github.com/1grzyb1): VIM-4365 Open a new line with o and O in the AIR prompt
* [2175](https://github.com/JetBrains/ideavim/pull/2175) by [1grzyb1](https://github.com/1grzyb1): VIM-2524 Indent the line emptied by cc in Rider
* [2176](https://github.com/JetBrains/ideavim/pull/2176) by [1grzyb1](https://github.com/1grzyb1): VIM-4368 Surround in :normal and on each line of a Visual block
* [2180](https://github.com/JetBrains/ideavim/pull/2180) by [1grzyb1](https://github.com/1grzyb1): VIM-2527 Open :actionlist in a read-only buffer
* [2181](https://github.com/JetBrains/ideavim/pull/2181) by [1grzyb1](https://github.com/1grzyb1): VIM-4329 Keep scrolloff in rows when block inlays take up most of the window
* [2182](https://github.com/JetBrains/ideavim/pull/2182) by [1grzyb1](https://github.com/1grzyb1): VIM-4372 Measure the sticky lines panel at the position we scroll to
* [2185](https://github.com/JetBrains/ideavim/pull/2185) by [1grzyb1](https://github.com/1grzyb1): VIM-4329 Scroll with a row based model
* [2186](https://github.com/JetBrains/ideavim/pull/2186) by [1grzyb1](https://github.com/1grzyb1): VIM-4371 Restore the clipboard after ideaput on the split-mode frontend
* [2187](https://github.com/JetBrains/ideavim/pull/2187) by [1grzyb1](https://github.com/1grzyb1): VIM-4329 Measure the vertical scroll layout in pixels
* [2188](https://github.com/JetBrains/ideavim/pull/2188) by [1grzyb1](https://github.com/1grzyb1): VIM-4370 Undo an Insert mode change with one u in Rider split mode
* [2190](https://github.com/JetBrains/ideavim/pull/2190) by [1grzyb1](https://github.com/1grzyb1): VIM-4369 Exit Insert mode with Esc in Rider split mode when the summary popup is shown
* [2192](https://github.com/JetBrains/ideavim/pull/2192) by [1grzyb1](https://github.com/1grzyb1): Read the + register from the X11 clipboard when the IDE clipboard has no text
* [2194](https://github.com/JetBrains/ideavim/pull/2194) by [1grzyb1](https://github.com/1grzyb1): VIM-4374 Push IDE navigation to a declaration onto the tag stack
* [2195](https://github.com/JetBrains/ideavim/pull/2195) by [1grzyb1](https://github.com/1grzyb1): VIM-4377 Dispose enabled extensions when IdeaVim is turned off
* [2196](https://github.com/JetBrains/ideavim/pull/2196) by [1grzyb1](https://github.com/1grzyb1): VIM-4378 Do not normalize the caret in an editor disposed by the action
* [2199](https://github.com/JetBrains/ideavim/pull/2199) by [1grzyb1](https://github.com/1grzyb1): VIM-4379 Do not scan all keys on every keystroke
* [2200](https://github.com/JetBrains/ideavim/pull/2200) by [1grzyb1](https://github.com/1grzyb1): VIM-4370 Don't wait for the backend before the first command in a document
* [2184](https://github.com/JetBrains/ideavim/pull/2184) by [pppobear](https://github.com/pppobear): Fix(VIM-4375): Avoid opaque background for empty mode widget
* [2152](https://github.com/JetBrains/ideavim/pull/2152) by [Fedrickropr](https://github.com/Fedrickropr): VIM-4013 skip folded regions on put
* [2217](https://github.com/JetBrains/ideavim/pull/2217) by [Inf1mum](https://github.com/Inf1mum): Leave the caret on the last replaced character for r with a count
* [2218](https://github.com/JetBrains/ideavim/pull/2218) by [Inf1mum](https://github.com/Inf1mum): VIM-485 Support 'errorbells' and 'noerrorbells'
* [2219](https://github.com/JetBrains/ideavim/pull/2219) by [Inf1mum](https://github.com/Inf1mum): Repeat a 'gi' insert like an 'i' insert, at the current caret
* [2229](https://github.com/JetBrains/ideavim/pull/2229) by [Inf1mum](https://github.com/Inf1mum): VIM-1055 Fix d% deleting whole lines after a counted %
* [2237](https://github.com/JetBrains/ideavim/pull/2237) by [mahkoh](https://github.com/mahkoh): Correctly dispose cursorHandlerDisposable
* [2257](https://github.com/JetBrains/ideavim/pull/2257) by [Inf1mum](https://github.com/Inf1mum): VIM-4110 Match all global :s occurrences on a line before replacing
* [2258](https://github.com/JetBrains/ideavim/pull/2258) by [Inf1mum](https://github.com/Inf1mum): VIM-4005 Match the last substitute string when searching for ~
* [2265](https://github.com/JetBrains/ideavim/pull/2265) by [Inf1mum](https://github.com/Inf1mum): VIM-4116 Drop modifiers on typed command-line keystrokes

## 2.49.0, 2026-11-18

### Features:
* [VIM-3113](https://youtrack.jetbrains.com/issue/VIM-3113) Added the `autoselect` flag of the [`'clipboard'`](https://vimhelp.org/options.txt.html#%27clipboard%27) option. It is on by default; `:set clipboard-=autoselect` stops Visual and mouse selections from being copied to the X11 PRIMARY selection (the `*` register)
* [VIM-2200](https://youtrack.jetbrains.com/issue/VIM-2200) [`<C-F>`](https://vimhelp.org/cmdline.txt.html#c_CTRL-F) in the command line or in a `/` or `?` search now opens the [command-line window](https://vimhelp.org/cmdline.txt.html#cmdline-window) with the text typed so far as its last line, so a long command or pattern can be edited with Normal mode motions. Press `<CR>` on a line to run it
* [VIM-2342](https://youtrack.jetbrains.com/issue/VIM-2342) New `fugitive` extension emulates the `:Ggrep` command of [vim-fugitive](https://github.com/tpope/vim-fugitive). Enable it with `Plug 'tpope/vim-fugitive'`. `:Ggrep foo` runs `git grep foo`, so only files tracked by Git are searched, and jumps to the first match. `:Ggrep!` collects the matches without jumping. The matches go to the [quickfix list](https://vimhelp.org/quickfix.txt.html), which can be walked with [`:cnext`](https://vimhelp.org/quickfix.txt.html#%3Acnext), `:cprevious`, `:cnfile`, `:cpfile`, `:cfirst` and `:clast`, and shown in a window with [`:copen`](https://vimhelp.org/quickfix.txt.html#%3Acopen), where `<CR>` jumps to a match, and closed with `:cclose`. See the [documentation](https://github.com/JetBrains/ideavim/blob/master/doc/IdeaVim%20Plugins.md)
* [VIM-2527](https://youtrack.jetbrains.com/issue/VIM-2527) `:actionlist` now opens the list of action IDs in a read-only buffer, like `:help` and the quickfix list, instead of a pager, so it can be searched with `/` and moved through with Normal mode motions. Press `<CR>` on a line to run that action in the editor the list was opened from

### Fixes:

* [VIM-4346](https://youtrack.jetbrains.com/issue/VIM-4346) Fixed [`'incsearch'`](https://vimhelp.org/options.txt.html#%27incsearch%27) searching for the text typed into prompts that are not searches. Typing a tag name after `vt<St` in the `surround` extension no longer moves the caret or changes the Visual selection, and `<Esc>` in that prompt keeps the selection. The `<C-R>=` expression prompt in Insert mode no longer moves the caret either, and `<C-F>` there no longer opens the command-line window
* [VIM-4374](https://youtrack.jetbrains.com/issue/VIM-4374) Fixed Ctrl+Click on a symbol not adding an entry to the [tag stack](https://vimhelp.org/tagsrch.txt.html#tag-stack). [`CTRL-T`](https://vimhelp.org/tagsrch.txt.html#CTRL-T) now returns to where the caret was before the click, as it does after `CTRL-]`, instead of reporting `E73: Tag stack empty` or going back to an older tag jump. The same goes for Ctrl+Shift+Click (Go to Type Declaration), Ctrl+Alt+Click (Go to Implementation), their keyboard shortcuts, and mappings such as `nmap gi <Action>(GotoImplementation)` or `:action` running `GotoDeclaration`, `GotoDeclarationOnly`, `GotoTypeDeclaration` or `GotoImplementation`
* [VIM-4351](https://youtrack.jetbrains.com/issue/VIM-4351) Fixed [`<C-O>`](https://vimhelp.org/motion.txt.html#CTRL-O) going back to the plain file instead of the diff tab where the jump was made. Jumps made in a diff now bring back the diff on the same side, also after Go to Declaration with Cmd+B or Ctrl+Click and in remote development. `<C-O>` also no longer stays where the caret already is after clicking another file in the Commit tool window, and no longer reports an error after jumping to another file
* [VIM-4329](https://youtrack.jetbrains.com/issue/VIM-4329) Fixed vertical scrolling around block inlays and soft wraps. `zt`, `CTRL-E`, `CTRL-F` and moving up with [`'scrolloff'`](https://vimhelp.org/options.txt.html#%27scrolloff%27) no longer stop in the second half of a soft-wrapped file, `zb` on a rendered doc comment shows all of it, editing a notebook cell next to a tall output no longer scrolls the caret off the screen, and `CTRL-E`/`CTRL-Y` step through a tall inlay one row at a time
* [VIM-4372](https://youtrack.jetbrains.com/issue/VIM-4372) Fixed the editor scrolling back and forth by a line when moving left and right with [`'scrolloff'`](https://vimhelp.org/options.txt.html#%27scrolloff%27) while sticky lines are shown at the top of the editor
* [VIM-4368](https://youtrack.jetbrains.com/issue/VIM-4368) Fixed the `surround` extension in [`:normal`](https://vimhelp.org/various.txt.html#%3Anormal) and in Visual block mode. `:normal yss"` now surrounds the line instead of waiting for a key, `:1,3normal yss<b>` puts a tag around each of the three lines, and `S` in Visual block mode surrounds the selection on every line of the block instead of only the last one
* [VIM-2524](https://youtrack.jetbrains.com/issue/VIM-2524) Fixed `cc` and `S` keeping the old indent of the line in C# files in Rider
* [VIM-4365](https://youtrack.jetbrains.com/issue/VIM-4365) Fixed `o` and `O` not opening a new line in the AI chat prompt. `<C-J>`, `<C-M>` and mappings ending in `<CR>` now break the line there too
* [VIM-4364](https://youtrack.jetbrains.com/issue/VIM-4364) Fixed an error when inserting a carriage return literally in Insert mode with `<C-V><CR>`, `<C-V><C-M>` or `<C-V>013`
* [VIM-4370](https://youtrack.jetbrains.com/issue/VIM-4370) Fixed undo in Rider and CLion [remote development](https://www.jetbrains.com/help/idea/remote-development-overview.html). `u` now undoes one command at a time instead of all recent changes at once, the first `u` after an Insert mode change no longer does nothing, and the first Insert mode edit in a document, such as `13GA<CR>// abc<Esc>`, is no longer lost
* [VIM-4369](https://youtrack.jetbrains.com/issue/VIM-4369) Fixed `<Esc>` closing the completion popup without leaving Insert mode in Rider remote development when the popup shows the type or overloads of the selected item. With `sethandler <Esc> i:ide`, `<Esc>` in Rider now only closes the completion popup, as configured
* [VIM-4371](https://youtrack.jetbrains.com/issue/VIM-4371) Fixed `p` with `ideaput` in [`'clipboard'`](https://vimhelp.org/options.txt.html#%27clipboard%27) replacing the system clipboard with the register text in remote development
* [VIM-4377](https://youtrack.jetbrains.com/issue/VIM-4377) Fixed extensions such as NERDTree still handling keys in the Project tool window after IdeaVim was turned off
* [VIM-4378](https://youtrack.jetbrains.com/issue/VIM-4378) Fixed an "Editor is already disposed" error after an IDE action that closes the editor tab, which then repeated on every following action run from a tool window
* [VIM-4379](https://youtrack.jetbrains.com/issue/VIM-4379) Fixed the UI freezing while typing in large projects

### Changes:
* [VIM-4374](https://youtrack.jetbrains.com/issue/VIM-4374) `gd` and `gD` now add an entry to the [tag stack](https://vimhelp.org/tagsrch.txt.html#tag-stack), so [`CTRL-T`](https://vimhelp.org/tagsrch.txt.html#CTRL-T) returns from them. In IdeaVim they jump with the IDE's Go to Declaration, the same navigation as `CTRL-]`, rather than searching the text for the word as Vim does

### Merged PRs:
* [2146](https://github.com/JetBrains/ideavim/pull/2146) by [1grzyb1](https://github.com/1grzyb1): VIM-3113 support autoselect option
* [2149](https://github.com/JetBrains/ideavim/pull/2149) by [1grzyb1](https://github.com/1grzyb1): VIM-2200 Open the command-line window with <C-F> from the command line
* [2153](https://github.com/JetBrains/ideavim/pull/2153) by [1grzyb1](https://github.com/1grzyb1): VIM-2342 Add fugitive extension
* [2157](https://github.com/JetBrains/ideavim/pull/2157) by [1grzyb1](https://github.com/1grzyb1): VIM-4346 Fix surround tag
* [2171](https://github.com/JetBrains/ideavim/pull/2171) by [1grzyb1](https://github.com/1grzyb1): VIM-4364 Type carriage return as line break in Insert mode

## 2.48.0, 2026-10-29

### Features:
* [VIM-748](https://youtrack.jetbrains.com/issue/VIM-748) [`|`](https://vimhelp.org/cmdline.txt.html#%3Abar) now separates Ex commands that take a pattern or free-form argument, such as [`:s`](https://vimhelp.org/change.txt.html#%3As) and [`:sort`](https://vimhelp.org/change.txt.html#%3Asort), so `:%s/foo/bar/|%s/baz/qux/` runs both substitutions and `:%sort u|1d` sorts and then deletes the first line. A `\|` inside the pattern or replacement is still regex alternation or a literal `|`, and a `|` inside a `:sort` pattern such as `:%sort /a|b/` stays part of it. As in Vim, [`:global`](https://vimhelp.org/repeat.txt.html#%3Aglobal), [`:vglobal`](https://vimhelp.org/repeat.txt.html#%3Avglobal), [`:normal`](https://vimhelp.org/various.txt.html#%3Anormal) and `:!` take the `|` as part of their argument
* [VIM-3963](https://youtrack.jetbrains.com/issue/VIM-3963) Vim can now be enabled in two more kinds of editors with the `'ideaeditor'` option: `main` for tabs in the main editor area that are not backed by a regular file, such as editors that third-party plugins open for in-memory or decrypted content, and `chat` for the prompt input of [JetBrains AI Assistant](https://www.jetbrains.com/help/ai-assistant/ai-chat.html) chats. Both are off by default — enable them with `:set ideaeditor+=main` or `:set ideaeditor+=chat`. The chat input starts in Insert mode, so `<Enter>` still sends the message
* [VIM-1306](https://youtrack.jetbrains.com/issue/VIM-1306) New `keylog` extension writes every key you type to a file, like Vim's [`-w`](https://vimhelp.org/starting.txt.html#-w) command line argument. Enable it with `set keylog`. The keys go to `ideavim.log` next to your ideavimrc, or to the file set with `let g:keylog_file = "~/vimlogs/ideavim.log"`
* [`:help`](https://vimhelp.org/helphelp.txt.html#%3Ahelp) now opens IdeaVim's own read-only help file inside the IDE instead of a web page. It lists every supported command with a description of what it does in IdeaVim, and `:help :s` or `:help i_CTRL-W` jumps straight to that command
* Action IDs can now be completed: press `<Tab>`/`<S-Tab>` after `:action` or `:actionlist` in the command line to cycle through matching IDs, and in `.ideavimrc` code completion suggests action IDs, with their names and descriptions, inside `<Action(...)>` and after `action`
* [VIM-1948](https://youtrack.jetbrains.com/issue/VIM-1948) New `'ideascrollcursor'` option makes the caret move with the text when scrolling with the mouse wheel or the scrollbar, keeping it [`'scrolloff'`](https://vimhelp.org/options.txt.html#%27scrolloff%27) lines from the edge of the window, as in Vim. It is off by default — enable it with `:set ideascrollcursor`
* [VIM-720](https://youtrack.jetbrains.com/issue/VIM-720) `<CR>`, `<Esc>` and the arrow keys can now be handed over to the IDE with [`sethandler`](https://github.com/JetBrains/ideavim/blob/master/doc/sethandler.md) for that key, e.g. `sethandler <CR> i:ide` or `sethandler <Esc> n:ide`. Handlers set for all shortcuts at once, such as `sethandler a:ide`, still leave these keys to Vim
* [VIM-2372](https://youtrack.jetbrains.com/issue/VIM-2372) The [NERDTree](https://github.com/JetBrains/ideavim/blob/master/doc/NERDTree-support.md) navigation keys `j`, `k`, `gg`, `G`, `<C-D>`, `<C-U>` and `/` can now be changed like the other NERDTree keys, e.g. `let g:NERDTreeMapSelectNext = '<C-N>'` or `let g:NERDTreeMapSpeedSearch = 'f'`. Changed `g:NERDTreeMap*` variables are applied the next time the Project tool window gets focus, without restarting the IDE
* [VIM-2293](https://youtrack.jetbrains.com/issue/VIM-2293) New `visual-multi` extension emulates [vim-visual-multi](https://github.com/mg979/vim-visual-multi) using the IDE's native carets. Enable it with `Plug 'mg979/vim-visual-multi'`. Press `<C-n>` to select the word under the cursor and add its next occurrence, `\\A` to select all occurrences, or `<C-Down>`/`<C-Up>` to add cursors on the lines below/above. During a session, `n`/`N` find the next/previous occurrence, `q`/`Q` skip or remove a region, `<Tab>` switches between regions and cursors, and `\\z`, `\\@`, `\\C` and `\\a` run a `:normal` command, run a macro, convert case and align the cursors. Keys can be changed with `g:VM_maps` and `g:VM_leader`. See the [documentation](https://github.com/JetBrains/ideavim/blob/master/doc/IdeaVim%20Plugins.md) for all keys and options
* Added the [`:function`](https://vimhelp.org/userfunc.txt.html#%3Afunction) command for listing user-defined functions. `:function` lists every global function with its arguments and flags. `:function MyFunc` shows a single function, and `:function /pattern` lists the functions whose names match the pattern
* [VIM-1975](https://youtrack.jetbrains.com/issue/VIM-1975) New `clever-f` extension emulates [clever-f.vim](https://github.com/rhysd/clever-f.vim). Enable it with `Plug 'rhysd/clever-f.vim'`. After `f{char}`, pressing `f` again jumps to the next `{char}` and `F` to the previous one, so `;` and `,` are not needed. The same works for `F`, `t` and `T`. Searches cross line boundaries, and the characters the search can jump to on the cursor line are highlighted. Behaviour can be changed with `g:clever_f_*` variables such as `g:clever_f_smart_case` or `g:clever_f_across_no_line`. See the [documentation](https://github.com/JetBrains/ideavim/blob/master/doc/IdeaVim%20Plugins.md) for all options

### Fixes:

* [VIM-4341](https://youtrack.jetbrains.com/issue/VIM-4341) Fixed the IDE freezing when searching with `/`, `n` or `*` in large files. The search count is now worked out in the background and shown when it is ready
* Fixed a single-line message, such as the search pattern shown by `n`, closing while it was still being updated. The [`'messagesopt'`](https://vimhelp.org/options.txt.html#%27messagesopt%27) `wait` delay now restarts each time the message changes, so pressing `n` repeatedly keeps the message open
* Fixed [`histadd()`](https://vimhelp.org/builtin.txt.html#histadd%28%29), `histdel()`, `histget()` and `histnr()` failing with `"?"` as the history name. As in Vim, `"?"` now refers to the search history, the same as `"/"`
* [VIM-1153](https://youtrack.jetbrains.com/issue/VIM-1153) [`.`](https://vimhelp.org/repeat.txt.html#.) now replays
  the keys you typed, as Vim does, instead of the recorded edits. Repeating a tag rename such as `cwdiv<Esc>` on
  another HTML tag now renames its closing tag too, and a completion accepted with `<C-Y>` or a mapping, or
  picked with `<C-N>`/`<C-P>`, is repeated with the completed text
* [VIM-4333](https://youtrack.jetbrains.com/issue/VIM-4333) Fixed [`=`](https://vimhelp.org/change.txt.html#%3D) and `==` reformatting the whole file instead of only the given lines in C/C++ files in CLion Nova
* [VIM-1314](https://youtrack.jetbrains.com/issue/VIM-1314) Pasting with the IDE paste action (`Cmd+V`/`Ctrl+V`) in Replace mode now overwrites the characters under the caret, as in Vim, instead of inserting the text before them. `<BS>` puts the original characters back
* [VIM-1894](https://youtrack.jetbrains.com/issue/VIM-1894) Fixed [`V`](https://vimhelp.org/visual.txt.html#V) on a collapsed fold selecting only its first line. Linewise Visual mode now takes in the whole folded region, so `Vd` on a collapsed `<div>` deletes the entire tag, and `Vj` onto a collapsed fold selects all of it
* [VIM-1503](https://youtrack.jetbrains.com/issue/VIM-1503) Fixed dead keys and input methods typing text into the document in Normal, Visual and Operator-pending modes. Pressing a dead key such as `'` after `vi` no longer replaces the Visual selection, and a composed character like `é` can be used as a command argument, e.g. `fé`
* [VIM-2524](https://youtrack.jetbrains.com/issue/VIM-2524) [`cc`](https://vimhelp.org/change.txt.html#cc) and [`S`](https://vimhelp.org/change.txt.html#S) on an empty or blank line now indent it to match the surrounding code, the same indent `o` on the line above would give, instead of keeping whatever white space the line already had
* Fixed [`%`](https://vimhelp.org/motion.txt.html#%25) jumping to the wrong bracket, or not moving, when an apostrophe that does not start a string sits between the brackets — in `(it's) y's`, `%` on `(` now jumps to the matching `)`
* Fixed `%` throwing an exception in an empty file
* Fixed `:/` and `:?` with an empty pattern throwing an exception. As in Vim, they now use the last search pattern, and report `E35: No previous regular expression` when there is none
* Fixed [`:continue`](https://vimhelp.org/eval.txt.html#%3Acontinue) inside a `:for` loop over a List hanging the IDE — `for x in [1, 2] | continue | endfor` now finishes
* Fixed [`slice()`](https://vimhelp.org/builtin.txt.html#slice%28%29) returning the whole list or string when the end index works out to zero — `slice([1, 2, 3], 0, 0)` now returns `[]`
* Fixed [`:tags`](https://vimhelp.org/tagsrch.txt.html#%3Atags) reporting an error when the line a tag jump was made from has since been deleted
* Fixed searching for a pattern containing `\<` throwing an exception while the [command-line window](https://vimhelp.org/cmdline.txt.html#cmdline-window) opened by `q:`, `q/` or `q?` is open
* Fixed the `ReplaceWithRegister` extension's `gr` in Visual mode deleting whole lines when the selection spans lines — with `vj` selecting from the middle of one line into the next, `gr` now replaces only the selected text and keeps the rest of both lines
* [VIM-841](https://youtrack.jetbrains.com/issue/VIM-841) Characterwise Visual mode can now select the end of line character, as in Vim. `v$` takes in the line break, so `v$x` deletes to the end of the line and joins the next line onto it, `v$y` yanks the text together with its trailing new line, and `vy` on an empty line yanks the new line
* [VIM-4228](https://youtrack.jetbrains.com/issue/VIM-4228) Fixed Expand Selection (`EditorSelectWord`) in Rider stopping at the current word when used in Visual mode with the caret on the last character of the word
* [VIM-4343](https://youtrack.jetbrains.com/issue/VIM-4343) Fixed `<Enter>` and `<Esc>` not working in popups such as the Recent Files switcher (`Cmd+E`/`Ctrl+E`) or Search Everywhere when no file is open. Mappings to IDE actions that start with Space, such as `map <leader>sf <Action>(GotoFile)` with `let mapleader = " "`, now also work in the Project tool window when no file is open, instead of Space opening a preview
* [VIM-4329](https://youtrack.jetbrains.com/issue/VIM-4329) Fixed `set scrolloff=999` not keeping the caret in the middle of the screen. Typing in Insert mode no longer scrolls the editor when [sticky lines](https://www.jetbrains.com/help/idea/sticky-lines.html) are shown, `cc`, `3cc` and `S` no longer scroll the screen, and the caret no longer moves off screen with `j` when rendered doc comments or other block inlays take up most of the window. With sticky lines shown, every `k` now scrolls the screen, not every other one
* [VIM-2796](https://youtrack.jetbrains.com/issue/VIM-2796) Fixed the `surround` extension's tag prompt not accepting `<Enter>`. `ysiwtem<CR>` now surrounds the word with `<em>`…`</em>`, the same as typing the closing `>`, and `<BS>` and `<C-W>` can be used to edit the tag name
* [VIM-3301](https://youtrack.jetbrains.com/issue/VIM-3301) Fixed the caret going under the [sticky lines](https://www.jetbrains.com/help/idea/sticky-lines.html) panel when moving up with `k` past the top of the screen
* [VIM-2374](https://youtrack.jetbrains.com/issue/VIM-2374) In the `multiple-cursors` extension, `I` and `A` on occurrences selected with `<C-n>` now insert before or append after each selection, as in [vim-multiple-cursors](https://github.com/terryma/vim-multiple-cursors), instead of at the start or end of each line. `I` and `A` in plain Visual mode keep their Vim meaning, and your own mappings for them are not overridden
* [VIM-1309](https://youtrack.jetbrains.com/issue/VIM-1309) Middle-click paste on Linux (X11) in Insert mode now pastes the `*` register at the caret, as in Vim, instead of moving the caret to the mouse position first
* [VIM-4269](https://youtrack.jetbrains.com/issue/VIM-4269) Fixed `/` in [NERDTree](https://github.com/JetBrains/ideavim/blob/master/doc/NERDTree-support.md) not opening speed search in trees outside tool windows, such as the File Structure popup
* [VIM-4349](https://youtrack.jetbrains.com/issue/VIM-4349) Fixed mappings of `'` and `` ` `` with a modifier being triggered by unrelated keys — `nmap <A-'> w` no longer runs on `<A-Right>`, and ``nmap <A-`> w`` no longer runs on keypad `0` with Alt. Mapping a character that only a shifted key types, such as `<A-%>`, now reports an error suggesting to map the key itself, e.g. `<A-S-5>`
* Fixed [`'langmap'`](https://vimhelp.org/options.txt.html#%27langmap%27) being applied twice to keys typed after the start of a mapping that did not match. With `set langmap=ig,gE` and a mapping starting with `g`, typing `ii` now runs `gg` instead of `gE`

### Merged PRs:
* [2082](https://github.com/JetBrains/ideavim/pull/2082) by [1grzyb1](https://github.com/1grzyb1): VIM-748 changing multiple commands with |
* [2088](https://github.com/JetBrains/ideavim/pull/2088) by [1grzyb1](https://github.com/1grzyb1): VIM-1153 replay all keystrokes during .
* [2096](https://github.com/JetBrains/ideavim/pull/2096) by [1grzyb1](https://github.com/1grzyb1): VIM-1306 Add keylog extension
* [2097](https://github.com/JetBrains/ideavim/pull/2097) by [1grzyb1](https://github.com/1grzyb1): VIM-1314 Replace mode paste with cmd+v
* [2090](https://github.com/JetBrains/ideavim/pull/2090) by [1grzyb1](https://github.com/1grzyb1): VIM-4333 Fix auto-indent handling in clion
* [2091](https://github.com/JetBrains/ideavim/pull/2091) by [1grzyb1](https://github.com/1grzyb1): VIM-3963 Allow enabling vim for plugin editors and ai chat windows
* [2098](https://github.com/JetBrains/ideavim/pull/2098) by [1grzyb1](https://github.com/1grzyb1): VIM-1894 include collapsed region during visual selection
* [2102](https://github.com/JetBrains/ideavim/pull/2102) by [1grzyb1](https://github.com/1grzyb1): VIM-1948 Scroll caret while mouse scrolling
* [2112](https://github.com/JetBrains/ideavim/pull/2112) by [1grzyb1](https://github.com/1grzyb1): VIM-720 Allow handling esc, enter, arrows directly by ide
* [2113](https://github.com/JetBrains/ideavim/pull/2113) by [1grzyb1](https://github.com/1grzyb1): VIM-1503 don't type dead keys
* [2115](https://github.com/JetBrains/ideavim/pull/2115) by [1grzyb1](https://github.com/1grzyb1): VIM-2372 Add missing mappings for navigation keys
* [2117](https://github.com/JetBrains/ideavim/pull/2117) by [1grzyb1](https://github.com/1grzyb1): VIM-2293 Implement Vim visual multi plugin
* [2119](https://github.com/JetBrains/ideavim/pull/2119) by [1grzyb1](https://github.com/1grzyb1): VIM-2524 calculate indent after cc
* [2139](https://github.com/JetBrains/ideavim/pull/2139) by [1grzyb1](https://github.com/1grzyb1): VIM-4329 Fix issues with high scrolloff value
* [2103](https://github.com/JetBrains/ideavim/pull/2103) by [citizenmatt](https://github.com/citizenmatt): Implement :function command to list functions
* [2086](https://github.com/JetBrains/ideavim/pull/2086) by [valis](https://github.com/valis): Don't treat quotes inside non-string tokens as string delimiters in %
* [2035](https://github.com/JetBrains/ideavim/pull/2035) by [AndDe-gourav](https://github.com/AndDe-gourav): Todo removing not selecting new line char
* [2142](https://github.com/JetBrains/ideavim/pull/2142) by [1grzyb1](https://github.com/1grzyb1): VIM-2374 I and A move to begginig/end of multi selection
* [2143](https://github.com/JetBrains/ideavim/pull/2143) by [1grzyb1](https://github.com/1grzyb1): VIM-1309 Don't move caret on middle paste in x11
* [2147](https://github.com/JetBrains/ideavim/pull/2147) by [1grzyb1](https://github.com/1grzyb1): VIM-4269 speed search on popups with nerdtree
* [2154](https://github.com/JetBrains/ideavim/pull/2154) by [1grzyb1](https://github.com/1grzyb1): VIM-4349 parse ' and ` keycodes in mappings
* [2158](https://github.com/JetBrains/ideavim/pull/2158) by [1grzyb1](https://github.com/1grzyb1): VIM-4329 Fix k movement scrolling with so=9999
* [2141](https://github.com/JetBrains/ideavim/pull/2141) by [citizenmatt](https://github.com/citizenmatt): Fix incorrect langmap when replaying failed map

## 2.47.3, 2026-10-05

### Fixes:
* [VIM-4336](https://youtrack.jetbrains.com/issue/VIM-4336) Fixed the caret ending up in the wrong place after IDE actions that run asynchronously in Rider, such as commenting a line

### Merged PRs:
* [2107](https://github.com/JetBrains/ideavim/pull/2107) by [1grzyb1](https://github.com/1grzyb1): VIM-4336 postpone caret normalization for async actions

## 2.47.2, 2026-10-02

### Features:
* [VIM-4335](https://youtrack.jetbrains.com/issue/VIM-4335) Added the `'ideaoutsideeditor'` option (on by default), which controls whether mappings to IDE actions such as `map <leader>sf <Action>(GotoFile)` keep working when no file is open. Use `:set noideaoutsideeditor` to leave all keys typed outside an editor to the IDE

### Merged PRs:
* [2100](https://github.com/JetBrains/ideavim/pull/2100) by [1grzyb1](https://github.com/1grzyb1): VIM-4335 guard outside editor dispatcher when ideaoutsideeditor

## 2.47.1, 2026-09-25

### Fixes:

* [VIM-2478](https://youtrack.jetbrains.com/issue/VIM-2478) [
  `:set noautoindent`](https://vimhelp.org/options.txt.html#%27autoindent%27) no longer removes the indent the IDE works
  out from your code. The option only copies the indent of the current line, and in Vim an indent from [
  `'indentexpr'`](https://vimhelp.org/options.txt.html#%27indentexpr%27) or [
  `'cindent'`](https://vimhelp.org/options.txt.html#%27cindent%27) is added whatever `'autoindent'` is set to, so `o`,
  `O` and `<CR>` in Insert mode now keep the indent of the new line in a file of a language the IDE has a formatter for,
  as Neovim does with its default `filetype indent on`. The caret still goes to column 0 where the IDE cannot work an
  indent out on its own, such as in a plain text file, and the indent is still removed again if you leave Insert mode
  without typing anything

### Changes:

* [VIM-4331](https://youtrack.jetbrains.com/issue/VIM-4331) A new line opened with `o`, `O` or `<CR>` now keeps its indent when you leave Insert mode without typing anything. Vim
  deletes such an indent, so that `o<Esc>` leaves a completely empty line, but in the IDE a line you have just opened is
  expected to stay where it is. `cc` and `S` still follow Vim and leave the line they empty without any indent
* IdeaVim now respects "Keep indents on empty lines" in Settings | Editor | Code Style. With it on, the line that `cc`
  or `S` empties keeps its indent instead of being left completely empty. The setting is off by default

### Merged PRs:
* [2084](https://github.com/JetBrains/ideavim/pull/2084) by [1grzyb1](https://github.com/1grzyb1): VIM-4331 keep the indent of a new line when leaving Insert mode

## 2.47.0, 2026-09-24

### Features:
* [VIM-3058](https://youtrack.jetbrains.com/issue/VIM-3058) Added the [`"#` register](https://vimhelp.org/change.txt.html#quote_%23), which holds the name of the alternate file — the file you last switched away from, the one [`CTRL-^`](https://vimhelp.org/editing.txt.html#CTRL-%5E) jumps back to. `"#p` puts it into the text, `@#` reads it in an expression, and `:registers` lists it under `%`. Like `%`, it reports the path relative to the content root, since IdeaVim has no current directory, and it is read only — `:let @# = 'other.txt'` reports `E354: Invalid register name: '#'`
* [VIM-1266](https://youtrack.jetbrains.com/issue/VIM-1266) Added the [`"%` register](https://vimhelp.org/change.txt.html#quote_%25), which holds the name of the file you are editing — `"%p` puts it into the text, and `:registers` now lists it along with the rest. Vim's `%` holds the buffer name as it was typed, which is usually a path relative to the current directory; IdeaVim has no current directory, so it reports the path relative to the content root, the same path that `CTRL-G` and `:file` already show
* [VIM-1370](https://youtrack.jetbrains.com/issue/VIM-1370) Added the [tag stack](https://vimhelp.org/tagsrch.txt.html#tag-stack), so a jump to a definition can be retraced the way Vim does it. [`CTRL-]`](https://vimhelp.org/tagsrch.txt.html#CTRL-%5D) now records the position it was jumped from, [`CTRL-T`](https://vimhelp.org/tagsrch.txt.html#CTRL-T) and [`:pop`](https://vimhelp.org/tagsrch.txt.html#%3Apop) walk back up those positions, [`:tag`](https://vimhelp.org/tagsrch.txt.html#%3Atag) without an argument walks back down again, and [`:tags`](https://vimhelp.org/tagsrch.txt.html#%3Atags) lists the stack with `>` marking where you are in it. All of them take a count, so `2<C-T>` and `:2pop` step back two tag jumps at once. The stack holds twenty entries, dropping the oldest once it is full, and a new tag jump made after walking back drops the entries you walked past. `gd` and `gD` are not tag commands and leave the stack alone, as in Vim
* Added the [`'tagstack'`](https://vimhelp.org/options.txt.html#%27tagstack%27) option (`'tgst'`), on by default. With `:set notagstack` a tag jump still navigates but records nothing, which is useful for a mapping that should not disturb the stack. Walking the stack is unaffected — `CTRL-T` keeps using whatever is already on it
* [VIM-1347](https://youtrack.jetbrains.com/issue/VIM-1347) Added built-in [`vim-signature`](https://github.com/kshenoy/vim-signature) extension — enable it with `Plug 'kshenoy/vim-signature'` and every local mark `a`-`z` of the file gets an icon in the gutter, so you can see where your marks are instead of having to remember. `m,` places the next free mark, `m-` clears the marks of the current line and `m<Space>` those of the whole buffer. `]'` and `['` walk through the marked lines in the order they appear, while `']`, `'[`, `` `] `` and `` `[ `` walk through the marks in the order of their letters — all of them take a count, and each one is a jump, so `''` and `<C-O>` bring you back. Those last four are Vim's own marks of the last change or yank and the plugin takes them over, as the original does; every key is a mapping to a `<Plug>` name, so `nmap gn <Plug>(SignatureGotoNextSpotAlpha)` and friends let you keep Vim's. `` ]` `` and `` [` `` are left alone, since IdeaVim already implements them as real motions. Global marks `A`-`Z` are not drawn, because with the default `ideamarks` they are IDE bookmarks, which the IDE shows in the gutter itself
* [VIM-2168](https://youtrack.jetbrains.com/issue/VIM-2168) Added the `'ideawindowjumps'` option, which gives every split its own [jump list](https://vimhelp.org/motion.txt.html#jump-motions) as in Vim. IdeaVim has always kept one list per project, so `<C-O>` in one split could take you back to a position you jumped from in another; with `:set ideawindowjumps` a new split starts with a copy of the list of the window it was split from and the two lists then go their own ways, so `:jumps`, `<C-O>` and `<C-I>` only ever see the jumps made in the window you are in. The IDE's own Back and Forward navigation stays project wide either way. Since window ids do not survive a restart, only one list per project is saved between sessions — the list of the most recently used window, which a window with no list of its own starts from
* [VIM-934](https://youtrack.jetbrains.com/issue/VIM-934) Added the [`'wildmenu'`](https://vimhelp.org/options.txt.html#%27wildmenu%27) option (`'wmnu'`), so the completion popup that `<Tab>` opens on the `:` command line can now be turned off with `:set nowildmenu` — previously it was always shown. With it off, `<Tab>` and `<S-Tab>` still cycle through the matches one at a time, and `<Left>` and `<Right>` move the caret instead of moving through the match list. The option is on by default, which is what IdeaVim has always done
* [VIM-4314](https://youtrack.jetbrains.com/issue/VIM-4314) [`%`](https://vimhelp.org/cmdline.txt.html#%3A_%25) and its [file name modifiers](https://vimhelp.org/cmdline.txt.html#filename-modifiers) are now expanded when a command runs, not just when `<Tab>` completes it — `:w %:h/backup.txt` writes a copy next to the current file, `:!mv % %:h/renamed.txt` renames it, and `:source`, `:split` and `:read` take `%` as well. `%` is the buffer name, which stays relative while the file is under a content root; `:p` forces the full path, `:h` takes the directory, `:t` the file name, `:r` drops the last extension and `:e` gives it, and they chain left to right, so `%:t:r` is the file name without its extension and `%:p:h:h` the parent of its directory. A backslash removes the special meaning, so `:!echo \%` prints a bare `%`, and a file name that itself contains a `%` is no longer expanded a second time. As in Vim, `:!` expands only the file name specials and leaves `$VAR` and `~` to the shell. Completion understands the modifiers too, so `:e %:h/<Tab>` now lists the files next to the current one instead of treating `%:h` as the file name
* Added built-in [`vim-textobj-line`](https://github.com/kana/vim-textobj-line) extension — enable it with `Plug 'kana/vim-textobj-line'` and you get two text objects for the current line: `al` selects every character of the line without the end of line character (the same as `0v$h`), and `il` leaves the leading and trailing whitespace out of it (the same as `^vg_`). So on an indented line, `dil` deletes the code and keeps the indent, while `dal` empties the line completely, and `yil`, `cil`, `gUal` and the rest work the same way from anywhere in the line, no matter where the caret is. As in the original, neither selects anything on an empty line, and `il` also does nothing on a line of whitespace only, since there is no text there to select. Set `let g:textobj_line_no_default_key_mappings = 1` before enabling the plugin to keep `al` and `il` free and map `<Plug>(textobj-line-al)` and `<Plug>(textobj-line-il)` yourself
* [VIM-2089](https://youtrack.jetbrains.com/issue/VIM-2089) Added built-in [`vim-visual-star-search`](https://github.com/bronson/vim-visual-star-search) extension — enable it with `Plug 'bronson/vim-visual-star-search'` and [`*`](https://vimhelp.org/pattern.txt.html#star) and [`#`](https://vimhelp.org/pattern.txt.html#%23) in Visual mode search forwards and backwards for the selected text instead of for the word under the caret. The selection is searched for literally, without the word boundaries the built-in `*` adds, so selecting `foo` also finds it inside `foobar`, and characters such as `.`, `*`, `[` and `~` match themselves instead of being read as a pattern. Every kind of selection works: `V*` searches for the whole line together with its end of line character, so it only matches text that ends a line, and a blockwise selection searches for its rows joined by end of line characters, as the original does. `n` and `N` repeat the search, [`gv`](https://vimhelp.org/visual.txt.html#gv) brings back the text you searched for, and the position you searched from goes on the [jump list](https://vimhelp.org/motion.txt.html#jumplist), so `''` and `<C-O>` return to it. Unlike the built-in `*`, the search honours [`'ignorecase'`](https://vimhelp.org/options.txt.html#%27ignorecase%27) and [`'smartcase'`](https://vimhelp.org/options.txt.html#%27smartcase%27), because the original searches with a plain `/`. A count is applied, so `3*` finds the third occurrence — the original loses it, as the `:<C-u>` in its mapping wipes the count off the command line. The plugin's `<leader>*` mapping, which greps the selection through the whole project, is not implemented
* [VIM-2663](https://youtrack.jetbrains.com/issue/VIM-2663) Added the [`:startinsert`](https://vimhelp.org/insert.txt.html#%3Astartinsert) (`:star`) and [`:startreplace`](https://vimhelp.org/insert.txt.html#%3Astartreplace) (`:startr`) commands, the counterparts of [`:stopinsert`](https://vimhelp.org/insert.txt.html#%3Astopinsert). `:startinsert` enters Insert mode where the caret is, exactly as `i` does, and `:startinsert!` first moves to the end of the line, as `A` does. `:startreplace` enters Replace mode as `R` does, and `:startreplace!` works like `$R`, so it starts by overwriting the last character of the line rather than appending after it — with `:set virtualedit=onemore` it goes one further and appends, just as `$` itself does. `<BS>` in the Replace mode they start restores the overwritten characters, like any other Replace session. Every caret takes part, so with several carets each one moves to the end of its own line. Like `:stopinsert`, they are meant for autocommands — `autocmd BufEnter scratch startinsert` opens a scratch buffer ready to type in. Neither takes a range or an argument; `:1startinsert` reports `E481: No range allowed` and `:startinsert foo` reports `E488: Trailing characters`
* [VIM-2478](https://youtrack.jetbrains.com/issue/VIM-2478) Added the [`'autoindent'`](https://vimhelp.org/options.txt.html#%27autoindent%27) option (`'ai'`). With `:set noautoindent`, `o`, `O`, `cc`, `S` and `<CR>` in Insert mode start the new line without any indent, and `:setlocal noautoindent` does this for the current buffer only. The option is on by default, as in Neovim. As in Vim, the indent that `cc` and `S` keep on the line is removed again when you leave Insert mode without typing anything, so `cc<Esc>` on an indented line now leaves an empty line instead of one full of white space
* [VIM-4324](https://youtrack.jetbrains.com/issue/VIM-4324) Added [`CTRL-W q`](https://vimhelp.org/windows.txt.html#CTRL-W_q), which closes the current window like `CTRL-W c`
* [VIM-2627](https://youtrack.jetbrains.com/issue/VIM-2627) The location of the ideavimrc file can now be set in Settings | Editor | Vim. The path may use `~`, environment variables such as `$VAR` or `${VAR}`, and IDE path macros such as `$APPLICATION_CONFIG_DIR$`, so `$APPLICATION_CONFIG_DIR$/ideavim/ideavimrc` keeps a separate configuration for each IDE. Leave it empty to use the default locations, which are also used while the configured file does not exist yet
* [VIM-3999](https://youtrack.jetbrains.com/issue/VIM-3999) Vim now works in the console of a run or debug configuration, e.g. the console of a debugged application. The new `'ideaeditor'` option lists the non-file editors IdeaVim is active in — `python` for the [Python console](https://www.jetbrains.com/help/pycharm/using-consoles.html) and `debug` for run and debug consoles, both on by default — so `:set ideaeditor-=debug` gives the debug console its native behaviour back
* [VIM-2629](https://youtrack.jetbrains.com/issue/VIM-2629) Added the `g:commentary_block_comments` variable to the [`vim-commentary`](https://github.com/tpope/vim-commentary) extension. IdeaVim uses a block comment when the range is not linewise, so `gciw` comments out a single word; set `let g:commentary_block_comments = 0` to always comment out whole lines, as the original plugin does
* [VIM-3796](https://youtrack.jetbrains.com/issue/VIM-3796) The [`matchit`](https://github.com/adelarsq/vim-matchit) extension now supports [`b:match_words`](https://vimhelp.org/pi_matchit.txt.html#b%3Amatch_words), so `%` can jump between your own pairs of words — `let b:match_words = 'begin:end,if:elsif:else:end'` makes `%` cycle through `if`, `elsif`, `else` and `end`
* [VIM-3198](https://youtrack.jetbrains.com/issue/VIM-3198) Added `<C-D>` and `<C-U>` to [NERDTree](https://github.com/JetBrains/ideavim/wiki/NERDTree-support), which move the selection half a page down and up

### Fixes:
* [VIM-3667](https://youtrack.jetbrains.com/issue/VIM-3667) Fixed mappings to IDE actions not working when no file is open. With `map <leader>sf <Action>(GotoFile)` in `~/.ideavimrc`, pressing `<leader>sf` used to do nothing once every editor tab was closed, because IdeaVim only listened for keys inside an editor. The keys of such Normal mode mappings are now picked up while the focus is on a non-text component of a project with no open editor — the Project tool window, for example — and go through the regular mapping machinery, so counts, `'timeout'` and recursive mappings behave as in an editor; `<Esc>` cancels a half-typed sequence. Only mappings whose right-hand side consists of `<Action>(...)` sequences take part, since there is no editor for anything else to act on: `nmap j gj` keeps `j` for the tool window, and the `:action GotoFile<CR>` form of the mapping is not picked up. Text fields such as Search Everywhere keep receiving typed characters, modal dialogs are left alone, and keys that do not start a mapping are left to the IDE
* Fixed [`gx`](https://vimhelp.org/pi_netrw.txt.html#netrw-gx) adding to the [jump list](https://vimhelp.org/motion.txt.html#jumplist) — pressing `gx` used to record the caret position as a jump and overwrite the [`'`](https://vimhelp.org/motion.txt.html#%27quote) mark, so a following [`CTRL-O`](https://vimhelp.org/motion.txt.html#CTRL-O) landed back on the caret's own line instead of returning to the previous jump. As in Vim, `gx` opens the URL without touching the jump list
* Fixed the [word text objects](https://vimhelp.org/motion.txt.html#v_iw) throwing an exception when they reached the very start of the file — growing a right-to-left Visual selection with `iw`, `aw`, `iW` or `aW` looks one character back to decide where the previous word begins, and at offset 0 there is no such character. Starting on the second character of the file and pressing `v`, `h`, `iw` now selects back to the start of the file instead of reporting an internal error
* Fixed [`g8`](https://vimhelp.org/various.txt.html#g8) reporting the hex value of a single UTF-16 code unit instead of the UTF-8 bytes of the character under the caret, which is what it is supposed to print — `é` now reports `c3 a9` rather than `e9`, and a character outside the Basic Multilingual Plane such as `😀` reports all four of its bytes rather than half of a surrogate pair. ASCII characters are unchanged. Vim also appends the bytes of any trailing composing characters, separated by `+`; IdeaVim still does not
* Fixed `g8` throwing an exception when there is no character under the caret — in an empty file, or on an empty line, the caret sits where the line break is. As in Vim, which puts the cursor on the line's terminating NUL, `g8` now reports `NUL` instead of reporting an internal error or, on an empty line in the middle of the file, the hex value of the line feed
* Fixed the caret position after [`r`](https://vimhelp.org/change.txt.html#v_r) in Visual mode — replacing a selection left the caret at the end of the replaced text instead of on its first character. With the caret on the first `f` of `abcdffffff`, `v2lra` now leaves it on the first of the three `a`s, as in Vim
* Fixed `<End>` always being captured by Vim — `<End>`, `<S-End>`, `<C-End>` and `<C-S-End>` are no longer Vim-only editor keys, so [`sethandler <End> a:ide`](https://jb.gg/vim-sethandler) can release them to the IDE. IdeaVim still handles them when no handler is set
* [VIM-4308](https://youtrack.jetbrains.com/issue/VIM-4308) Fixed the current search match being drawn with a box around it after the search was over. The box now only appears while [`'incsearch'`](https://vimhelp.org/options.txt.html#%27incsearch%27) is previewing the pattern you are typing, and only in the window you are searching in — accepting the search with `<CR>`, cancelling it with `<Esc>`, `n`, `N`, moving the caret, editing the text, toggling [`'hlsearch'`](https://vimhelp.org/options.txt.html#%27hlsearch%27) and clicking into another window all leave every match looking the same. This is what a stock Vim looks like: its default colour scheme links the [`CurSearch`](https://vimhelp.org/syntax.txt.html#hl-CurSearch) highlight group to `Search`, so the match under the cursor is drawn no differently from the rest unless you define `CurSearch` yourself. Neovim does define it, which is why the box shows up there
* Fixed [`gv`](https://vimhelp.org/visual.txt.html#gv) reselecting one character too many. In Visual mode `gv` swaps the current selection for the previous one, and the restored selection ran one character past where it ended — with `foo bar` on the first line and `bar foo` on the second, `viw` on `foo`, `<Esc>`, `j`, `viw` and then `gv` selected `foo ` instead of `foo`
* Fixed `da(` inside a nested block swallowing the enclosing brackets. A characterwise delete or yank spanning several lines is promoted to [linewise](https://vimhelp.org/change.txt.html#linewise) only when there is nothing but white space before its start and after its end, but the check for what comes after skipped the very first character following the range. So with an outer block opened on one line, an inner one opened on the next, and both closed by `))` on a third, `da(` on the inner `(` deleted the last two lines whole and took the outer `)` with them, instead of deleting just the inner block
* Fixed a yank with a [blockwise-forced motion](https://vimhelp.org/motion.txt.html#o_CTRL-V) keeping only its first line. `CTRL-V` after the operator makes the motion cover a rectangle, but the yank stored just the top row of it, characterwise — with `abcde` above `fghij`, `y<C-V>j` followed by `p` now puts the two-row block `a`/`f` back as a block instead of pasting a single `a`. In builds with assertions enabled it reported an internal error instead
* [VIM-4319](https://youtrack.jetbrains.com/issue/VIM-4319) Fixed IdeaVim reporting an internal error when it was disabled, uninstalled or updated without restarting the IDE. The plugin used to shut itself down after the platform had already unregistered its services, so the shutdown could no longer reach them and failed with a null pointer exception. It now shuts down just before the platform unloads it, while everything it needs is still there, which also means its listeners are properly removed and typing is handed back to the IDE — so after switching IdeaVim off the keys behave as they would with the plugin never installed, without a restart
* Fixed [`CTRL-R CTRL-F`](https://vimhelp.org/cmdline.txt.html#c_CTRL-R_CTRL-F) reporting an internal error on the command line when the [`'incsearch'`](https://vimhelp.org/options.txt.html#%27incsearch%27) match ended at the very end of the file. The file name is looked for just past the match, where there is nothing left, so searching for the last word of the file and pressing `CTRL-R CTRL-F` now reports `E446: No file name under cursor`, as Vim does
* [VIM-2010](https://youtrack.jetbrains.com/issue/VIM-2010) Fixed [`.`](https://vimhelp.org/repeat.txt.html#.) replaying an import that the IDE added while you were typing. IdeaVim records every change the document goes through during an insert, which is how auto-inserted brackets and indents get replayed too, but an `import` line put in by [Add unambiguous imports on the fly](https://www.jetbrains.com/help/idea/creating-and-optimizing-imports.html#auto-importing), by the Alt+Enter fix or by the completion popup is not something you typed. Those changes are now left out of the recording — in a Java file with two `Set<String>` fields, changing the first one with `cf>List<String>` also adds `import java.util.List;` at the top of the file, and `.` on the second field now changes just that field instead of typing the text of the import into it as well. Picking the class from the completion popup is recorded correctly too: it inserts the fully qualified `java.util.List`, adds the import and then shortens the name again, and `.` used to replay that whole round trip and leave the caret in the middle of it
* [VIM-2127](https://youtrack.jetbrains.com/issue/VIM-2127) Fixed the closing HTML or XML tag not being renamed together with the opening one. Editing a tag name in Insert mode or with `r` now updates its pair as it does without IdeaVim — `r` on the last letter of `<tag></tag>` followed by `s` gives `<tas></tas>`
* [VIM-4318](https://youtrack.jetbrains.com/issue/VIM-4318) Fixed [`gv`](https://vimhelp.org/visual.txt.html#gv) after `:'<,'>sort` selecting only the last line. `gv` now reselects all the sorted lines, and after `:'<,'>sort u` the lines that remain once the duplicates are gone. The same applied to other commands that rewrite the whole selection at once, such as `gU` and `g?`
* [VIM-4326](https://youtrack.jetbrains.com/issue/VIM-4326) Fixed Visual mode mappings in [Select mode](https://vimhelp.org/visual.txt.html#Select-mode-mapping). As in Vim, the right-hand side of a `:map` or `:vmap` mapping is now run as if in Visual mode and Select mode is restored afterwards, instead of the keys being typed over the selection — with `:noremap j nzz`, pressing `j` in Select mode extends the selection to the next match
* [VIM-3093](https://youtrack.jetbrains.com/issue/VIM-3093) Fixed typing and scrolling slowing down in large files with [`'hlsearch'`](https://vimhelp.org/options.txt.html#%27hlsearch%27) on and a pattern with many matches. Only the matches in and around the visible part of the editor are highlighted now, and more are highlighted as you scroll
* [VIM-1180](https://youtrack.jetbrains.com/issue/VIM-1180) Fixed [`:!`](https://vimhelp.org/various.txt.html#%3A%21cmd) hanging on a command that reads standard input — `:!sort` never finished, because its input was left open and the command kept waiting for text that could never arrive, and the IDE stayed busy until the process was killed. The input is now closed as soon as there is nothing to send, so the command sees the end of input and exits, as it does in Neovim. Filtering lines through a command, as in `:%!sort`, is unaffected, and interactive commands are still not supported

### Changes:
* IdeaVim's own options are now all prefixed with `idea`, so it is clear at a glance which options are IdeaVim's and which are Vim's. `'lookupkeys'`, `'trackactionids'` and `'visualdelay'` are now `'idealookupkeys'`, `'ideatrackactionids'` and `'ideavisualdelay'`. The old names still work, so an existing `~/.ideavimrc` needs no changes, but they are deprecated and only the new name is reported by `:set` and `:set all`. `'trackactionids'` keeps its `'tai'` abbreviation
* The `'pythonconsole'` option has been removed in favour of the `python` value of the new `'ideaeditor'` option. Replace `set nopythonconsole` in `~/.ideavimrc` with `set ideaeditor-=python`
* [`CTRL-T`](https://vimhelp.org/tagsrch.txt.html#CTRL-T) is no longer a second key for [`CTRL-O`](https://vimhelp.org/motion.txt.html#CTRL-O). It used to step back along the [jump list](https://vimhelp.org/motion.txt.html#jumplist); it now walks back up the [tag stack](https://vimhelp.org/tagsrch.txt.html#tag-stack) as in Vim, and reports `E73: Tag stack empty` when no tag jump has been made. `CTRL-O` is unchanged and remains the way to walk the jump list
* Removed the user surveys — the "Take Survey" entry is gone from the IdeaVim status bar menu, and uninstalling IdeaVim no longer opens a survey in the browser

### Merged PRs:
* [2074](https://github.com/JetBrains/ideavim/pull/2074) by [1grzyb1](https://github.com/1grzyb1): VIM-3796 support match_words in matchit
* [2072](https://github.com/JetBrains/ideavim/pull/2072) by [1grzyb1](https://github.com/1grzyb1): VIM-3198 add fast scroll in nerdtree
* [2071](https://github.com/JetBrains/ideavim/pull/2071) by [1grzyb1](https://github.com/1grzyb1): VIM-3093 Render only visible highlights
* [2070](https://github.com/JetBrains/ideavim/pull/2070) by [1grzyb1](https://github.com/1grzyb1): VIM-4326 run mapping from select mode in visual mode
* [2065](https://github.com/JetBrains/ideavim/pull/2065) by [1grzyb1](https://github.com/1grzyb1): VIM-3999 enable vim in debug console
* [2064](https://github.com/JetBrains/ideavim/pull/2064) by [1grzyb1](https://github.com/1grzyb1): VIM-2629 commentary block comments variable
* [2063](https://github.com/JetBrains/ideavim/pull/2063) by [1grzyb1](https://github.com/1grzyb1): VIM-2627 Configure ideavimrc path
* [2062](https://github.com/JetBrains/ideavim/pull/2062) by [1grzyb1](https://github.com/1grzyb1): VIM-4324 add close window command
* [2060](https://github.com/JetBrains/ideavim/pull/2060) by [1grzyb1](https://github.com/1grzyb1): VIM2663 Implement startinsert and startrepeat commands
* [2059](https://github.com/JetBrains/ideavim/pull/2059) by [1grzyb1](https://github.com/1grzyb1): VIM-2478 restore auto indent after actions
* [2058](https://github.com/JetBrains/ideavim/pull/2058) by [1grzyb1](https://github.com/1grzyb1): VIM-2127 Update corresponding html tag while editing
* [2057](https://github.com/JetBrains/ideavim/pull/2057) by [1grzyb1](https://github.com/1grzyb1): VIM-2089 Implement visual star search plugin
* [2038](https://github.com/JetBrains/ideavim/pull/2038) by [1grzyb1](https://github.com/1grzyb1): VIM-4318 Restore selection with gv after sort
* [2053](https://github.com/JetBrains/ideavim/pull/2053) by [1grzyb1](https://github.com/1grzyb1): VIM-2010 fix repeat insert with import
* [2052](https://github.com/JetBrains/ideavim/pull/2052) by [1grzyb1](https://github.com/1grzyb1): VIM-2700 Navigate between split diff windows
* [2049](https://github.com/JetBrains/ideavim/pull/2049) by [1grzyb1](https://github.com/1grzyb1): VIM-1974 implement textobj-line extension
* [2046](https://github.com/JetBrains/ideavim/pull/2046) by [1grzyb1](https://github.com/1grzyb1): VIM-3667 handle vim shortcuts outside editor
* [2045](https://github.com/JetBrains/ideavim/pull/2045) by [1grzyb1](https://github.com/1grzyb1): VIM-4321 Set configurable key in xml
* [2044](https://github.com/JetBrains/ideavim/pull/2044) by [1grzyb1](https://github.com/1grzyb1): VIM-4319 turn off plugin before unload
* [2037](https://github.com/JetBrains/ideavim/pull/2037) by [1grzyb1](https://github.com/1grzyb1): VIM-4314 Expand % signs in commands
* [2034](https://github.com/JetBrains/ideavim/pull/2034) by [1grzyb1](https://github.com/1grzyb1): VIM-4308 Don't update the current search match highlight when no search is active
* [2033](https://github.com/JetBrains/ideavim/pull/2033) by [AndDe-gourav](https://github.com/AndDe-gourav): fix range of visual selection
* [2029](https://github.com/JetBrains/ideavim/pull/2029) by [AndDe-gourav](https://github.com/AndDe-gourav): Fix caret position after change visual character
* [2022](https://github.com/JetBrains/ideavim/pull/2022) by [1grzyb1](https://github.com/1grzyb1): Remove end from Vim only editor keys
* [2029](https://github.com/JetBrains/ideavim/pull/2029) by [AndDe-gourav](https://github.com/AndDe-gourav): Fix caret position after change visual character
* [2022](https://github.com/JetBrains/ideavim/pull/2022) by [1grzyb1](https://github.com/1grzyb1): Remove end from Vim only editor keys
* [2021](https://github.com/JetBrains/ideavim/pull/2021) by [1grzyb1](https://github.com/1grzyb1): VIM-3058 alternate file name register
* [2020](https://github.com/JetBrains/ideavim/pull/2020) by [1grzyb1](https://github.com/1grzyb1): VIM-1370 Implement tag stack in IdeaVim
* [2018](https://github.com/JetBrains/ideavim/pull/2018) by [1grzyb1](https://github.com/1grzyb1): VIM-1347 Implements Signature marks plugin
* [2014](https://github.com/JetBrains/ideavim/pull/2014) by [1grzyb1](https://github.com/1grzyb1): VIM-4312 correct linewise delete promotion when range end has trailing non-whitespace
* [2007](https://github.com/JetBrains/ideavim/pull/2007) by [1grzyb1](https://github.com/1grzyb1): VIM-1266 file name from percent register
* [2005](https://github.com/JetBrains/ideavim/pull/2005) by [1grzyb1](https://github.com/1grzyb1): VIM-1180 Pass eof to external command
* [2001](https://github.com/JetBrains/ideavim/pull/2001) by [1grzyb1](https://github.com/1grzyb1): VIM-934 support for wildmenu option
* [2000](https://github.com/JetBrains/ideavim/pull/2000) by [1grzyb1](https://github.com/1grzyb1): VIM-2168 separate history per split window

## 2.46.2, 2026-08-24

### Features:
* [VIM-4312](https://youtrack.jetbrains.com/issue/VIM-4312) Added the `'pythonconsole'` option (on by default). Set `:set nopythonconsole` in `~/.ideavimrc` to disable Vim keybindings in the Python console

### Merged PRs:
* [2013](https://github.com/JetBrains/ideavim/pull/2013) by [1grzyb1](https://github.com/1grzyb1): VIM-4312 Option to disbale vim in python console

## 2.46.1, 2026-08-21

### Fixes:
* [VIM-4310](https://youtrack.jetbrains.com/issue/VIM-4310) Fixed an unknown `:` command reporting the parser's own diagnostic, complete with the full list of token names it was expecting — `:^` now reports `E492: Not an editor command: ^` as Vim does, and `:1,2^abc` reports the command without the range. An error inside a command that is recognised, such as `:echo ^523`, no longer lists the expected tokens either
* [VIM-4309](https://youtrack.jetbrains.com/issue/VIM-4309) Fixed the `YankRing` extension's `<C-P>` and `<C-N>` appearing to do nothing when [`'clipboard'`](https://vimhelp.org/options.txt.html#%27clipboard%27) contains `unnamed` or `unnamedplus` — cycling to another entry in the ring re-pasted from the system clipboard, putting the text it was replacing straight back

### Merged PRs:
* [2010](https://github.com/JetBrains/ideavim/pull/2010) by [1grzyb1](https://github.com/1grzyb1): VIM-4310 Don't show full parser error message
* [2009](https://github.com/JetBrains/ideavim/pull/2009) by [1grzyb1](https://github.com/1grzyb1): VIM-4309 cycle pastes from unnamed register

## 2.46.0, 2026-08-18

### Features:
* [VIM-301](https://youtrack.jetbrains.com/issue/VIM-301) Added built-in [`YankRing`](https://github.com/vim-scripts/YankRing.vim) extension — enable it with `Plug 'YankRing.vim'` to keep a history of everything you yank, delete or change. Right after a paste, `<C-P>` and `<C-N>` swap the pasted text for the previous or next entry in the ring, so you can reach for something you copied a few yanks ago without going back for it; this works after `p`, `P`, `gp`, `gP` and the `]p`/`[p`/`]P`/`[P` variants. `:YRShow` lists the ring, `:YRClear` empties it, `:YRReplace {offset}` cycles by an explicit offset, and `let g:yankring_max_history = {n}` sets how many entries are kept (default 100)
* [VIM-4275](https://youtrack.jetbrains.com/issue/VIM-4275) Added [modeless selection](https://vimhelp.org/gui.txt.html#modeless-selection) in the editor for modes that [`'mouse'`](https://vimhelp.org/options.txt.html#%27mouse%27) leaves out — dragging with the left button still selects text so you can copy it, but the selection no longer moves the caret, does not start Visual mode, and is not something operators act on; it goes away as soon as you type a command or start another selection. Turning the mouse off for a mode also no longer takes the IDE's mouse features with it: the context menu, gutter clicks, middle-click paste, and `Ctrl`/`Alt`/`Shift` gestures keep working, since only a plain left-button click over text is Vim's to interpret
* [VIM-4304](https://youtrack.jetbrains.com/issue/VIM-4304) Added command-line mode support to [`sethandler`](https://jb.gg/vim-sethandler) — the new `c` mode letter decides who owns a shortcut while the `:` command line is active (previously it always followed the Normal mode handler). Since later definitions override earlier ones, `sethandler <F2> a:ide c:vim` hands the shortcut to the IDE everywhere except the command line, which keeps a `cnoremap <F2> …` mapping working
* [VIM-2694](https://youtrack.jetbrains.com/issue/VIM-2694) The match the cursor is on is now highlighted differently from the other [`'hlsearch'`](https://vimhelp.org/options.txt.html#%27hlsearch%27) matches, as Vim's [`CurSearch`](https://vimhelp.org/syntax.txt.html#hl-CurSearch) — after `/lorem` or `n`, the match you land on is drawn with a box around it while the rest keep the plain search highlight, and the box follows the caret as you move between matches. Previously only the [`'incsearch'`](https://vimhelp.org/options.txt.html#%27incsearch%27) preview was highlighted this way, so once the search was accepted every match looked the same
* [VIM-1565](https://youtrack.jetbrains.com/issue/VIM-1565) Added the [`:stopinsert`](https://vimhelp.org/insert.txt.html#%3Astopinsert) command (`:stopi`), which leaves Insert or Replace mode as if you had pressed `Esc`, and does nothing in any other mode. It is meant to be used from an autocommand, which is Vim's answer to "always come back to Normal mode when I switch files": `autocmd BufEnter * stopinsert` does exactly that. Leaving Insert mode is now something the handler has to ask for — the buffer and window events (`BufEnter`, `BufLeave`, `WinEnter`, `WinLeave`) no longer end an insert session merely because a handler is registered for them
* [VIM-893](https://youtrack.jetbrains.com/issue/VIM-893) Added an "Enable repeating keys in macOS on press and hold" checkbox to Settings | Editor | Vim, so the setting can be changed at any time — previously the choice was only offered once, in a notification the first time IdeaVim started, and there was no way to go back on it afterwards. As before, it writes the `ApplePressAndHoldEnabled` system setting (the same as running `defaults write -g ApplePressAndHoldEnabled 0`), and since macOS only reads that when an application starts, the IDE asks to restart for the change to take effect

### Fixes:
* [VIM-4292](https://youtrack.jetbrains.com/issue/VIM-4292) Fixed `d}` in the middle of a paragraph swallowing the blank line that separates it from the next one, and `y}` yanking a trailing new line that Vim does not yank — an [exclusive](https://vimhelp.org/motion.txt.html#exclusive) motion that ends in column 1 now stops at the end of the previous line, as in Vim. The same adjustment now also applies to operators built on [`'operatorfunc'`](https://vimhelp.org/options.txt.html#%27operatorfunc%27) and `g@`, such as the `commentary` extension's `gc}`
* [VIM-4290](https://youtrack.jetbrains.com/issue/VIM-4290) Fixed `dw`, `dW` and `de` doing nothing when the caret is on the last character of the file — the operator is now applied to the rest of the file, so the character is deleted
* [VIM-4293](https://youtrack.jetbrains.com/issue/VIM-4293) Fixed `d}` and `y}` on the very first character of the file being characterwise instead of linewise
* [VIM-4289](https://youtrack.jetbrains.com/issue/VIM-4289) Fixed the WORD motions `W`, `E` and `B` stopping where the writing system changes — a [WORD](https://vimhelp.org/motion.txt.html#WORD) is any run of non-blank characters, so `E` on `abcあいう def` now lands on `う` rather than on `c`
* [VIM-4291](https://youtrack.jetbrains.com/issue/VIM-4291) Fixed word motions treating every character above Latin-1 as a word character — non-ASCII punctuation now ends a word, so `w` on `foo—bar` stops at the em dash and `2e` on `です。next` stops at the ideographic full stop
* [VIM-4294](https://youtrack.jetbrains.com/issue/VIM-4294) Fixed the sentence motion `)` landing past the end of a file that ends with a new line, and `d)` on the last sentence deleting that new line along with it
* [VIM-4295](https://youtrack.jetbrains.com/issue/VIM-4295) Fixed `da"` ignoring a tab after the closing quote — a tab now counts as trailing white space, as in Vim, so the leading space is left alone
* [VIM-4163](https://youtrack.jetbrains.com/issue/VIM-4163) Fixed the count being ignored for the [inner quote](https://vimhelp.org/motion.txt.html#v_iquote) text objects — `d2i"` now includes the quotes themselves (but not the surrounding white space that `da"` would take)
* [VIM-2878](https://youtrack.jetbrains.com/issue/VIM-2878) Fixed the [`n` flag](https://vimhelp.org/change.txt.html#%3As_flags) of `:substitute` performing the substitution instead of counting — `:%s/foo/bar/n` now only reports how many matches there are, e.g. `2 matches on 2 lines`, and leaves the text untouched
* [VIM-4300](https://youtrack.jetbrains.com/issue/VIM-4300) Fixed `:substitute` with a backslash delimiter failing with `E383` — `:s\/new/` now reuses the last search pattern and `:s\&new&` the last substitute pattern
* [VIM-4296](https://youtrack.jetbrains.com/issue/VIM-4296), [VIM-4297](https://youtrack.jetbrains.com/issue/VIM-4297) Fixed a search branch that ultimately fails to match leaving its captures behind — [`\zs`](https://vimhelp.org/pattern.txt.html#%2F%5Czs) and [`\ze`](https://vimhelp.org/pattern.txt.html#%2F%5Cze) in a discarded alternative no longer move the start or end of the match (e.g. `a\zsc\|ab` matched only `b` in `ab`), and a capture group in one is no longer reported as matched
* [VIM-4298](https://youtrack.jetbrains.com/issue/VIM-4298) Fixed a [look-behind](https://vimhelp.org/pattern.txt.html#%2F%5C%40%3C%3D) with alternatives of different lengths giving up after the first one — `\%(a\|ab\)\@<=c` now matches the `c` in `abc`
* [VIM-4299](https://youtrack.jetbrains.com/issue/VIM-4299) Fixed ignoring case being applied to a [character class](https://vimhelp.org/pattern.txt.html#%2F%5B%5D) inside a collection — `\c[[:upper:]]` no longer matches lowercase letters, while `\c` still applies to the individual characters and ranges of the collection
* Fixed the "See What's New" action in the update notification doing nothing in split mode (the frontend/backend architecture also used by [remote development](https://www.jetbrains.com/help/idea/remote-development-overview.html)) — the release notes page is bundled with the plugin, which only the backend can read, so the page is now loaded from there and opens as expected
* [VIM-2879](https://youtrack.jetbrains.com/issue/VIM-2879) Fixed the last search term staying highlighted after an IDE restart — with [`'hlsearch'`](https://vimhelp.org/options.txt.html#%27hlsearch%27) on, every open project used to come up with the previous session's `/` match still highlighted; search highlights are now cleared on startup, as in Vim
* [VIM-4272](https://youtrack.jetbrains.com/issue/VIM-4272) Fixed a linewise yank losing its type in the [`*` register](https://vimhelp.org/gui_x11.txt.html#quotestar) on Linux — the PRIMARY selection stores plain text only, so the register's type was guessed back from that text, and a line whose trailing spaces the selection had dropped no longer looked linewise. While nothing else has claimed the selection, the type IdeaVim published with the text is now kept, so `yy` followed by `"*p` pastes on a new line instead of inside the current one, and `:registers` reports `*` as `l`. The type also survives once the selection is no longer IdeaVim's — which happens routinely, since the IDE republishes the editor selection as it changes — as long as the text is still recognisably the yanked text with its trailing new line or trailing spaces eaten in transit. The [`+` register](https://vimhelp.org/gui.txt.html#quoteplus) recovers its type the same way
* [VIM-4272](https://youtrack.jetbrains.com/issue/VIM-4272) Fixed a linewise paste overwriting the register it pasted from when [`'clipboard'`](https://vimhelp.org/options.txt.html#%27clipboard%27) contains `unnamed` on Linux — `p` reindents the pasted lines with the IDE's action, which needs them selected, and that selection was published as the [PRIMARY selection](https://vimhelp.org/gui_x11.txt.html#quotestar), the very `*` register the unnamed register points at. Pasting again inserted the reindented lines instead of the text you had yanked, duplicated or broken; the temporary selection is now kept out of the system selection
* Fixed autocommand events firing for IdeaVim's own internal editors — the [command-line window](https://vimhelp.org/cmdline.txt.html#cmdwin), the `:substitute` preview and the control characters editor are an implementation detail rather than a file you opened, so `autocmd BufEnter * …` and the other buffer events no longer run when one of them opens or closes
* [VIM-4302](https://youtrack.jetbrains.com/issue/VIM-4302) Fixed Vim not working in the [Python console](https://www.jetbrains.com/help/pycharm/using-consoles.html) started with "Run file in Python Console" — such a console is named after the run configuration instead of "Python Console", so it wasn't recognised; Normal mode, motions, and `Esc` now work in its input as they do in the console opened from the tool window
* [VIM-2074](https://youtrack.jetbrains.com/issue/VIM-2074) Fixed `<BS>` in [Replace mode](https://vimhelp.org/insert.txt.html#Replace-mode) not bringing the replaced text back — Vim remembers what each typed character replaced, and backspace undoes those replacements one at a time, so `R` followed by `mushroom` and eight backspaces leaves `grzyb` exactly as it was. Characters typed past the end of the line replaced nothing, so backspacing over one deletes it instead, and a `<CR>` typed in Replace mode is undone by joining the lines back together. Backspacing beyond where the replacement started only moves the caret and leaves that text alone, as does moving the caret with the arrow keys first, since that begins a new run of replacements. `<C-W>` restores the characters it steps over in the same way, rather than deleting the word
* [VIM-2370](https://youtrack.jetbrains.com/issue/VIM-2370) Fixed a linewise paste reindenting the pasted lines even with "Reformat on paste" set to "None" in Settings | Editor | General | Smart Keys — `p` reindents with the IDE's action so that pasted code lands at the surrounding indent, but that is exactly what turning the setting off asks it not to do, so `yyp` now repeats the line as it was written. Where the caret ends up is not affected by the setting: `gp` still leaves it at the start of the following line either way
* [VIM-2536](https://youtrack.jetbrains.com/issue/VIM-2536) Fixed [`:normal`](https://vimhelp.org/various.txt.html#%3Anormal) losing the first new line in its keys and everything after it when they came from an [`:execute`](https://vimhelp.org/eval.txt.html#%3Aexecute) string — `:exe "normal! iX\<CR>Y"` typed only `X`, because `\<CR>` was parsed into a line feed and a line feed ends the Ex command line. `\<CR>` (and `\<Enter>`, `\<Return>`) is now a carriage return as in Vim, so it reaches `:normal` as the Enter key, and `\<NL>`, `\<NewLine>`, `\<LineFeed>` and `\<LF>` are recognised as the same key as `\<C-J>`. This also fixes a register built the same way: `let @q = "iX\<CR>Y\<Esc>"` followed by `@q` now inserts both lines. A line feed still separates commands where it isn't part of the argument, so `:exe "echo 1\nnormal! x"` runs both
* Fixed `:normal` ending an insert session when it is run while you are in Insert or Replace mode — as in Vim, its keys are executed as Normal mode commands and the mode you were in is restored afterwards, rather than the command dropping you into Normal mode. This is reached from an autocommand, so `autocmd BufEnter * normal! x` no longer takes you out of Insert mode when you switch files (use [`:stopinsert`](https://vimhelp.org/insert.txt.html#%3Astopinsert) if that is what you want)

### Merged PRs:
* [1996](https://github.com/JetBrains/ideavim/pull/1996) by [1grzyb1](https://github.com/1grzyb1): Fixes before release
* [1995](https://github.com/JetBrains/ideavim/pull/1995) by [1grzyb1](https://github.com/1grzyb1): VIM-2536 NL characters in commands
* [1994](https://github.com/JetBrains/ideavim/pull/1994) by [1grzyb1](https://github.com/1grzyb1): VIM-2370 respect none reformat option when pasting
* [1992](https://github.com/JetBrains/ideavim/pull/1992) by [1grzyb1](https://github.com/1grzyb1): VIM-2074 Fix backspace in replace mode
* [1983](https://github.com/JetBrains/ideavim/pull/1983) by [1grzyb1](https://github.com/1grzyb1): VIM-1565 implement stopinsert command
* [1982](https://github.com/JetBrains/ideavim/pull/1982) by [1grzyb1](https://github.com/1grzyb1): VIM-4272 Don't update systemSelection during indent
* [1980](https://github.com/JetBrains/ideavim/pull/1980) by [1grzyb1](https://github.com/1grzyb1): VIM-4272 recover the register type when PRIMARY comes back stripped
* [1976](https://github.com/JetBrains/ideavim/pull/1976) by [1grzyb1](https://github.com/1grzyb1): VIM-4272 use published PRIMARY content when we own the selection
* [1973](https://github.com/JetBrains/ideavim/pull/1973) by [1grzyb1](https://github.com/1grzyb1): VIM-893 Allow to change key repeat in settings
* [1972](https://github.com/JetBrains/ideavim/pull/1972) by [1grzyb1](https://github.com/1grzyb1): VIM-2694 different current highlight from hlsearch
* [1970](https://github.com/JetBrains/ideavim/pull/1970) by [1grzyb1](https://github.com/1grzyb1): VIM-4275 implement modeless selection for the 'mouse' option
* [1963](https://github.com/JetBrains/ideavim/pull/1963) by [1grzyb1](https://github.com/1grzyb1): VIM-301 Add yank ring extension
* [1961](https://github.com/JetBrains/ideavim/pull/1961) by [1grzyb1](https://github.com/1grzyb1): Fix opening what's new in split mode
* [1958](https://github.com/JetBrains/ideavim/pull/1958) by [1grzyb1](https://github.com/1grzyb1): VIM-4304 command mode sethandler
* [1957](https://github.com/JetBrains/ideavim/pull/1957) by [1grzyb1](https://github.com/1grzyb1): VIM-4302 initlize vim editor for run in python console
* [1952](https://github.com/JetBrains/ideavim/pull/1952) by [1grzyb1](https://github.com/1grzyb1): VIM-2879 clear highlights after restart

## 2.45.0, 2026-07-28

### Features:
* [VIM-1850](https://youtrack.jetbrains.com/issue/VIM-1850) Added the [`'keymap'`](https://vimhelp.org/options.txt.html#%27keymap%27) option for typing non-English text without switching your system keyboard layout — `set keymap=russian-jcukenwin` (or any of the bundled keymaps such as `accents`, `greek`, or `dvorak`) loads a set of language mappings, and your own keymap files can be dropped into `~/.config/ideavim/keymap/`. The mappings apply to text typed in Insert and Replace mode only while [`'iminsert'`](https://vimhelp.org/options.txt.html#%27iminsert%27) is on (default off, local to the buffer); press [`CTRL-^`](https://vimhelp.org/insert.txt.html#i_CTRL-%5E) in Insert mode to toggle it. Also added the [`:loadkeymap`](https://vimhelp.org/mbyte.txt.html#%3Aloadkeymap) command and the language mapping commands [`:lmap`](https://vimhelp.org/map.txt.html#%3Almap), `:lnoremap`, `:lunmap`, and `:lmapclear`
* [VIM-2694](https://youtrack.jetbrains.com/issue/VIM-2694) Added [`CTRL-G`](https://vimhelp.org/cmdline.txt.html#c_CTRL-G) and [`CTRL-T`](https://vimhelp.org/cmdline.txt.html#c_CTRL-T) during incremental search — while typing a `/` or `?` pattern with `incsearch` enabled, `<C-G>` jumps to the next match and `<C-T>` to the previous one
* [VIM-3001](https://youtrack.jetbrains.com/issue/VIM-3001) Added built-in [`textobj-user`](https://github.com/kana/vim-textobj-user) extension — a framework for declaratively defining your own text objects from `~/.ideavimrc` with `textobj#user#plugin({name}, {specs})`, no plugin code required. Each object is described by a Vim `pattern` (or a `[head, tail]` delimiter pair) plus the keys that `select` it — e.g. map `ad`/`id` to select an ISO date such as `2013-03-16`. Supports `select-a`/`select-i`, `move-n`/`move-p`/`move-N`/`move-P` motions, `region-type` (charwise/linewise/blockwise), and remappable `<Plug>(textobj-…)` mappings; activate with `Plug 'kana/vim-textobj-user'`
* Added support for the `IDEA_VIM_CUSTOM_VIMRC` environment variable — set it to load your `.ideavimrc` from a custom path instead of the default locations
* [VIM-750](https://youtrack.jetbrains.com/issue/VIM-750) Added the forced motion modifiers [`v`](https://vimhelp.org/motion.txt.html#o_v), [`V`](https://vimhelp.org/motion.txt.html#o_V), and [`CTRL-V`](https://vimhelp.org/motion.txt.html#o_CTRL-V) between an operator and its motion — `v` forces charwise and toggles the motion's inclusive/exclusive nature (e.g. `dvw` includes the landing char, `dv$` leaves the last one), `V` forces linewise (e.g. `dVe` deletes the whole line), and `CTRL-V` forces blockwise (e.g. `d<C-V>j` deletes a vertical block)
* [VIM-1000](https://youtrack.jetbrains.com/issue/VIM-1000) Added Insert-mode [whole-line completion](https://vimhelp.org/insert.txt.html#i_CTRL-X_CTRL-L) — press `<C-X>` to start `CTRL-X` completion, then `<C-L>` to complete the current line from other matching lines in the buffer
* [VIM-986](https://youtrack.jetbrains.com/issue/VIM-986) Added Insert-mode [file name completion](https://vimhelp.org/insert.txt.html#i_CTRL-X_CTRL-F) — press `<C-X>` to start `CTRL-X` completion, then `<C-F>` to complete file paths from the file system
* [VIM-1341](https://youtrack.jetbrains.com/issue/VIM-1341) Added the [`gx`](https://vimhelp.org/pi_netrw.txt.html#netrw-gx) command — press `gx` in Normal mode to open the URL under the caret (e.g. `https://example.com`, or any `scheme://…` such as `ssh://`) with the OS default handler. The program can be overridden with the `g:netrw_browsex_viewer` variable
* [VIM-989](https://youtrack.jetbrains.com/issue/VIM-989) Added a file argument to [`:write`](https://vimhelp.org/editing.txt.html#:w) — `:w {file}` now saves the buffer to a new file (e.g. `:w ~/notes.txt`), a range writes only the selected lines (e.g. `:1,2w out.txt`), and `:w!` overwrites an existing file while `:w` reports an error rather than clobbering it. The path supports environment variables and `~` expansion
* [VIM-330](https://youtrack.jetbrains.com/issue/VIM-330) Added the spell-checking dictionary commands [`zg`](https://vimhelp.org/spell.txt.html#zg), [`zw`](https://vimhelp.org/spell.txt.html#zw), and [`z=`](https://vimhelp.org/spell.txt.html#z%3D) — `zg` marks the word under the caret as correctly spelled, `zw` removes it from the dictionary again, and `z=` shows a popup with suggested replacements for the misspelled word and applies the one you choose. Accepted words are stored in the IDE's own [spelling dictionary](https://www.jetbrains.com/help/idea/spellchecking.html)
* [VIM-3936](https://youtrack.jetbrains.com/issue/VIM-3936) Enabled Vim in the [Python console](https://www.jetbrains.com/help/pycharm/using-consoles.html) — Normal mode, motions, and `Esc` now work in the console input, while the console keeps handling `Enter` (execute), the `Up`/`Down` history keys, and horizontal arrow keys

### Fixes:
* [VIM-4281](https://youtrack.jetbrains.com/issue/VIM-4281) Fixed the `:` output panel and command line keeping their old text colors after the IDE theme or editor color scheme is switched while they are open — the displayed text now updates to match the new scheme
* [VIM-4265](https://youtrack.jetbrains.com/issue/VIM-4265) Fixed being left in Visual mode after a refactoring (e.g. rename) with `idearefactormode=keep` — the mode active before the action is now restored once the template's selection changes settle
* [VIM-4270](https://youtrack.jetbrains.com/issue/VIM-4270) Fixed a trailing `%` after an explicit range overriding it — running a command on a Visual selection with a `%` appended (e.g. `:'<,'>%d`) no longer expands to the whole file; the `%` is now ignored to match Vim
* [VIM-4273](https://youtrack.jetbrains.com/issue/VIM-4273) Fixed `:s///g` skipping matches after the first on tab-indented lines — e.g. `%s/Cinema/Other/g` now replaces every occurrence on a line that starts with tabs
* [VIM-2997](https://youtrack.jetbrains.com/issue/VIM-2997) Fixed a crash during method navigation (`[m`, `]m`) when an element in the file structure had no text range
* [VIM-315](https://youtrack.jetbrains.com/issue/VIM-315) Fixed the caret position when returning to Insert mode after a `<C-O>` single command — a delete that reaches the end of the line (e.g. `D`, `d$`, or `d3w`) now leaves the caret in the append position past the last character, while other commands (e.g. `db` at the end of a line) no longer push the caret to the end of the line
* [VIM-2649](https://youtrack.jetbrains.com/issue/VIM-2649) Fixed the caret not jumping to the selected match when accepting an incremental search with `Enter` after stepping through matches with `<C-G>`/`<C-T>`
* [VIM-4284](https://youtrack.jetbrains.com/issue/VIM-4284) Fixed vimscript parse errors being silently swallowed — errors are now shown to the user, and an error on the last line no longer causes the whole script to be rejected
* [VIM-4286](https://youtrack.jetbrains.com/issue/VIM-4286) Fixed search and substitute patterns with square brackets that don't form a [collection](https://vimhelp.org/pattern.txt.html#%2Fcollection) being rejected as invalid — an unmatched `[` is now a literal bracket (e.g. `/heap[`, `/[[[`, `/[a-z`) and a `]` right after `[` or `[^` is a literal member of the collection (e.g. `/[]]` matches a `]`, `/[^]]` matches anything but a `]`), matching Vim
* [VIM-4287](https://youtrack.jetbrains.com/issue/VIM-4287) Fixed [`dat`](https://vimhelp.org/motion.txt.html#v_at) leaving an empty indented line behind when the tag spans whole lines — deleting an indented `<b>…</b>` block now removes those lines completely and leaves the caret on the following tag. The same applies to other deletes that Vim turns linewise, such as `d}` on an indented paragraph, while text objects provided by extensions (e.g. `dam`, `die`, `d%`) stay characterwise as in Vim
* [VIM-4301](https://youtrack.jetbrains.com/issue/VIM-4301) Fixed the IDE's own undo (`Ctrl+Z`, when undo is handled by the IDE) not reverting a change made with `S` or `C` in Normal mode — repeated presses were spent restoring the caret and the text was never brought back
* [VIM-4283](https://youtrack.jetbrains.com/issue/VIM-4283) Fixed `dw` and similar edits doing nothing inside a Jupyter notebook cell — the text is now deleted instead of the command being silently ignored
* [VIM-4282](https://youtrack.jetbrains.com/issue/VIM-4282) Fixed the editor scrolling unexpectedly when the caret was below the visible area
* Fixed IdeaVim failing to load in split mode (the frontend/backend architecture also used by [remote development](https://www.jetbrains.com/help/idea/remote-development-overview.html)) — the new spell-checking commands declared a dependency on the IDE's spellchecker module, which the frontend does not provide

### Changes:
* [VIM-2178](https://youtrack.jetbrains.com/issue/VIM-2178) The `multiple-cursors` extension now maps its default shortcuts to match the original [vim-multiple-cursors](https://github.com/terryma/vim-multiple-cursors) plugin: `<C-n>`/`g<C-n>` add the next occurrence (whole word / any match), `<A-n>`/`g<A-n>` select all occurrences in the file, and `<C-x>`/`<C-p>` skip and remove selections. This is a breaking change from the previous `<A-n>`/`g<A-n>`/`<A-x>`/`<A-p>` mappings — set `let g:multi_cursor_use_default_mapping = 0` to disable the defaults and bind the `<Plug>` mappings yourself (for example, back to the old `<A-n>` based keys)

### Merged PRs:
* [1953](https://github.com/JetBrains/ideavim/pull/1953) by [1grzyb1](https://github.com/1grzyb1): Fix spllechecker in split mode and caret visual helper test
* [1949](https://github.com/JetBrains/ideavim/pull/1949) by [1grzyb1](https://github.com/1grzyb1): VIM-4301 fix native undo action
* [1946](https://github.com/JetBrains/ideavim/pull/1946) by [1grzyb1](https://github.com/1grzyb1): VIM-4287 Expand characterwise range to whole lines when promoted to linewise delete
* [1947](https://github.com/JetBrains/ideavim/pull/1947) by [1grzyb1](https://github.com/1grzyb1): VIM-330 Add missing spellchecker methods
* [1944](https://github.com/JetBrains/ideavim/pull/1944) by [1grzyb1](https://github.com/1grzyb1): Handle `<C-O>` single command deletion to end of line correctly
* [1943](https://github.com/JetBrains/ideavim/pull/1943) by [1grzyb1](https://github.com/1grzyb1): VIM-4286 Normalize square brackets in vim regex
* [1940](https://github.com/JetBrains/ideavim/pull/1940) by [1grzyb1](https://github.com/1grzyb1): VIM-2649 Move carret on enter after C-G/C-t
* [1939](https://github.com/JetBrains/ideavim/pull/1939) by [1grzyb1](https://github.com/1grzyb1): VIM-4284 Errors in vim scripts
* [1938](https://github.com/JetBrains/ideavim/pull/1938) by [1grzyb1](https://github.com/1grzyb1): VIM-3936 enable vim in python console
* [1932](https://github.com/JetBrains/ideavim/pull/1932) by [1grzyb1](https://github.com/1grzyb1): VIM-4282 Don't scroll if caret below visible area
* [1931](https://github.com/JetBrains/ideavim/pull/1931) by [1grzyb1](https://github.com/1grzyb1): VIM-4283 Fix dw in jupyter notebook cell
* [1929](https://github.com/JetBrains/ideavim/pull/1929) by [1grzyb1](https://github.com/1grzyb1): VIM-4281 update output panel theme on change
* [1928](https://github.com/JetBrains/ideavim/pull/1928) by [1grzyb1](https://github.com/1grzyb1): VIM-4279 fix till V motion
* [1925](https://github.com/JetBrains/ideavim/pull/1925) by [1grzyb1](https://github.com/1grzyb1): VIM-1850 Implement keymap option
* [1903](https://github.com/JetBrains/ideavim/pull/1903) by [AndDe-gourav](https://github.com/AndDe-gourav): fix Wrong 'motion last column action test' and 'D , d$ after i_Ctrl-o' behavior
* [1922](https://github.com/JetBrains/ideavim/pull/1922) by [1grzyb1](https://github.com/1grzyb1): VIM-2997 Handle null TextRange in PsiHelper
* [1911](https://github.com/JetBrains/ideavim/pull/1911) by [1grzyb1](https://github.com/1grzyb1): VIM-989 Implement write command with file argument
* [1913](https://github.com/JetBrains/ideavim/pull/1913) by [1grzyb1](https://github.com/1grzyb1): VIM-1341 Implement gx command
* [1912](https://github.com/JetBrains/ideavim/pull/1912) by [1grzyb1](https://github.com/1grzyb1): VIM-4273 recalculate next search offset after substitution
* [1908](https://github.com/JetBrains/ideavim/pull/1908) by [1grzyb1](https://github.com/1grzyb1): VIM-1000 <C-X> completion mode
* [1906](https://github.com/JetBrains/ideavim/pull/1906) by [1grzyb1](https://github.com/1grzyb1): VIM-750 Implement forced motion operators
* [1904](https://github.com/JetBrains/ideavim/pull/1904) by [1grzyb1](https://github.com/1grzyb1): VIM-3100 Implement textobj user plugin
* [1889](https://github.com/JetBrains/ideavim/pull/1889) by [ameertaweel](https://github.com/ameertaweel): Allow Setting Custom `.ideavimrc` Path
* [1890](https://github.com/JetBrains/ideavim/pull/1890) by [1grzyb1](https://github.com/1grzyb1): VIM-2694 Add C-G and C-T  action during incsearch
* [1894](https://github.com/JetBrains/ideavim/pull/1894) by [1grzyb1](https://github.com/1grzyb1): VIM-4270 Ignore % after initial range

## 2.41.0, 2026-07-01

### Features:
* [VIM-1346](https://youtrack.jetbrains.com/issue/VIM-1346) Implemented the [`U`](https://vimhelp.org/undo.txt.html#U) command — undo all latest changes on the most recently changed line; pressing `U` again redoes them
* [VIM-2116](https://youtrack.jetbrains.com/issue/VIM-2116) Added built-in [`indentwise`](https://github.com/jeetsukumaran/vim-indentwise) extension — motions that navigate by indentation level: `[-`/`]-` jump to the previous/next line of lesser indent, `[+`/`]+` to greater indent, `[=`/`]=` to equal indent, and `[%`/`]%` to the beginning/end of the current indent block; activate with `Plug 'jeetsukumaran/vim-indentwise'`
* [VIM-3004](https://youtrack.jetbrains.com/issue/VIM-3004) Added support for the `g:NERDTreeQuitOnOpen` variable in the NERDTree plugin — set `let g:NERDTreeQuitOnOpen = 1` to close the project tree after opening a file with `o`
* [VIM-2037](https://youtrack.jetbrains.com/issue/VIM-2037) Added the [`'mouse'`](https://vimhelp.org/options.txt.html#%27mouse%27) option (default `nvi`) — controls which modes a mouse click moves the caret in, with a flag per mode (`n` Normal, `v` Visual, `i` Insert, `c` Command-line), `a` to enable all of them, and `r` to dismiss the more-prompt/output panel on click

### Fixes:
* Fixed `u` (undo) inside a recorded macro not replaying — e.g. recording `dwu` (delete a word, then undo) and replaying it with `@a` now works correctly
* [VIM-4257](https://youtrack.jetbrains.com/issue/VIM-4257) Fixed autocmd commands for Normal-mode events (e.g. `BufWritePre`) running while still in Insert mode — IdeaVim now returns to Normal mode before executing them
* [VIM-4256](https://youtrack.jetbrains.com/issue/VIM-4256) Fixed an empty [`'guicursor'`](https://vimhelp.org/options.txt.html#%27guicursor%27) value — IdeaVim now falls back to the default IDE caret shape instead of breaking the caret

### Merged PRs:
* [1882](https://github.com/JetBrains/ideavim/pull/1882) by [1grzyb1](https://github.com/1grzyb1): VIM-4267 rename vim-indentwise to indentwise plugin
* [1881](https://github.com/JetBrains/ideavim/pull/1881) by [1grzyb1](https://github.com/1grzyb1): VIM-2037 Implement mouse option
* [1878](https://github.com/JetBrains/ideavim/pull/1878) by [1grzyb1](https://github.com/1grzyb1): VIM-4256 handle empty guicursor
* [1877](https://github.com/JetBrains/ideavim/pull/1877) by [1grzyb1](https://github.com/1grzyb1): VIM-1346 Implement undo all line command
* [1876](https://github.com/JetBrains/ideavim/pull/1876) by [1grzyb1](https://github.com/1grzyb1): VIM-3004 support NERDTreeQuitOnOpen option
* [1873](https://github.com/JetBrains/ideavim/pull/1873) by [1grzyb1](https://github.com/1grzyb1): VIM-2116 Implement indentwise plugin
* [1874](https://github.com/JetBrains/ideavim/pull/1874) by [1grzyb1](https://github.com/1grzyb1): VIM-4257 Ensure that autocmd runs in normal mode
* [1871](https://github.com/JetBrains/ideavim/pull/1871) by [citizenmatt](https://github.com/citizenmatt): Restore plugin compatibility for Argument.Type
* [1870](https://github.com/JetBrains/ideavim/pull/1870) by [1grzyb1](https://github.com/1grzyb1): Fix undo in macro replay

## 2.40.0, 2026-06-25

### Features:
* [VIM-2283](https://youtrack.jetbrains.com/issue/VIM-2283) Added support for the [`'langmap'`](https://vimhelp.org/options.txt.html#%27langmap%27) and [`'langremap'`](https://vimhelp.org/options.txt.html#%27langremap%27) options — enter Normal- and Visual-mode commands from a non-English keyboard layout (e.g. Greek or Dvorak) by mapping typed characters to plain ASCII, while text typed in Insert mode is left as-is

### Fixes:
* [VIM-315](https://youtrack.jetbrains.com/issue/VIM-315) Fixed the caret landing past the end of the line after `<C-O>` (run one Normal-mode command from Insert mode) at the end of a line — the following command (e.g. `db`) now operates from the correct position
* [VIM-4253](https://youtrack.jetbrains.com/issue/VIM-4253) Fixed text being inserted twice when leaving Insert mode with `<Esc>` (e.g. in Rider, where Escape is processed from multiple places at once)
* [VIM-4245](https://youtrack.jetbrains.com/issue/VIM-4245) Fixed cursor landing on a line break after an IDE action (e.g. `GenerateConstructor`), which left it in an invalid Normal-mode position and caused commands like `l` to move the cursor backwards
* [VIM-4245](https://youtrack.jetbrains.com/issue/VIM-4245) Fixed the cursor being placed one character past the end of the refactoring template box with `idearefactormode=keep` — it now rests on the last character inside the box
* [VIM-1082](https://youtrack.jetbrains.com/issue/VIM-1082) Fixed operators (`d`, `c`, `y`) over collapsed folds — a fold is now removed only when the motion actually covers the start of the folded region, so `dd` on a collapsed fold header deletes the whole region while `dl` mid-line on the header deletes only one character
* [VIM-4255](https://youtrack.jetbrains.com/issue/VIM-4255) Fixed a key being recorded twice in a macro when it is the prefix of a mapping that times out — e.g. with `map ys ...`, recording `yw` no longer produces `yyw`
* [VIM-4240](https://youtrack.jetbrains.com/issue/VIM-4240) Fixed filesystem changes made by a shell command (`:!`) not being visible — the virtual file system is now refreshed after the command finishes

### Merged PRs:
* [1861](https://github.com/JetBrains/ideavim/pull/1861) by [citizenmatt](https://github.com/citizenmatt): Add 'langmap' support
* [1809](https://github.com/JetBrains/ideavim/pull/1809) by [AndDe-gourav](https://github.com/AndDe-gourav): Fix vim 315 incorrect insert normal mode behavior
* [1853](https://github.com/JetBrains/ideavim/pull/1853) by [1grzyb1](https://github.com/1grzyb1): VIM-1082 adjust motion for fold regions

## 2.39.0, 2026-06-18

### Features:
* [VIM-1638](https://youtrack.jetbrains.com/issue/VIM-1638) Added window resize commands — `<C-W>+`/`<C-W>-` to increase/decrease height, `<C-W>>`/`<C-W><` to increase/decrease width, `<C-W>=` to equalize all windows, `:resize [±]n` and `:vertical resize [±]n`
* [VIM-1617](https://youtrack.jetbrains.com/issue/VIM-1617) Added built-in `youcompleteme` extension — `<Tab>` cycles through the code completion popup (`<S-Tab>` cycles backwards) while leaving normal tab behavior when no popup is open; activate with `set youcompleteme`
* [VIM-2431](https://youtrack.jetbrains.com/issue/VIM-2431) Count prefix now repeats `<Action>` mappings the specified number of times — e.g., `5gj` with `map gj :action EditorCloneCaretBelow<CR>` runs the action 5 times
* [VIM-1025](https://youtrack.jetbrains.com/issue/VIM-1025) Added an `IdeaVim: Edit Control Characters` action — opens a dedicated editor to view and edit registers/macros that contain control characters (shown in caret notation, e.g. `^M`, `^[`), making it possible to edit macros that include keys the IDE normally can't display
* `abolish` extension now respects `g:abolish_no_mappings` — `let g:abolish_no_mappings = 1` suppresses the default `cr<x>` key mappings while keeping the `<Plug>` mappings available for manual binding
* Implemented the [`g<` command](https://vimhelp.org/message.txt.html#g%3C) to redisplay the last page of output
* Added support for the [`'cmdheight'`](https://vimhelp.org/options.txt.html#%27cmdheight%27) option — messages up to this many lines are shown in the single-line message area, larger output uses the more-prompt pager
* Added the [`'messagesopt'`](https://vimhelp.org/options.txt.html#%27messagesopt%27) option with a `wait` value — single-line messages are now automatically hidden after a timeout (default 10 seconds; `wait:0` keeps them visible)
* Added [modeless selection](https://vimhelp.org/gui.txt.html#modeless-selection) in the output panel and command line — select text with the mouse and copy it with [`<C-Y>`](https://vimhelp.org/cmdline.txt.html#c_CTRL-Y)
* [VIM-2544](https://youtrack.jetbrains.com/issue/VIM-2544) Added [search count display](https://vimhelp.org/pattern.txt.html#search-count) — after a `/`, `?`, `n`, `N`, `*`, or `#` search, the current match index and total are shown (e.g. `[2/4]`), along with the [`'maxsearchcount'`](https://vimhelp.org/options.txt.html#%27maxsearchcount%27) option that caps the counted total (default 999), showing `>` when exceeded (e.g. `[2/>3]`)
* [VIM-1960](https://youtrack.jetbrains.com/issue/VIM-1960) Added built-in [`targets.vim`](https://github.com/wellle/targets.vim) extension — adds seeking text objects for pairs (`( ) { } [ ] < >`, plus `b` for any block), quotes (`'`, `"`, backtick, plus `q` for any quote), separators (`, . ; : + - = ~ _ * # / | \ & $`), arguments (`a`) and tags (`t`), with `i`/`a`/`I`/`A` modifiers and `n`/`l` next/last qualifiers (e.g. `cin)` changes inside the next parentheses, `da,` deletes a list item with its separator); activate with `Plug 'wellle/targets.vim'`
* [VIM-2883](https://youtrack.jetbrains.com/issue/VIM-2883) Added the [`'inccommand'`](https://vimhelp.org/options.txt.html#%27inccommand%27) option for a live preview of the `:substitute` command — with `inccommand=nosplit` the replacement is previewed in the buffer as you type the command (and reverted if you cancel with `<Esc>`); with `inccommand=split` a preview window additionally lists each affected line
* [VIM-3049](https://youtrack.jetbrains.com/issue/VIM-3049) Added Vim's insert-mode completion keys for the IDE popup — `<C-Y>` accepts the selected completion item and `<C-E>` closes the popup

### Fixes:
* [VIM-1662](https://youtrack.jetbrains.com/issue/VIM-1662) Fixed the `NewScratchFile` action not working when invoked through IdeaVim (e.g. mapped with `<Action>(NewScratchFile)`) — it previously stayed disabled under IdeaVim's action context
* [VIM-741](https://youtrack.jetbrains.com/issue/VIM-741) Fixed `<Tab>` always being captured by Vim — it is no longer a Vim-only editor key, so `sethandler <Tab> a:ide` can release it to the IDE
* [VIM-3459](https://youtrack.jetbrains.com/issue/VIM-3459) Fixed `*` search highlighting not respecting case sensitivity — with `smartcase` enabled, `*` on a capitalized word now highlights only exact-case matches
* [VIM-3301](https://youtrack.jetbrains.com/issue/VIM-3301) Fixed cursor being hidden behind sticky panels (e.g., sticky class headers) when `scrolloff=0`
* [VIM-2501](https://youtrack.jetbrains.com/issue/VIM-2501) Fixed vertical centering (`zz`, `zt`, `zb`) when block inlay hints are present
* [VIM-2529](https://youtrack.jetbrains.com/issue/VIM-2529) Fixed double scroll when finishing incremental search
* [VIM-4250](https://youtrack.jetbrains.com/issue/VIM-4250) Fixed cursor column drifting when moving up/down (`j`/`k`) between lines that differ by one column — the desired column is now preserved
* [VIM-4249](https://youtrack.jetbrains.com/issue/VIM-4249) Fixed `c` (change) being delayed in Visual mode when the `abolish` extension is enabled — abolish no longer registers default Visual-mode coercion mappings that made `c` an ambiguous prefix
* Fixed `:map {prefix}` incorrectly listing non-matching mappings — it now reports `No mapping found` when no mapping matches the given prefix
* [VIM-4230](https://youtrack.jetbrains.com/issue/VIM-4230) Fixed the single-line message area staying on screen with a stale message — it is now dismissed on redraw (`<C-L>`), scrolling, mode change, `<Esc>`, or after a timeout
* [VIM-4240](https://youtrack.jetbrains.com/issue/VIM-4240) Fixed empty or blank output showing a persistent empty output panel
* Fixed `'nomore'` scrolling — output now correctly scrolls to the end when the more-prompt pager is disabled
* Fixed mode after a mouse selection made while in Insert mode — deselecting now returns to Insert mode instead of Normal mode

### Changes:
* The more-prompt pager now supports scrolling back as well as forward (with the keyboard and mouse wheel), matching Vim's keys
* External commands (e.g. `:!echo`) now always show the hit-enter prompt and include the typed command, matching Vim
* Typing `:` while output is showing now starts a new command line, like Vim
* Long output (such as `:map` listings) now wraps at the character boundary rather than at word breaks

### Merged PRs:
* [1847](https://github.com/JetBrains/ideavim/pull/1847) by [1grzyb1](https://github.com/1grzyb1): Vim-3049 Command for closing completion
* [1845](https://github.com/JetBrains/ideavim/pull/1845) by [1grzyb1](https://github.com/1grzyb1): VIM-2883 Implement inccommand for dynamic replace
* [1843](https://github.com/JetBrains/ideavim/pull/1843) by [1grzyb1](https://github.com/1grzyb1): VIM-1960 Implement targets plugin
* [1840](https://github.com/JetBrains/ideavim/pull/1840) by [1grzyb1](https://github.com/1grzyb1): VIM-1662 handle NewScratchFile action
* [1839](https://github.com/JetBrains/ideavim/pull/1839) by [1grzyb1](https://github.com/1grzyb1): VIM-741 Remove tab from vim only keys
* [1836](https://github.com/JetBrains/ideavim/pull/1836) by [1grzyb1](https://github.com/1grzyb1): VIM-2544 Implement search match count
* [1826](https://github.com/JetBrains/ideavim/pull/1826) by [citizenmatt](https://github.com/citizenmatt): Update handling of output panel
* [1830](https://github.com/JetBrains/ideavim/pull/1830) by [1grzyb1](https://github.com/1grzyb1): VIM-4250 preserve cursor pistion with one column diff
* [1827](https://github.com/JetBrains/ideavim/pull/1827) by [1grzyb1](https://github.com/1grzyb1): VIM-4249 Remove visual mapping for abolish plugin
* [1825](https://github.com/JetBrains/ideavim/pull/1825) by [1grzyb1](https://github.com/1grzyb1): VIM-1025 Add control chars editor
* [1823](https://github.com/JetBrains/ideavim/pull/1823) by [citizenmatt](https://github.com/citizenmatt): Fix output of maps when prefix match fails
* [1822](https://github.com/JetBrains/ideavim/pull/1822) by [1grzyb1](https://github.com/1grzyb1): VIM-1617 YouCompleteMe plugin support
* [1821](https://github.com/JetBrains/ideavim/pull/1821) by [1grzyb1](https://github.com/1grzyb1): VIM-2431 use count to repeat mapped action
* [1820](https://github.com/JetBrains/ideavim/pull/1820) by [1grzyb1](https://github.com/1grzyb1): VIM-3301 adjust cursor offset by sticky panel height
* [1819](https://github.com/JetBrains/ideavim/pull/1819) by [1grzyb1](https://github.com/1grzyb1): VIM-2501 take non line heights during scroll adjusting
* [1818](https://github.com/JetBrains/ideavim/pull/1818) by [1grzyb1](https://github.com/1grzyb1): VIM-2529 Don' scroll after incremental search finish
* [1815](https://github.com/JetBrains/ideavim/pull/1815) by [1grzyb1](https://github.com/1grzyb1): VIM-1638 Add commands to resize windows

## 2.37.0, 2026-06-02

### Features:
* [VIM-2078](https://youtrack.jetbrains.com/issue/VIM-2078) Added abbreviations support — `:iabbrev lhs rhs` (insert mode), `:cabbrev lhs rhs` (command line), `:abbreviate lhs rhs` (both); supports `<expr>` for expression-based expansion, `-buffer` scope, `:unabbreviate`, and `:abclear`
* [VIM-1984](https://youtrack.jetbrains.com/issue/VIM-1984) Added built-in `CamelCaseMotion` extension — sub-word motions `<leader>w`, `<leader>b`, `<leader>e`, `<leader>ge` and text objects `i<leader>w`, `i<leader>b`, `i<leader>e`, `i<leader>ge` through CamelCase and snake_case word boundaries; activate with `Plug 'bkad/CamelCaseMotion'` and `let g:camelcasemotion_key = '<leader>'`

### Fixes:
* [VIM-4245](https://youtrack.jetbrains.com/issue/VIM-4245) Fixed block-visual operations freezing the editor in split mode
* [VIM-4238](https://youtrack.jetbrains.com/issue/VIM-4238) Fixed macro execution applying keystrokes to wrong editor when the search window changes the focused editor during macro replay

### Merged PRs:
* [1813](https://github.com/JetBrains/ideavim/pull/1813) by [1grzyb1](https://github.com/1grzyb1): VIM-1984 Implement CamelCaseMotion plugin
* [1811](https://github.com/JetBrains/ideavim/pull/1811) by [1grzyb1](https://github.com/1grzyb1): Fix(VIM-4245): Batch caret events in block-visual to unfreeze split mode
* [1810](https://github.com/JetBrains/ideavim/pull/1810) by [1grzyb1](https://github.com/1grzyb1): VIM-2078 support abbreviations in ideavim
* [1804](https://github.com/JetBrains/ideavim/pull/1804) by [1grzyb1](https://github.com/1grzyb1): VIM-4238 Track current editor in macro

## 2.36.0, 2026-05-22

### Features:
* [VIM-480](https://youtrack.jetbrains.com/issue/VIM-480) Added built-in `functextobj` extension — text objects for method/function definitions: `am` (a method), `aM` (a Method including JavaDoc/annotations), `im` (inner method body); activate with `set functextobj`
* [VIM-480](https://youtrack.jetbrains.com/issue/VIM-480) Added built-in `classtextobj` extension — text object `ac` selects the entire class definition; activate with `set classtextobj`
* New VimScript functions: `maparg()`, `mapcheck()`, `maplist()`, `hasmapto()`, `mapset()`
* New VimScript functions: `digraph_get()`, `digraph_getlist()`, `digraph_set()`, `digraph_setlist()` — query and modify digraph mappings programmatically
* [VIM-833](https://youtrack.jetbrains.com/issue/VIM-833) Added `q:`, `q/`, and `q?` commands — open command/search history window for editing and re-executing previous commands
* New VimScript history functions: `histadd()`, `histget()`, `histnr()`, `histdel()` — query and modify command/search/expression history programmatically
* [VIM-1326](https://youtrack.jetbrains.com/issue/VIM-1326) Added built-in `abolish` extension — `cr<x>` coercions to recase words (`crs` snake_case, `crm`/`crp` MixedCase/PascalCase, `crc` camelCase, `cru`/`crU` UPPER_SNAKE, `cr-`/`crk` kebab-case, `cr.` dot.case, `cr<Space>` space case, `crt` Title Case); `:Subvert`/`:S` for case-aware substitution with brace alternatives (`{a,b,c}`); `:Abolish` for case-aware insert-mode abbreviations with `-buffer`/`-cmdline`/`-delete`/`-search`/`-substitute` subcommands; activate with `Plug 'tpope/vim-abolish'`

### Fixes:
* [VIM-4245](https://youtrack.jetbrains.com/issue/VIM-4245) Fixed undo grouping for repeated insert, block insert, and dot-repeat in split mode — a single `u` now reverts one Vim command instead of stepping through intermediate backend edits
* [VIM-4235](https://youtrack.jetbrains.com/issue/VIM-4235) Fixed `:w` in Rider/split mode not triggering IDE Actions on Save, such as Reformat Code on Save
* [VIM-4225](https://youtrack.jetbrains.com/issue/VIM-4225) Fixed vim-sneak op-pending mode mappings — now uses `z`/`Z` instead of `s`/`S` to match actual vim-sneak behavior and maintain compatibility with vim-surround
* [VIM-4104](https://youtrack.jetbrains.com/issue/VIM-4104) Fixed `<Tab>` now moves to next component in single-line editors and embedded dialogs when not explicitly mapped
* [VIM-768](https://youtrack.jetbrains.com/issue/VIM-768) Fixed `<C-U>` in insert mode not preserving indentation — e.g., `A<C-U>` now correctly deletes only text typed since entering insert mode, keeping existing indentation
* Fixed command/search history not being restored after IDE restart
* Fixed empty command line being saved to command history
* Fixed `histget()` with omitted index — now returns the last history entry per Vim spec
* Fixed compatibility for external plugins using `MappingMode.NXO` mapping mode constant

### Merged PRs:
* [1801](https://github.com/JetBrains/ideavim/pull/1801) by [1grzyb1](https://github.com/1grzyb1): VIM-4245 Fix repeat-insert undo grouping so one `u` reverts one logical change
* [1800](https://github.com/JetBrains/ideavim/pull/1800) by [1grzyb1](https://github.com/1grzyb1): VIM-4235 use native saveFile action in :w
* [1799](https://github.com/JetBrains/ideavim/pull/1799) by [1grzyb1](https://github.com/1grzyb1): VIM-4245 group repeatInsert and insertPreviousInsert into single undo
* [1790](https://github.com/JetBrains/ideavim/pull/1790) by [1grzyb1](https://github.com/1grzyb1): Add Abolish plugin
* [1788](https://github.com/JetBrains/ideavim/pull/1788) by [citizenmatt](https://github.com/citizenmatt): Restore compatibility for external plugins
* [1787](https://github.com/JetBrains/ideavim/pull/1787) by [1grzyb1](https://github.com/1grzyb1): VIM-833 implement command history actions
* [1781](https://github.com/JetBrains/ideavim/pull/1781) by [AndDe-gourav](https://github.com/AndDe-gourav): Fix Incorrect behavior of C-u in insert mode (VIM-768)
* [1775](https://github.com/JetBrains/ideavim/pull/1775) by [citizenmatt](https://github.com/citizenmatt): Add history functions
* [1772](https://github.com/JetBrains/ideavim/pull/1772) by [1grzyb1](https://github.com/1grzyb1): VIM-480 add support for a method and a class vim object
* [1749](https://github.com/JetBrains/ideavim/pull/1749) by [citizenmatt](https://github.com/citizenmatt): Add digraph Vim functions
* [1746](https://github.com/JetBrains/ideavim/pull/1746) by [citizenmatt](https://github.com/citizenmatt): Add mapping functions

## 2.35.0, 2026-05-14

### Features:
* [VIM-519](https://youtrack.jetbrains.com/issue/VIM-519) Added `g;` and `g,` commands - navigate the change list to jump to previous (`g;`) or next (`g,`) edit location
* [VIM-258](https://youtrack.jetbrains.com/issue/VIM-258) Added command name completion in ex commands - press `<Tab>` to cycle through matching command names (e.g., `:e<Tab>` shows `:edit`, `:earlier`, etc.)
* [VIM-3975](https://youtrack.jetbrains.com/issue/VIM-3975) Added `mode()` VimScript function - returns the current editing mode (e.g., `'n'` for normal, `'i'` for insert, `'v'` for visual, `'R'` for replace)

### Fixes:
* [VIM-4217](https://youtrack.jetbrains.com/issue/VIM-4217) Fixed mode widget popup customization settings (colors, theme) not being persisted between IDE restarts
* [VIM-4226](https://youtrack.jetbrains.com/issue/VIM-4226) Fixed race condition crash when the editor is disposed while the ex panel is open
* [VIM-4224](https://youtrack.jetbrains.com/issue/VIM-4224) Fixed `:s` `e` flag now properly suppresses "Pattern not found" errors - e.g., `%s/\s\+$//e` no longer errors when there is no trailing whitespace
* [VIM-4196](https://youtrack.jetbrains.com/issue/VIM-4196) Fixed NERDTree file selection not being restored after pressing `<Esc>` to cancel a `/` speed search
* [VIM-4229](https://youtrack.jetbrains.com/issue/VIM-4229) Fixed `:edit` command failing to open files when the filename has trailing whitespace
* [VIM-4223](https://youtrack.jetbrains.com/issue/VIM-4223) Fixed `:hi` abbreviation incorrectly running `:hide` (closing editor) instead of `:highlight`
* [VIM-4184](https://youtrack.jetbrains.com/issue/VIM-4184) Fixed PRIMARY clipboard (middle-click paste) on Wayland — now updates correctly during visual selection and no longer causes IDE flickering
* [VIM-4231](https://youtrack.jetbrains.com/issue/VIM-4231) Fixed pasting from clipboard in visual selection
* [VIM-4233](https://youtrack.jetbrains.com/issue/VIM-4233) Fixed race condition when typing `/` twice quickly causing focus issues in the ex entry panel
* Fixed IdeaVim entering broken state when a VimScript extension plugin fails to initialize

### Merged PRs:
* [1784](https://github.com/JetBrains/ideavim/pull/1784) by [1grzyb1](https://github.com/1grzyb1): VIM-4184 remove wl-copy from primary writers
* [1776](https://github.com/JetBrains/ideavim/pull/1776) by [1grzyb1](https://github.com/1grzyb1): Fix(VIM-4231): pasting from clipboard in visual selection
* [1774](https://github.com/JetBrains/ideavim/pull/1774) by [1grzyb1](https://github.com/1grzyb1): Fix(VIM-4233): focus ex entry panel race condition
* [1771](https://github.com/JetBrains/ideavim/pull/1771) by [1grzyb1](https://github.com/1grzyb1): VIM-4229 Remove trailing spaces in edit command
* [1770](https://github.com/JetBrains/ideavim/pull/1770) by [1grzyb1](https://github.com/1grzyb1): VIM-4223 proper hide command abbreviation
* [1761](https://github.com/JetBrains/ideavim/pull/1761) by [1grzyb1](https://github.com/1grzyb1): VIM-4217 Persist widget state
* [1753](https://github.com/JetBrains/ideavim/pull/1753) by [1grzyb1](https://github.com/1grzyb1): Fix(VIM-4184): mirror PRIMARY on Wayland via xclip/wl-copy
* [1747](https://github.com/JetBrains/ideavim/pull/1747) by [1grzyb1](https://github.com/1grzyb1): feat(VIM-519): cycle through recent edits with g; and g,
* [1745](https://github.com/JetBrains/ideavim/pull/1745) by [1grzyb1](https://github.com/1grzyb1): feat(VIM-258): tab command completion
* [1744](https://github.com/JetBrains/ideavim/pull/1744) by [1grzyb1](https://github.com/1grzyb1): fix(VIM-4226): check if editor is disposed on focus
* [1741](https://github.com/JetBrains/ideavim/pull/1741) by [1grzyb1](https://github.com/1grzyb1): fix(VIM-4224): respect e flag in search patterns
* [1740](https://github.com/JetBrains/ideavim/pull/1740) by [1grzyb1](https://github.com/1grzyb1): feat(VIM-3975): support vim mode() function
* [1739](https://github.com/JetBrains/ideavim/pull/1739) by [1grzyb1](https://github.com/1grzyb1): fix(VIM-4196): restore file selection after esc in nerdtree
* [1738](https://github.com/JetBrains/ideavim/pull/1738) by [1grzyb1](https://github.com/1grzyb1): fix(VIM-4211): commit window work with conectional commits plugin

## 2.34.0, 2026-05-04

### Changes:
* No functional changes from 2.33.0; published as a re-release of the same commit.

## 2.33.0, 2026-04-29

### Features:
* [VIM-1693](https://youtrack.jetbrains.com/issue/VIM-1693) Added `:autocmd` command - run Ex commands on editor events such as `BufRead`, `BufWrite`, `BufEnter`, `BufLeave`, `InsertEnter`, `InsertLeave`, `WinEnter`, `WinLeave`, `FocusGained`, `FocusLost`, and `FileType`; supports `augroup` and file pattern matching (e.g., `autocmd BufWritePre *.py echo "saving python"`)

### Fixes:
* [VIM-4197](https://youtrack.jetbrains.com/issue/VIM-4197) Fixed Vim features (e.g., `f`, `w`, text objects) not working in Java files decompiled from Kotlin class files
* [VIM-4112](https://youtrack.jetbrains.com/issue/VIM-4112) Fixed undo after block-visual edit (`<C-V>...x`, `<C-V>...c`, `<C-V>...I`) leaving stray carets in normal mode
* [VIM-4195](https://youtrack.jetbrains.com/issue/VIM-4195) Fixed settings not being saved in remote development (split) mode
* [VIM-4180](https://youtrack.jetbrains.com/issue/VIM-4180) Fixed ReplaceWithRegister plugin's default `gr`/`grr` mappings overriding user-defined key mappings
* [VIM-4202](https://youtrack.jetbrains.com/issue/VIM-4202) Fixed `<S-Tab>` being intercepted by IdeaVim - users can now remap `<S-Tab>` to other IntelliJ actions
* [VIM-4202](https://youtrack.jetbrains.com/issue/VIM-4202) Fixed `gcc`/`gc{motion}` commentary leaving editor in incorrect mode in Rider/CLion split mode
* [VIM-4202](https://youtrack.jetbrains.com/issue/VIM-4202) Fixed `gcc`/`gc{motion}` commentary not adding space after `//` prefix in C/C++/C# files in Rider/CLion split mode
* [VIM-4115](https://youtrack.jetbrains.com/issue/VIM-4115) Fixed NullPointerException in `CommandKeyConsumer` when pressing Esc after disabling and re-enabling IdeaVim with an open command line
* [VIM-4209](https://youtrack.jetbrains.com/issue/VIM-4209) Fixed `<Esc>` not exiting insert mode in Rider/CLion when a `<C-Space>` completion popup intercepts the key before IdeaVim
* [VIM-4211](https://youtrack.jetbrains.com/issue/VIM-4211) Fixed IdeaVim not working in the Git commit window
* [VIM-4211](https://youtrack.jetbrains.com/issue/VIM-4211) Fixed IdeaVim not working in Git commit window when the Conventional Commits plugin is installed
* [VIM-4219](https://youtrack.jetbrains.com/issue/VIM-4219) Fixed NullPointerException when IdeaVim is being disabled/unloaded
* [VIM-4221](https://youtrack.jetbrains.com/issue/VIM-4221) Fixed error sound being played on each keypress when `incsearch` is enabled and the typed pattern is an invalid regex
* Fixed `<Esc>` not properly exiting insert mode in Rider/CLion when canceling a completion lookup
* Fixed `IndexOutOfBoundsException` when using `:command` with `-nargs` option but without a command name
* Fixed spurious beep when pressing `<Esc>` to cancel register selection in normal mode (after pressing `"`)
* Fixed NERDTree navigation (`j`/`k`/`G`/`gg`/`p`/`<C-J>`/`<C-K>`) poor performance in split mode - navigation now uses Swing actions directly instead of going through backend RPC
* Fixed NERDTree `gs`/`gi` preview split commands to keep focus on the tree

### Merged PRs:
* [1730](https://github.com/JetBrains/ideavim/pull/1730) by [1grzyb1](https://github.com/1grzyb1): FIX(VIM-4221) Don't make angry sounds on search
* [1728](https://github.com/JetBrains/ideavim/pull/1728) by [1grzyb1](https://github.com/1grzyb1): VIM-4202 Add space after c langauges comments
* [1727](https://github.com/JetBrains/ideavim/pull/1727) by [1grzyb1](https://github.com/1grzyb1): FIX(VIM-4219) check for in VimPLugin is not null
* [1720](https://github.com/JetBrains/ideavim/pull/1720) by [1grzyb1](https://github.com/1grzyb1): fix: make ideavim work in commit window
* [1717](https://github.com/JetBrains/ideavim/pull/1717) by [1grzyb1](https://github.com/1grzyb1): Fix(VIM-4209): handle esc in rider before popup
* [1704](https://github.com/JetBrains/ideavim/pull/1704) by [1grzyb1](https://github.com/1grzyb1): VIM-4202 Don't intercept all <S-Tab>
* [1703](https://github.com/JetBrains/ideavim/pull/1703) by [1grzyb1](https://github.com/1grzyb1): VIM-4202 Fix state after commentary action
* [1700](https://github.com/JetBrains/ideavim/pull/1700) by [1grzyb1](https://github.com/1grzyb1): VIM-4139 Compute nesting depth for fold regions
* [1699](https://github.com/JetBrains/ideavim/pull/1699) by [1grzyb1](https://github.com/1grzyb1): VIM-4112 collapse restored carets after undo of block-visual edit
* [1696](https://github.com/JetBrains/ideavim/pull/1696) by [citizenmatt](https://github.com/citizenmatt): VIM-4197 Fix missing Vim features in Java files decompiled from Kotlin class files
* [1695](https://github.com/JetBrains/ideavim/pull/1695) by [1grzyb1](https://github.com/1grzyb1): VIM-1693 Implement autocmd
* [1690](https://github.com/JetBrains/ideavim/pull/1690) by [1grzyb1](https://github.com/1grzyb1): Make nerdtree work without calling backend actions

## 2.32.0, 2026-04-16

Includes changes that originally shipped in 2.31.0 (which was unlisted) and the 2.31.1, 2.32.1 patch releases.

### Features:
* [VIM-1158](https://youtrack.jetbrains.com/issue/VIM-1158) Added `gw` command - reformat code like `gq` but preserving the cursor position
* [VIM-268](https://youtrack.jetbrains.com/issue/VIM-268) Added file name completion in ex commands - press `<Tab>`/`<S-Tab>` to cycle through file matches in `:edit`, `:split`, `:vsplit`, `:write`, `:read`, `:source`, and `:find` commands; use arrow keys to navigate the completion panel

### Fixes:
* [VIM-4176](https://youtrack.jetbrains.com/issue/VIM-4176) Fixed race condition in single-line output panel that could cause `*` search wrapping to behave unreliably
* [VIM-4175](https://youtrack.jetbrains.com/issue/VIM-4175) Fixed search "not found" showing previous "Hit ENTER" text alongside the error - panel is now cleared before displaying errors like "E486: Pattern not found"
* [VIM-4135](https://youtrack.jetbrains.com/issue/VIM-4135) Fixed IdeaVim not loading in Rider
* [VIM-4134](https://youtrack.jetbrains.com/issue/VIM-4134) Fixed undo in commentary - `gcc`/`gc{motion}` changes are now properly grouped as a single undo step
* [VIM-4134](https://youtrack.jetbrains.com/issue/VIM-4134) Fixed `=` (format/auto-indent) action in split mode
* [VIM-4134](https://youtrack.jetbrains.com/issue/VIM-4134) Fixed global marks causing errors when used inside write actions (e.g., during document modifications)
* [VIM-4172](https://youtrack.jetbrains.com/issue/VIM-4172) IdeaVim is now disabled in Python Console to prevent key interference
* [VIM-4113](https://youtrack.jetbrains.com/issue/VIM-4113) Fixed Visual mode commands (e.g., `:'<,'>sort`) failing when run off the Event Dispatch Thread
* [VIM-4016](https://youtrack.jetbrains.com/issue/VIM-4016) Fixed `:edit` command when project has no source roots
* [VIM-3727](https://youtrack.jetbrains.com/issue/VIM-3727) Fixed Enter and arrow keys not working in Python Console in split mode
* [VIM-3473](https://youtrack.jetbrains.com/issue/VIM-3473) Fixed "Reload .ideavimrc" action in remote development (split) mode - no longer causes File Cache Conflict dialogs
* [VIM-2821](https://youtrack.jetbrains.com/issue/VIM-2821) Fixed undo grouping when repeating text insertion with `.` in remote development (split mode)
* [VIM-1705](https://youtrack.jetbrains.com/issue/VIM-1705) Fixed window-switching commands (e.g., `<C-w>h`) during macro playback
* Fixed `pumvisible()` function returning incorrect result (was inverted)
* Fixed `<Esc>` not exiting insert mode after `<C-Space>` completion in Rider
* Fixed compatibility issues with external plugins (e.g., IdeaVim-EasyMotion, multicursor)
* Fixed recursive key mappings (e.g., `map b wbb`) causing an apparent infinite loop - `maxmapdepth` limit now properly terminates the entire mapping chain
* Fixed visual marks (`<` and `>`) position tracking after text deletion - `gv` now re-selects correctly
* Fixed `IndexOutOfBoundsException` when using text objects like `a)` at end of file
* Fixed `\/`, `\?`, and `\&` in Ex command ranges now correctly report E35/E33 errors when no previous search or substitute pattern exists, instead of crashing

### Merged PRs:
* [1688](https://github.com/JetBrains/ideavim/pull/1688) by [1grzyb1](https://github.com/1grzyb1): VIM-4172 Disable ideavim in Python Console
* [1687](https://github.com/JetBrains/ideavim/pull/1687) by [1grzyb1](https://github.com/1grzyb1): Restore old VimPLugin method signatures
* [1685](https://github.com/JetBrains/ideavim/pull/1685) by [1grzyb1](https://github.com/1grzyb1): VIM-3727 Fix Python console Enter and arrow keys in split mode
* [1682](https://github.com/JetBrains/ideavim/pull/1682) by [1grzyb1](https://github.com/1grzyb1): VIM-268 Complete file names in edit command
* [1665](https://github.com/JetBrains/ideavim/pull/1665) by [1grzyb1](https://github.com/1grzyb1): Fix visual selection commands failing off-EDT due to nested write-in-read action
* [1632](https://github.com/JetBrains/ideavim/pull/1632) by [chylex](https://github.com/chylex): Fix pumvisible returning opposite result
* [1615](https://github.com/JetBrains/ideavim/pull/1615) by [1grzyb1](https://github.com/1grzyb1): Fix IndexOutOfBoundsException in findBlock when caret is at end of file
* [1613](https://github.com/JetBrains/ideavim/pull/1613) by [1grzyb1](https://github.com/1grzyb1): VIM-3473 Sync ideavim in remdev
* [1608](https://github.com/JetBrains/ideavim/pull/1608) by [1grzyb1](https://github.com/1grzyb1): VIM-4134 format using = action in split mode
* [1585](https://github.com/JetBrains/ideavim/pull/1585) by [1grzyb1](https://github.com/1grzyb1): Break in case of maximum recursion depth
* [1548](https://github.com/JetBrains/ideavim/pull/1548) by [1grzyb1](https://github.com/1grzyb1): VIM-1158 Add `gw` to reformat code with preserving the cursor position

## 2.30.0, 2026-02-24

### Features:
* [VIM-1595](https://youtrack.jetbrains.com/issue/VIM-1595) Added support for `:read` command - insert file content below current line (e.g., `:read file.txt`, `0read file.txt`)
* [VIM-1595](https://youtrack.jetbrains.com/issue/VIM-1595) Added support for `:read!` command - insert shell command output below current line (e.g., `:read! echo "hello"`)

## 2.29.0, 2026-02-04

### Features:
* [VIM-566](https://youtrack.jetbrains.com/issue/VIM-566) Added support for `zA` command - toggle folds recursively
* [VIM-566](https://youtrack.jetbrains.com/issue/VIM-566) Added support for `zr` command - increase fold level to show more folds
* [VIM-566](https://youtrack.jetbrains.com/issue/VIM-566) Added support for `zm` command - decrease fold level to hide more folds
* [VIM-566](https://youtrack.jetbrains.com/issue/VIM-566) Added support for `zf` command - create fold from selection or motion
* [VIM-566](https://youtrack.jetbrains.com/issue/VIM-566) Added support for `:set foldlevel` option - control fold visibility level
* New VimScript functions: `add()`, `call()`, `extend()`, `extendnew()`, `filter()`, `flatten()`, `flattennew()`, `foreach()`, `has_key()`, `indexof()`, `insert()`, `items()`, `keys()`, `map()`, `mapnew()`, `reduce()`, `remove()`, `slice()`, `sort()`, `uniq()`, `values()`

### Fixes:
* [VIM-4105](https://youtrack.jetbrains.com/issue/VIM-4105) Fixed `a"` `a'` `a\`` text objects to include surrounding whitespace per Vim spec
* [VIM-4097](https://youtrack.jetbrains.com/issue/VIM-4097) Fixed `<A-n>` (NextOccurrence) with text containing backslashes - e.g., selecting `\IntegerField` now works correctly
* [VIM-4094](https://youtrack.jetbrains.com/issue/VIM-4094) Fixed UninitializedPropertyAccessException when loading history
* Fixed `<Esc>` in search bar no longer inserts `^[` literal text when search is not found - panel is now properly closed
* Fixed comparison of String and Number in VimScript expressions
* Fixed high CPU usage while showing command line

### Merged PRs:
* [1442](https://github.com/JetBrains/ideavim/pull/1442) by [Matt Ellis](https://github.com/citizenmatt): Fix high CPU usage while showing command line
* [1414](https://github.com/JetBrains/ideavim/pull/1414) by [Matt Ellis](https://github.com/citizenmatt): Refactor/functions

## 2.28.0, 2025-12-09

### Features:

* Hints system for keyboard-driven UI navigation - enable with `:set VimEverywhere`, then press `Ctrl+\` to show hints
  on UI
  components
* [VIM-4004](https://youtrack.jetbrains.com/issue/VIM-4004) Support for `<F13>` through `<F24>` keys
* [VIM-2143](https://youtrack.jetbrains.com/issue/VIM-2143) Environment variables expansion in `:source`, `:edit`, `:write` and other file commands (e.g., `:source $HOME/.ideavimrc`)
* Command line `<C-R>` commands: insert register (`<C-R>{register}`), word (`<C-R><C-W>`), WORD (`<C-R><C-A>`), line (`<C-R><C-L>`), filename (`<C-R><C-F>`)
* New VimScript functions: `count()`, `index()`, `min()`, `max()`, `range()`, `repeat()`, `char2nr()`, `nr2char()`, `trim()`, `reverse()`, `getline()`, `deepcopy()`, `copy()`, `string()`
* Support for `let` command value unpacking (e.g., `let [a, b] = [1, 2]`)
* Support for environment variables in Vim expressions (e.g., `echo $HOME`)
* Support for recursive values in Vim datatypes

### Fixes:
* [VIM-4072](https://youtrack.jetbrains.com/issue/VIM-4072) Fixed error log when sourcing non-existent file
* [VIM-4073](https://youtrack.jetbrains.com/issue/VIM-4073) Fixed cursor position with inlay hints during `f`/`t` motions
* [VIM-3981](https://youtrack.jetbrains.com/issue/VIM-3981) Fixed `:set noNERDTree` command
* [VIM-4028](https://youtrack.jetbrains.com/issue/VIM-4028) Fixed plugin registration error that caused exceptions on startup
* Fixed `vmap` to correctly apply to both visual and select modes
* Fixed expression parser precedence issues for ternary and falsy operators

### Changes:
* Minimum supported IntelliJ platform version is now 2025.3

### Merged PRs:
* [1385](https://github.com/JetBrains/ideavim/pull/1385) by [Matt Ellis](https://github.com/citizenmatt): Implement unpacking of values in a let command
* [1384](https://github.com/JetBrains/ideavim/pull/1384) by [Matt Ellis](https://github.com/citizenmatt): Evaluate environment variables as part of a Vim expression
* [1383](https://github.com/JetBrains/ideavim/pull/1383) by [Matt Ellis](https://github.com/citizenmatt): Support recursive values in Vim datatypes
* [1373](https://github.com/JetBrains/ideavim/pull/1373) by [Matt Ellis](https://github.com/citizenmatt): Fix some precedence issues in the expression parser

---

**Changelog was not maintained for versions 2.10.0 through 2.27.0**

---

## 2.9.0, 2024-02-20

### Fixes:
* [VIM-3055](https://youtrack.jetbrains.com/issue/VIM-3055) Fix the issue with double deleting after dot

### Merged PRs:
* [805](https://github.com/JetBrains/ideavim/pull/805) by [chylex](https://github.com/chylex): VIM-3238 Fix recording a macro that replays another macro

## 2.8.0, 2024-01-30

### Fixes:
* [VIM-3130](https://youtrack.jetbrains.com/issue/VIM-3130) Change the build version to 2023.1.2
* [VIM-3168](https://youtrack.jetbrains.com/issue/VIM-3168) Do not switch to block caret after enter if the IdeaVim is disabled
* [VIM-3165](https://youtrack.jetbrains.com/issue/VIM-3165) Do not process enter key as IdeaVim shortcut if it's not an actual keypress
* [VIM-3159](https://youtrack.jetbrains.com/issue/VIM-3159) Shift-enter now works in normal mode again
* [VIM-3157](https://youtrack.jetbrains.com/issue/VIM-3157) Do not invoke enter in invokeLater for python console
* [VIM-3195](https://youtrack.jetbrains.com/issue/VIM-3195) Fix escape in injected editor
* [VIM-3190](https://youtrack.jetbrains.com/issue/VIM-3190) Do not use octopus handler if the enter key is used with modifiers like shift or control
* [VIM-3203](https://youtrack.jetbrains.com/issue/VIM-3203) Split action not works in normal mode
* [VIM-3184](https://youtrack.jetbrains.com/issue/VIM-3184) Revert "VIM-3184: Temporally disable new handlers for the thin client"
* [VIM-3186](https://youtrack.jetbrains.com/issue/VIM-3186) Do not multiply the enter action by the amount of carets
* [VIM-3177](https://youtrack.jetbrains.com/issue/VIM-3177) Formatting of commit message works again
* [VIM-1611](https://youtrack.jetbrains.com/issue/VIM-1611) actions related to resolving conflicts doesn't seem to work
* [VIM-3204](https://youtrack.jetbrains.com/issue/VIM-3204) Add checker that verifies the configuratin of the keymap
* [VIM-3084](https://youtrack.jetbrains.com/issue/VIM-3084) Double update for the status bar icon
* [VIM-3176](https://youtrack.jetbrains.com/issue/VIM-3176) Reselecting visual selection after pasting above it select wrong lines
* [VIM-3206](https://youtrack.jetbrains.com/issue/VIM-3206) Disable both copilot suggestion and insert mode on a single escape
* [VIM-3090](https://youtrack.jetbrains.com/issue/VIM-3090) Cmd line mode saves the visual mode
* [VIM-3085](https://youtrack.jetbrains.com/issue/VIM-3085) Open access to VimTypedActionHandler and VimShortcutKeyAction
* [VIM-3260](https://youtrack.jetbrains.com/issue/VIM-3260) Processing the offsets at the file end
* [VIM-3183](https://youtrack.jetbrains.com/issue/VIM-3183) Execute .ideavimrc on pooled thread

### Merged PRs:
* [763](https://github.com/JetBrains/ideavim/pull/763) by [Sam Ng](https://github.com/samabcde): Fix(VIM-3176) add test for restore selection after pasting in/below s…
* [772](https://github.com/JetBrains/ideavim/pull/772) by [chylex](https://github.com/chylex): Prevent code completion popup from appearing after running a macro
* [787](https://github.com/JetBrains/ideavim/pull/787) by [Leonid Danilov](https://github.com/Infonautica): Added "Which-Key" to Plugins
* [778](https://github.com/JetBrains/ideavim/pull/778) by [lippfi](https://github.com/lippfi): Showmode
* [788](https://github.com/JetBrains/ideavim/pull/788) by [Matt Ellis](https://github.com/citizenmatt): Refactor VimOptionGroupBase

## 2.7.0, 2023-11-07

### Fixes:
* [VIM-2933](https://youtrack.jetbrains.com/issue/VIM-2933) Reloading/sourcing .ideavimrc does not initialize new plugins
* [VIM-3138](https://youtrack.jetbrains.com/issue/VIM-3138) Do not try to register disposer if the caret is already disposed

### Merged PRs:
* [734](https://github.com/JetBrains/ideavim/pull/734) by [Matt Ellis](https://github.com/citizenmatt): Support `~/` on Windows
* [736](https://github.com/JetBrains/ideavim/pull/736) by [chylex](https://github.com/chylex): Fix(VIM-2933): Reloading/sourcing .ideavimrc does not initialize new plugins

## 2.6.3, 2023-10-30

### Changes:
- 2.6.0 and 2.6.1 releases are broken. Version 2.6.3 reverts IdeaVim plugin to the working state as for 2.5.1.

## 2.6.0, 2023-10-27

This version of IdeaVim contains a lot of issues. Version 2.6.3 reverts these changes.

### Features:

* `ShowHoverInfo` action can be used in mappings to open a tooltip that is shown by
  mouse hovering | [VIM-2106](https://youtrack.jetbrains.com/issue/VIM-2106)
* `has` Vim Script function supports the most common OS checks: win32, win64, linux, mac, macunix, osx, osxdarwin, bsd, sun, unix
  * See https://github.com/JetBrains/ideavim#vim-script for details about Vim Script

### Fixes:
* [VIM-3060](https://youtrack.jetbrains.com/issue/VIM-3060) Clipboard interaction stopped working
* [VIM-3095](https://youtrack.jetbrains.com/issue/VIM-3095) Fix missing ellipsis digraph
* [VIM-2562](https://youtrack.jetbrains.com/issue/VIM-2562) Fix hang with multi-width chars in command line
* [VIM-696](https://youtrack.jetbrains.com/issue/VIM-696) Vim selection issue after undo
* [VIM-1639](https://youtrack.jetbrains.com/issue/VIM-1639) Ctrl-o and Ctrl-i jumping in files of different projects

### Merged PRs:
* [697](https://github.com/JetBrains/ideavim/pull/697) by [Matt Ellis](https://github.com/citizenmatt): Support per-window "global" values for local-to-window options
* [717](https://github.com/JetBrains/ideavim/pull/717) by [Matt Ellis](https://github.com/citizenmatt): Fix(VIM-2562): Fix hang with multi-width chars in command line
* [732](https://github.com/JetBrains/ideavim/pull/732) by [pWydmuch](https://github.com/pWydmuch): Fix md links in doc
* [733](https://github.com/JetBrains/ideavim/pull/733) by [Matt Ellis](https://github.com/citizenmatt): Add support for ShowHoverInfo action to 2023.1 and 2023.2
* [729](https://github.com/JetBrains/ideavim/pull/729) by [chylex](https://github.com/chylex): Add operating system type to `has()` function
* [726](https://github.com/JetBrains/ideavim/pull/726) by [Matt Ellis](https://github.com/citizenmatt): Fix range for fall back comment mode

## 2.5.0, 2023-09-01

### Fixes:
* [VIM-802](https://youtrack.jetbrains.com/issue/VIM-802) IdeaVim vs. Vim: discrepancies in using registers
* [VIM-2246](https://youtrack.jetbrains.com/issue/VIM-2246) X11/Xorg Primary selection register "* not supported
* [VIM-2313](https://youtrack.jetbrains.com/issue/VIM-2313)
  [VIM-2318](https://youtrack.jetbrains.com/issue/VIM-2318)
  [VIM-2666](https://youtrack.jetbrains.com/issue/VIM-2666)
  [VIM-2951](https://youtrack.jetbrains.com/issue/VIM-2951)
  IdeaVim works correctly in read-only editors like log or tests output.

### Merged PRs:
* [666](https://github.com/JetBrains/ideavim/pull/666) by [Matt Ellis](https://github.com/citizenmatt): Improve formatting of `:set` command output
* [667](https://github.com/JetBrains/ideavim/pull/667) by [Matt Ellis](https://github.com/citizenmatt): Eagerly initialise local options and introduce option scope
* [672](https://github.com/JetBrains/ideavim/pull/672) by [Matt Ellis](https://github.com/citizenmatt): Fix issue adding back hidden status bar widget
* [668](https://github.com/JetBrains/ideavim/pull/668) by [ludwig-jb](https://github.com/ludwig-jb): Handle unicode grapheme clusters

## 2.4.0, 2023-07-18

### Fixes:
* [VIM-2975](https://youtrack.jetbrains.com/issue/VIM-2975) Fix the offset after the rendered docs
* [VIM-2685](https://youtrack.jetbrains.com/issue/VIM-2685) Register command outputs different values for same registers
* [VIM-1294](https://youtrack.jetbrains.com/issue/VIM-1294) unvoluntary unfolding when using ideavim
* [VIM-2818](https://youtrack.jetbrains.com/issue/VIM-2818) Wrong caret position after multicaret paste

### Merged PRs:
* [662](https://github.com/JetBrains/ideavim/pull/662) by [ludwig-jb](https://github.com/ludwig-jb): Update VimMessages#updateStatusBar to accept VimEditor
* [659](https://github.com/JetBrains/ideavim/pull/659) by [Sam Ng](https://github.com/samabcde): VIM-2920 fix select block expansion when enclose boundary is line break

## 2.3.0, 2023-06-14

### Features:
* Matchit now supports PHP files | [VIM-2678](https://youtrack.jetbrains.com/issue/VIM-2678)

### Fixes:
* [VIM-2909](https://youtrack.jetbrains.com/issue/VIM-2909) Fix incorrect file detection while closing diff window
* [VIM-2912](https://youtrack.jetbrains.com/issue/VIM-2912) Fix focus after :q
* [VIM-2930](https://youtrack.jetbrains.com/issue/VIM-2930) vim-multiple-cursors + ReplaceWithRegister issue
* [VIM-2945](https://youtrack.jetbrains.com/issue/VIM-2945) %-movement mismatches braces
* [VIM-2953](https://youtrack.jetbrains.com/issue/VIM-2953) The previous fix for :q command caused weird behavior of tab closing
* [VIM-2964](https://youtrack.jetbrains.com/issue/VIM-2964) Fix an issue with leaking caret instance

### Merged PRs:
* [616](https://github.com/JetBrains/ideavim/pull/616) by [Matt Ellis](https://github.com/citizenmatt): Refactor/option delegated properties
* [626](https://github.com/JetBrains/ideavim/pull/626) by [Martin Yzeiri](https://github.com/myzeiri): Matchit bug fixes
* [619](https://github.com/JetBrains/ideavim/pull/619) by [Matt Ellis](https://github.com/citizenmatt): Fix some local options being used as global options
* [638](https://github.com/JetBrains/ideavim/pull/638) by [Sam Ng](https://github.com/samabcde): VIM-2615 add support to sort u command
* [646](https://github.com/JetBrains/ideavim/pull/646) by [Sam Ng](https://github.com/samabcde): VIM-1990 fix repeat delete find or till wrong MotionType
* [649](https://github.com/JetBrains/ideavim/pull/649) by [Martin Yzeiri](https://github.com/myzeiri): Add Matchit support for PHP 

## 2.2.0, 2023-04-20

### Features:
* Now every secondary caret has its own marks. You can use marks and `gv` in multiple-caret mode now.

### Fixes:
* [VIM-1829](https://youtrack.jetbrains.com/issue/VIM-1829/key-combinations-are-not-working-in-visual-mode-IdeaVim) Fix marks when moving lines up/down
* [VIM-2130](https://youtrack.jetbrains.com/issue/VIM-2130/Vim-visual-mode-mapping-isnt-behaving-correctly-in-ideavim-it-leaves-visual-mode-after-its-executed) Fix marks when moving lines up/down
* [VIM-2428](https://youtrack.jetbrains.com/issue/VIM-2428/The-gv-command-doesnt-work) Fix marks when moving lines up/down
* [VIM-2686](https://youtrack.jetbrains.com/issue/VIM-2686/Multiple-caret-marks) Add individual mark storage for each secondary caret
* [VIM-2840](https://youtrack.jetbrains.com/issue/VIM-2840) Replace with register does not work with count
* [VIM-658](https://youtrack.jetbrains.com/issue/VIM-658) Stop macro on error
* [VIM-2787](https://youtrack.jetbrains.com/issue/VIM-2787) Save ideavimrc loading
* [VIM-2850](https://youtrack.jetbrains.com/issue/VIM-2850) Marks exception during IDE startup 
* [VIM-2804](https://youtrack.jetbrains.com/issue/VIM-2804) IdeaVim multiple-cursors copy and paste issue when "set clipboard+=unnamed"
* [VIM-1768](https://youtrack.jetbrains.com/issue/VIM-1768) Delete surrounding character while in multiple cursors mode
* [VIM-282](https://youtrack.jetbrains.com/issue/VIM-282) Cursor line wrapping support (whichwrap)
* [VIM-2315](https://youtrack.jetbrains.com/issue/VIM-2315) Fix overlapping mappings execution
* [VIM-44](https://youtrack.jetbrains.com/issue/VIM-44) Unify navigation history between ideavim and idea
* [VIM-1735](https://youtrack.jetbrains.com/issue/VIM-1735) Fix enabling mulple carets after line selection
* [VIM-2881](https://youtrack.jetbrains.com/issue/VIM-2881) ReplaceRegister does no longer worker with MultiCursor
* [VIM-2244](https://youtrack.jetbrains.com/issue/VIM-2244) nnoremap mapping doesn't work correctly
* [VIM-2885](https://youtrack.jetbrains.com/issue/VIM-2885) "v:searchforward" does't work for IdeaVim
* [VIM-2733](https://youtrack.jetbrains.com/issue/VIM-2733) vim-surround emulation interacts incorrectly with unmatched quotes on previous lines
* [VIM-2884](https://youtrack.jetbrains.com/issue/VIM-2884) Moving multiple lines in visual mode is not working
* [VIM-2868](https://youtrack.jetbrains.com/issue/VIM-2868) Pasting in visual mode with P should not replace yank register like when pasting with p
* [VIM-2819](https://youtrack.jetbrains.com/issue/VIM-2819) Move command works incorrectly
* [VIM-795](https://youtrack.jetbrains.com/issue/VIM-795) Ctrl-w + h doesn't alway work (window navigation to the left window)
* [VIM-1551](https://youtrack.jetbrains.com/issue/VIM-1551) Surround: line surround not working
* [VIM-1746](https://youtrack.jetbrains.com/issue/VIM-1746) IdeaVim Surround removes unwanted characters
* [VIM-1750](https://youtrack.jetbrains.com/issue/VIM-1750) Surround with tag wrong position
* [VIM-2286](https://youtrack.jetbrains.com/issue/VIM-2286) Set surround not working for me as expected
* [VIM-2433](https://youtrack.jetbrains.com/issue/VIM-2433) Do not clear clipboard after inserting with ideaput
* [VIM-2896](https://youtrack.jetbrains.com/issue/VIM-2896) Correct ordering of handlers
* [VIM-2912](https://youtrack.jetbrains.com/issue/VIM-2912) Fix focus after :q
* [VIM-2909](https://youtrack.jetbrains.com/issue/VIM-2909) Fix incorrect file detection while closing diff window

### Merged PRs:
* [589](https://github.com/JetBrains/ideavim/pull/589) by [Matt Ellis](https://github.com/citizenmatt): Refactor option usage and introduce accessor API
* [604](https://github.com/JetBrains/ideavim/pull/604) by [Dominic Palmer](https://github.com/dominicpalmer): VIM-2773: Include empty lines in the selection when dragging backwards from EOL
* [603](https://github.com/JetBrains/ideavim/pull/603) by [Dominic Palmer](https://github.com/dominicpalmer): VIM-2773: Prevent viewport displacement on undo
* [602](https://github.com/JetBrains/ideavim/pull/602) by [Matt Ellis](https://github.com/citizenmatt): Refactor options service
* [612](https://github.com/JetBrains/ideavim/pull/612) by [Dani Sevastianov](https://github.com/danisevas): Fix quick-scope setup documentation
* [617](https://github.com/JetBrains/ideavim/pull/617) by [Silence Tai](https://github.com/Stzx): Fix dispose operation

## 2.1.0, 2023-01-10

### Features:
* Add IdeaVim tutor. You can access it via the status bar icon.

### Fixes:
* [VIM-2797](https://youtrack.jetbrains.com/issue/VIM-2797) Introduce variable to mute default argtextobj mappings
* [VIM-758](https://youtrack.jetbrains.com/issue/VIM-758) Support d mappings
* [VIM-2577](https://youtrack.jetbrains.com/issue/VIM-2577) Fix paste at the end of notebook cell
* [VIM-2813](https://youtrack.jetbrains.com/issue/VIM-2813) Migrate update checker to VimStandalonePluginUpdateChecker
* [VIM-2833](https://youtrack.jetbrains.com/issue/VIM-2833) Fix rare deadlock during put in insert mode from clipboard

### Merged PRs:
* [558](https://github.com/JetBrains/ideavim/pull/558) by [Matt Ellis](https://github.com/citizenmatt): Fix incorrect normalising for trailing inlay
* [554](https://github.com/JetBrains/ideavim/pull/554) by [Matt Ellis](https://github.com/citizenmatt): Refactor "last column" calculations
* [553](https://github.com/JetBrains/ideavim/pull/553) by [Matt Ellis](https://github.com/citizenmatt): Rearrange and rename some code in engine
* [560](https://github.com/JetBrains/ideavim/pull/560) by [Runinho](https://github.com/Runinho): Fix(VIM-2577) paste not working at end of notebook cell
* [571](https://github.com/JetBrains/ideavim/pull/571) by [Ada](https://github.com/adaext): Remove the redundant quotation mark at the end of "packadd matchit" command
* [561](https://github.com/JetBrains/ideavim/pull/561) by [Matt Ellis](https://github.com/citizenmatt): Fix incremental search not scrolling to current match
* [559](https://github.com/JetBrains/ideavim/pull/559) by [Runinho](https://github.com/Runinho): Fix(VIM-2760) notebookCommandMode detection
* [579](https://github.com/JetBrains/ideavim/pull/579) by [Martin Yzeiri](https://github.com/myzeiri): VIM-2799: Add Matchit support for cshtml files
* [580](https://github.com/JetBrains/ideavim/pull/580) by [Martin Yzeiri](https://github.com/myzeiri): Matchit: Add more Rider file types
* [583](https://github.com/JetBrains/ideavim/pull/583) by [Matt Ellis](https://github.com/citizenmatt): Introduce ScrollGroup
* [586](https://github.com/JetBrains/ideavim/pull/586) by [Patrick Elmquist](https://github.com/patrick-elmquist): Fixed number references in Tutor

## 2.0.0, 2022-11-01

### Changes:
* IdeaVim changes license from GPL-2.0 or later to MIT. [VIM-2782](https://youtrack.jetbrains.com/issue/VIM-2782)

## 1.12.0, 2022-11-01

### Fixes:
* [VIM-1758](https://youtrack.jetbrains.com/issue/VIM-1758) Commentary plugin in rider
* [VIM-1903](https://youtrack.jetbrains.com/issue/VIM-1903) Autoindent now works in rider
* [VIM-2744](https://youtrack.jetbrains.com/issue/VIM-2744) Fix undo from ex line
* [VIM-2749](https://youtrack.jetbrains.com/issue/VIM-2749) Fix :tabn and :tabN commands
* [VIM-2718](https://youtrack.jetbrains.com/issue/VIM-2718) Fixed case where the primary caret was changed
* [VIM-2766](https://youtrack.jetbrains.com/issue/VIM-2766) Move NERDTree update to background thread
* [VIM-2768](https://youtrack.jetbrains.com/issue/VIM-2768) Refactor listeners
* [VIM-2776](https://youtrack.jetbrains.com/issue/VIM-2776) Use filename index for file search

### Merged PRs:
* [550](https://github.com/JetBrains/ideavim/pull/550) by [Matt Ellis](https://github.com/citizenmatt): Fix(VIM-2778) Remove override of editor scroll setting

## 1.11.0, 2022-08-09

### Features:
* Add `gcu` command for Commentary plugin
* Add `:Commentary` command, which works great for commands such as `:%g/fun/Commentary`
* Support `gc` – commentary text objects. E.g. `dgc`: delete commented text.
* Support `redo-register feature` | [VIM-2643](https://youtrack.jetbrains.com/issue/VIM-2643/Dot-operator-doesn-t-increment-number-register-after-pasting-fro) | [viminfo](http://vimdoc.sourceforge.net/htmldoc/undo.html#redo-register)

### Changes:
* Uses the same mappings as Commentary, so custom bindings for the Vim plugin will work with IdeaVim, too.
  E.g. `<Plug>Commentary` instead of `<Plug>(CommentMotion)`. Old mappings are maintained for compatibility.
* If you open `~/.ideavimrc` in IDE, remove a mapping, and reload the config using the reload button,
  the mapping will actually be unmapped.
* New vim (and IdeaVim) behaviour: `ci(`& friends searches for the brackets in the line.

### Fixes:
* [VIM-2587](https://youtrack.jetbrains.com/issue/VIM-2587) Use ctrl-6 as ctrl-^
* [VIM-2590](https://youtrack.jetbrains.com/issue/VIM-2590) Fix caret shape in PyCharm
* [VIM-2553](https://youtrack.jetbrains.com/issue/VIM-2553) Substitute consecutive matches
* [VIM-1687](https://youtrack.jetbrains.com/issue/VIM-1687) Support count for `gcc`
* [VIM-2381](https://youtrack.jetbrains.com/issue/VIM-2381) Fall back to line comment if block comment is not available
* [VIM-2589](https://youtrack.jetbrains.com/issue/VIM-2589) Add `gc` text object
* [VIM-2604](https://youtrack.jetbrains.com/issue/VIM-2604) Update action execution rules
* [VIM-2654](https://youtrack.jetbrains.com/issue/VIM-2654) Add support for `return` without expression
* [VIM-2630](https://youtrack.jetbrains.com/issue/VIM-2630/Please-fix-warning-Shall-not-be-called-on-a-template-presentatio) Fix IDE freeze
* [VIM-2661](https://youtrack.jetbrains.com/issue/VIM-2661/Spamming-does-not-work) Fix repeating the `@@` command
* [VIM-2668](https://youtrack.jetbrains.com/issue/VIM-2668/tabm-or-tabm-with-no-number-does-not-match-vim-behavior) Fix omitted numbers in `tabm` command
* [VIM-2595](https://youtrack.jetbrains.com/issue/VIM-2595) Support plugins in macro execution
* [VIM-2671](https://youtrack.jetbrains.com/issue/VIM-2671) Fix using plugins from mappings
* [VIM-2675](https://youtrack.jetbrains.com/issue/VIM-2675) Fix numbering register in visual mode
* [VIM-744](https://youtrack.jetbrains.com/issue/VIM-744/Use-undoredo-with-count-modifier) Add count to undo/redo
* [VIM-1862](https://youtrack.jetbrains.com/issue/VIM-1862/Ex-commands-executed-in-keymaps-and-macros-are-added-to-the-command-history) Fix command history
* [VIM-2227](https://youtrack.jetbrains.com/issue/VIM-2227) Wrong behavior when deleting / changing surround with invalid character
* [VIM-2691](https://youtrack.jetbrains.com/issue/VIM-2691) Save file on :w
* [VIM-2710](https://youtrack.jetbrains.com/issue/VIM-2710) Show options value on `set opt`
* [VIM-913](https://youtrack.jetbrains.com/issue/VIM-913) Partially fix the issue with macros and autocompletion
* [VIM-2723](https://youtrack.jetbrains.com/issue/VIM-2723) Move focus to editor after :q
* [VIM-2728](https://youtrack.jetbrains.com/issue/VIM-2728) Give access to global variables

### Merged PRs:
* [468](https://github.com/JetBrains/ideavim/pull/468) by [Thomas Schouten](https://github.com/PHPirates): Implement UserDataHolder for EditorDataContext
* [483](https://github.com/JetBrains/ideavim/pull/483) by [Simon Rainer](https://github.com/Vvalter): Fix(VIM-2553): Substitute consecutive matches
* [488](https://github.com/JetBrains/ideavim/pull/488) by [Martin Yzeiri](https://github.com/myzeiri): Add Matchit support for the C family of languages
* [493](https://github.com/JetBrains/ideavim/pull/493) by [Matt Ellis](https://github.com/citizenmatt): Improvements to Commentary extension
* [494](https://github.com/JetBrains/ideavim/pull/494) by [Matt Ellis](https://github.com/citizenmatt): Cleanup pre-212 CaretVisualAttributes compatibility code
* [504](https://github.com/JetBrains/ideavim/pull/504) by [Matt Ellis](https://github.com/citizenmatt): Minor bug fixes
* [519](https://github.com/JetBrains/ideavim/pull/519) by [chylex](https://github.com/chylex): Fix(VIM-2227): Wrong behavior when deleting / changing surround with invalid character
* [525](https://github.com/JetBrains/ideavim/pull/525) by [Matt Ellis](https://github.com/citizenmatt): Improve handling of fractional width fonts
* [526](https://github.com/JetBrains/ideavim/pull/526) by [Alex Pláte](https://github.com/AlexPl292): Create gradle.properties
* [528](https://github.com/JetBrains/ideavim/pull/528) by [chylex](https://github.com/chylex): Implement partial code completion support in macros
* [531](https://github.com/JetBrains/ideavim/pull/531) by [Matt Ellis](https://github.com/citizenmatt): Consolidate doTest methods

## 1.10.0, 2022-02-17

### Features:
* Add register support to let command | [VIM-749](https://youtrack.jetbrains.com/issue/VIM-749), [VIM-1783](https://youtrack.jetbrains.com/issue/VIM-1783)
* Add tabmove command | [VIM-1164](https://youtrack.jetbrains.com/issue/VIM-1164)

### Fixes:
* [VIM-2502](https://youtrack.jetbrains.com/issue/VIM-2502) Fix the shape of new carets
* [VIM-2499](https://youtrack.jetbrains.com/issue/VIM-2499) Fix mapping to esc
* [VIM-2500](https://youtrack.jetbrains.com/issue/VIM-2500) Fix esc for normal mode
* [VIM-2523](https://youtrack.jetbrains.com/issue/VIM-2523) `i` command for the folder in the project tree
* [VIM-2471](https://youtrack.jetbrains.com/issue/VIM-2471) Multiple [{ and ]} actions
* [VIM-2504](https://youtrack.jetbrains.com/issue/VIM-2504) Fix esc with using python notebooks
* [VIM-2540](https://youtrack.jetbrains.com/issue/VIM-2540) Fix option listeners
* [VIM-2548](https://youtrack.jetbrains.com/issue/VIM-2548) Fix paste
* [VIM-2470](https://youtrack.jetbrains.com/issue/VIM-2470) Fix incorrect reset of cursor shape
* [VIM-2223](https://youtrack.jetbrains.com/issue/VIM-2223), [VIM-1684](https://youtrack.jetbrains.com/issue/VIM-1684), [VIM-2491](https://youtrack.jetbrains.com/issue/VIM-2491) Fix `gv`

### Merged PRs:
* [441](https://github.com/JetBrains/ideavim/pull/441) by [DanEEStar](https://github.com/DanEEStar): Add Matchit support for Vue.js files
* [440](https://github.com/JetBrains/ideavim/pull/440) by [Kevin Suen](https://github.com/ksrb): Add matchit support for handlebars
* [448](https://github.com/JetBrains/ideavim/pull/448) by [Michael Schertenleib](https://github.com/cravay): Support custom element names in vim-surround
* [435](https://github.com/JetBrains/ideavim/pull/435) by [Piotr Mikulski](https://github.com/pmnoxx): Print stderr when running a command just like vim does
* [449](https://github.com/JetBrains/ideavim/pull/449) by [Lonre Wang](https://github.com/lonre): Typo fix
* [453](https://github.com/JetBrains/ideavim/pull/453) by [Matt Ellis](https://github.com/citizenmatt): fix(VIM-2470): Fix incorrect reset of cursor shape
* [461](https://github.com/JetBrains/ideavim/pull/461) by [David Dadon](https://github.com/ddadon10): Add shortcut to ideajoin example

## 1.9.0, 2021-12-10

### Features:
* Make IdeaVim compatible with CodeWithMe | [VIM-2332](https://youtrack.jetbrains.com/issue/VIM-2332)
* expression register `<C-R>=` | [VIM-521](https://youtrack.jetbrains.com/issue/VIM-521)

### Fixes:
* [VIM-2442](https://youtrack.jetbrains.com/issue/VIM-2442) Fix `!` command
* [VIM-2255](https://youtrack.jetbrains.com/issue/VIM-2255) Fix reload icon on windows
* [VIM-2199](https://youtrack.jetbrains.com/issue/VIM-2199) Fix autocompletion for AppCode
* [VIM-2445](https://youtrack.jetbrains.com/issue/VIM-2445) Fix spaces in range
* [VIM-2450](https://youtrack.jetbrains.com/issue/VIM-2450) Fix set command
* [VIM-2451](https://youtrack.jetbrains.com/issue/VIM-2451) Fix comments
* [VIM-2452](https://youtrack.jetbrains.com/issue/VIM-2452) Fix augroup
* [VIM-2453](https://youtrack.jetbrains.com/issue/VIM-2453) Fix split command
* [VIM-2397](https://youtrack.jetbrains.com/issue/VIM-2397) Fix dollar motion as an operator
* [VIM-2432](https://youtrack.jetbrains.com/issue/VIM-2432) Fix ctrl-d and ctrl-u motions with scrolloff
* [VIM-2462](https://youtrack.jetbrains.com/issue/VIM-2462) Reset caret shape when disabling plugin
* [VIM-2449](https://youtrack.jetbrains.com/issue/VIM-2449) Fix `I` for one-line block selection
* [VIM-2213](https://youtrack.jetbrains.com/issue/VIM-2213) Close VCS change popup on esc
* [VIM-2435](https://youtrack.jetbrains.com/issue/VIM-2435) Close diff window on esc
* [VIM-2461](https://youtrack.jetbrains.com/issue/VIM-2461) Show action id before action execution
* [VIM-2026](https://youtrack.jetbrains.com/issue/VIM-2026) Keep global marks after restart
* [VIM-1691](https://youtrack.jetbrains.com/issue/VIM-1691) Fix default path for `!` command
* [VIM-2487](https://youtrack.jetbrains.com/issue/VIM-2487)
  [VIM-2434](https://youtrack.jetbrains.com/issue/VIM-2434)
  Fix IdeaVim in PyCharm notebooks

### Merged PRs:
* [390](https://github.com/JetBrains/ideavim/pull/390) by [chylex](https://github.com/chylex): [VIM-2255] Missing reload icon in .ideavimrc on Windows
* [391](https://github.com/JetBrains/ideavim/pull/391) by [Matt Ellis](https://github.com/citizenmatt): fix(VIM-2432): handle scrolloff with <C-D> and <C-U>
* [401](https://github.com/JetBrains/ideavim/pull/401) by [Matt Ellis](https://github.com/citizenmatt): Reset caret shape when disabling plugin
* [407](https://github.com/JetBrains/ideavim/pull/407) by [eugene nizienko](https://github.com/nizienko): Video recording for ui tests
* [418](https://github.com/JetBrains/ideavim/pull/418) by [chylex](https://github.com/chylex): Fix compile errors in unit tests on Windows

## 1.8.0, 2021-10-27

### Features:
* Support `matchit.vim` extension for Ruby and XML/HTML [VIM-539](https://youtrack.jetbrains.com/issue/VIM-539) | [matchit.vim](https://github.com/chrisbra/matchit)
* IDE-specific configuration [VIM-1573](https://youtrack.jetbrains.com/issue/VIM-1573)
* Call command [VIM-2416](https://youtrack.jetbrains.com/issue/VIM-2416)

### Fixes:
* [VIM-2417](https://youtrack.jetbrains.com/issue/VIM-2417) Fix bars in substitute command
* [VIM-2425](https://youtrack.jetbrains.com/issue/VIM-2425) Fix reload button
* [VIM-2422](https://youtrack.jetbrains.com/issue/VIM-2422) Fix freeze
* [VIM-2420](https://youtrack.jetbrains.com/issue/VIM-2420) Fix freeze
* [VIM-2359](https://youtrack.jetbrains.com/issue/VIM-2359) Fix selection with VimExchange
* [VIM-2426](https://youtrack.jetbrains.com/issue/VIM-2426) Fix marks in commands
* [VIM-2438](https://youtrack.jetbrains.com/issue/VIM-2438) Fix marks in commands
* [DISCUSSION-386](https://github.com/JetBrains/ideavim/discussions/386) Fixed command with no spaces before argument

### Merged PRs:
* [337](https://github.com/JetBrains/ideavim/pull/337) by [Matt Ellis](https://github.com/citizenmatt): guicursor!
* [343](https://github.com/JetBrains/ideavim/pull/343) by [Martin Yzeiri](https://github.com/myzeiri): Emulate matchit.vim
* [387](https://github.com/JetBrains/ideavim/pull/387) by [Petar Guglev](https://github.com/wrightwriter): Update README.md link

## 1.7.2, 2021-09-30

### Fixes:
* [VIM-2405](https://youtrack.jetbrains.com/issue/VIM-2405) ExExceptions during `map <expr>` execution are now displayed in status bar
* [VIM-2406](https://youtrack.jetbrains.com/issue/VIM-2406) Fix go to line command 
* [VIM-2408](https://youtrack.jetbrains.com/issue/VIM-2408) Fix vim script parser
* [VIM-2409](https://youtrack.jetbrains.com/issue/VIM-2409) Fix substitute command
* [VIM-2411](https://youtrack.jetbrains.com/issue/VIM-2411) Fix vim script parser

## 1.7.1, 2021-09-20

### Fixes:
* [VIM-2400](https://youtrack.jetbrains.com/issue/VIM-2400) Fix vim script parser
* [VIM-2401](https://youtrack.jetbrains.com/issue/VIM-2401) Exceptions occurred during execution of `map<expr>` are now shown in status bar
* [VIM-2404](https://youtrack.jetbrains.com/issue/VIM-2404) Fix multiple pastes from unnamed clipboard

## 1.7.0, 2021-09-16

### Features:
* New engine for Vim Script execution. Check out the [GitHub Discussion](https://jb.gg/vim-script-discussion).
* Mapping keys to expressions (map \<expr>). See `:h map-expression`.

### Fixes:
* [VIM-2368](https://youtrack.jetbrains.com/issue/VIM-2368) Do not remove selection on right click
* [VIM-2392](https://youtrack.jetbrains.com/issue/VIM-2392) Fix possible out of bounds exception
* [VIM-2387](https://youtrack.jetbrains.com/issue/VIM-2387) Fix coping with unnamed and ideaput

### Changes:
* New versioning scheme. Current version is `1.7.0` instead of `0.70`.

### Merged PRs:
* [349](https://github.com/JetBrains/ideavim/pull/349) by [eugene nizienko](https://github.com/nizienko): Run UI test ci

## 0.69, 2021-07-20

### Features:
* Support several buffer management commands [VIM-1062](https://youtrack.jetbrains.com/issue/VIM-1062),  [VIM-2335](https://youtrack.jetbrains.com/issue/VIM-2335)

### Fixes:
* [VIM-2317](https://youtrack.jetbrains.com/issue/VIM-2317) Fix memory leak
* [VIM-1357](https://youtrack.jetbrains.com/issue/VIM-1357)
  [VIM-1566](https://youtrack.jetbrains.com/issue/VIM-1566) Fix external filters
* [VIM-2336](https://youtrack.jetbrains.com/issue/VIM-2336) Fix repeat for the `T` movement
* [VIM-1192](https://youtrack.jetbrains.com/issue/VIM-1192) Fix dollar motion from single command
* [VIM-1672](https://youtrack.jetbrains.com/issue/VIM-1672) IdeaVim correctly populates clipboard history
* [VIM-2351](https://youtrack.jetbrains.com/issue/VIM-2351) Correctly select last character when selecting with mouse

### Merged PRs:
* [332](https://github.com/JetBrains/ideavim/pull/332) by [Matt Ellis](https://github.com/citizenmatt): VIM-1357+VIM-1566: Use OS shell to run filter command
* [333](https://github.com/JetBrains/ideavim/pull/333) by [Michal Placek](https://github.com/MichalPlacek): VIM-1062
* [334](https://github.com/JetBrains/ideavim/pull/334) by [Michal Placek](https://github.com/MichalPlacek): vim-2335 Support for navigation to previous buffer with :b#

## 0.68, 2021-06-22

### Features:
* Support `:global` and `:vglobal` commands [VIM-831](https://youtrack.jetbrains.com/issue/VIM-831), [VIM-832](https://youtrack.jetbrains.com/issue/VIM-832)
* Support `vim-indent-object` extension [VIM-1151](https://youtrack.jetbrains.com/issue/VIM-1151) | [vim-indent-object](https://github.com/michaeljsmith/vim-indent-object)
* Support `:print` command

### Fixes:
* [VIM-2308](https://youtrack.jetbrains.com/issue/VIM-2308) Go to next tab doesn't move scrolling

### Merged PRs:
* [261](https://github.com/JetBrains/ideavim/pull/261) by [Shrikant Sharat Kandula](https://github.com/sharat87): New extension: Indentation based text objects
* [308](https://github.com/JetBrains/ideavim/pull/308) by [Matt Ellis](https://github.com/citizenmatt): Fix unnecessary caret movement when switching tabs

## 0.67, 2021-05-20

### Features:
* Support `sethandler` command to configure shortcuts conflicts via `~/.ideavimrc` file. See [docs](https://jb.gg/vim-sethandler).
* Support `vim-paragraph-motion` extension [VIM-2290](https://youtrack.jetbrains.com/issue/VIM-2290) | [vim-paragraph-motion](https://github.com/dbakker/vim-paragraph-motion) 
* Add "Reset Handlers" button for "Conflicting Shortcuts" setting table

### Changes:
* Rename "Vim Emulation" in settings to "Vim"

### Fixes:
* [VIM-2230](https://youtrack.jetbrains.com/issue/VIM-2230) Tweak caret position with inline rename options inlay
* [VIM-2177](https://youtrack.jetbrains.com/issue/VIM-2177) Fix scrolling issues near bottom of file
* [VIM-2276](https://youtrack.jetbrains.com/issue/VIM-2276) `:ls` returns correct path for files on Microsoft Windows.
* [VIM-1953](https://youtrack.jetbrains.com/issue/VIM-1953) Execute live testing for `:w` command
* [VIM-2284](https://youtrack.jetbrains.com/issue/VIM-2284) Values are not duplicated in set command
* [VIM-2289](https://youtrack.jetbrains.com/issue/VIM-2289) Fix `<End>` command behaviour
* [VIM-1476](https://youtrack.jetbrains.com/issue/VIM-1476) Last inserted text is stored in `.` register
* [VIM-2295](https://youtrack.jetbrains.com/issue/VIM-2295) Fix `<S-Space>` in insert mode with an existing mapping
* [VIM-1401](https://youtrack.jetbrains.com/issue/VIM-1401) IdeaVim triggers readonly handler
* [VIM-1856](https://youtrack.jetbrains.com/issue/VIM-1856) Support defining shortcuts in .ideavimrc
* [VIM-1523](https://youtrack.jetbrains.com/issue/VIM-1523) Allow different shortcut handlers in different modes

### Merged PRs:
* [280](https://github.com/JetBrains/ideavim/pull/280) by [Matt Ellis](https://github.com/citizenmatt): Caret position and view scrolling fixes
* [289](https://github.com/JetBrains/ideavim/pull/289) by [MichalPlacek](https://github.com/MichalPlacek): VIM-2276 ls returns "absolute path" for files on Microsoft Windows.
* [295](https://github.com/JetBrains/ideavim/pull/295) by [MichalPlacek](https://github.com/MichalPlacek): VIM-1476

## 0.66, 2021-04-09

Not a lot of changes for this release. Focused on internal improvements.

### Features:
* Support `startofline` option

### Fixes:
* [VIM-2238](https://youtrack.jetbrains.com/issue/VIM-2238) Fix `M` command for small files

### Merged PRs:
* [275](https://github.com/JetBrains/ideavim/pull/275) by [Matt Ellis](https://github.com/citizenmatt): Fix edge cases for H, L and M and introduce 'startofline' option
* [276](https://github.com/JetBrains/ideavim/pull/276) by [Matt Ellis](https://github.com/citizenmatt): More refactoring of SearchGroup

## 0.65, 2021-02-17

### Features:
* Support `NERDTree` extension [VIM-1042](https://youtrack.jetbrains.com/issue/VIM-1042) | [NERDTree](https://github.com/preservim/nerdtree)
  
    * <details>
            <summary><strong>Click to see details</strong></summary>
            <img src="assets/changes/0.65/nerdtree.gif" alt="NERDTree example"/>
    </details>
* Support `maxmapdepth` option to define the maximum depth of mappings

### Fixes:
* [VIM-2202](https://youtrack.jetbrains.com/issue/VIM-2202) Fix macro recording for ex command and search
* [VIM-1799](https://youtrack.jetbrains.com/issue/VIM-1799)
  [VIM-1794](https://youtrack.jetbrains.com/issue/VIM-1794)
  Special characters are not interpreted on yanking
* [VIM-2218](https://youtrack.jetbrains.com/issue/VIM-2218) Fix some shortcuts for 2021.+
* [VIM-2217](https://youtrack.jetbrains.com/issue/VIM-2217) Fix adding new line at the end of the file for the AppCode
* [VIM-2220](https://youtrack.jetbrains.com/issue/VIM-2220) Do not try to get a commandState for null editor
* [VIM-2153](https://youtrack.jetbrains.com/issue/VIM-2153) Fix storing special characters after IDE closing

### Merged PRs:
* [269](https://github.com/JetBrains/ideavim/pull/269) by [大牙(Henry Zhu)](https://github.com/daya0576): fix invalid link of submodule docs

## 0.64, 2020-12-23

### Merged PRs:
* [260](https://github.com/JetBrains/ideavim/pull/260) by [Matt Ellis](https://github.com/citizenmatt): Refactor SearchGroup

### Fixes:
* [VIM-2194](https://youtrack.jetbrains.com/issue/VIM-2194) Fix caret shape during editing a new file

## 0.63, 2020-12-16

### Changes:
* Update the minimal required IJ version: 2020.2+

### Fixes:
* [CWM-927](https://youtrack.jetbrains.com/issue/CWM-927) Fix typing for CodeWithMe and IdeaVim

### Merged PRs:
* [259](https://github.com/JetBrains/ideavim/pull/259) by [Vladimir Petrenko](https://github.com/vladimir-petrenko): CWM-927 disable vim for client's hidden editor on host

## 0.62, 2020-12-15

### Features:
* Support `unmap` and `mapclear` commands [VIM-1491](https://youtrack.jetbrains.com/issue/VIM-1491)
* Support mappings in ex panel (`cmap`) [VIM-1227](https://youtrack.jetbrains.com/issue/VIM-1227)

### Changes:
* `octal` is now disabled by default for `nrformats`. [VIM-2181](https://youtrack.jetbrains.com/issue/VIM-2181)

### Fixes:
* [VIM-2113](https://youtrack.jetbrains.com/issue/VIM-2113) Fix `cit` for empty tags
* [VIM-2114](https://youtrack.jetbrains.com/issue/VIM-2114) Unnamed register isn't changed after deleting empty tag
* [VIM-1475](https://youtrack.jetbrains.com/issue/VIM-1475) Enable block caret to be used in insert mode.
* [VIM-2170](https://youtrack.jetbrains.com/issue/VIM-2170) Fix an alternative range format for `s` command
* [VIM-1913](https://youtrack.jetbrains.com/issue/VIM-1913)
  [VIM-2154](https://youtrack.jetbrains.com/issue/VIM-2154) Several fixes for AppCode templates
* [VIM-1756](https://youtrack.jetbrains.com/issue/VIM-1756) Fix startsel from insert mode

### Merged PRs:
* [249](https://github.com/JetBrains/ideavim/pull/249) by [Jan Palus](https://github.com/jpalus): VIM-2113 Increase tag range only in visual mode
* [250](https://github.com/JetBrains/ideavim/pull/250) by [Jan Palus](https://github.com/jpalus): VIM-2114 Do not override registers when deleting empty range
* [256](https://github.com/JetBrains/ideavim/pull/256) by [Brandon Conway](https://github.com/brandoncc): Fix typo
* [254](https://github.com/JetBrains/ideavim/pull/254) by [Grzegorz Antoniak](https://github.com/antekone): VIM-1475: Add an option to use block caret in insert mode
* [225](https://github.com/JetBrains/ideavim/pull/225) by [sumoooru2](https://github.com/sumoooru2): Implement cmap
* [258](https://github.com/JetBrains/ideavim/pull/258) by [Matt Ellis](https://github.com/citizenmatt): Show the correct handler class in :map
* [257](https://github.com/JetBrains/ideavim/pull/257) by [Matt Ellis](https://github.com/citizenmatt): Extract SearchHighlightsHelper from SearchGroup
* [251](https://github.com/JetBrains/ideavim/pull/251) by [Shaun Patterson](https://github.com/shaunpatterson): VIM-1756: startSel works in insert mode

## 0.61, 2020-11-12

### Features:
* Ability to map IDE actions via the `<Action>` keyword. E.g. `map <C-K> <Action>(CommentByLineComment)`.
  Check out `README.md` for the details.
* `IdeaVim: track action Ids` command to find action ids for the `:action` command.
  Enable this option in "Search everywhere" (double shift).
* Ability to enable extensions using `vim-plug` or `vundle` syntax.  
  E.g. to enable commentary extension you can use one of the following commands:
  ```vim
  set commentary
  Plug 'tpope/vim-commentary'
  Plug 'https://github.com/tpope/vim-commentary'
  Plugin 'tpope/vim-commentary'
  ...
  ```
  This approach is especially handy if you have `.vimrc` with plugins registered via `vim-plug` or `vundle`.

  
### Changes:
* Fix `<Esc>` for dialogs. Now `<Esc>` will exit insert / visual mode and close the dialog from normal mode.
* Add option to disable IdeaVim in dialogs / single line editors. [VIM-765](https://youtrack.jetbrains.com/issue/VIM-765)  
Use `set ideavimsupport=` to disable IdeaVim in dialog editors.  
* Reposition cursor when `scrolloff` changes

### Fixes:
* [VIM-2150](https://youtrack.jetbrains.com/issue/VIM-2150) `Shift-D` should not delete an empty line
* [VIM-2157](https://youtrack.jetbrains.com/issue/VIM-2157) Fix tab with an active template
* [VIM-2156](https://youtrack.jetbrains.com/issue/VIM-2156) Correct up/down motions with inlays
* [VIM-2144](https://youtrack.jetbrains.com/issue/VIM-2144) Correct text position after block insert with inlays
* [VIM-2158](https://youtrack.jetbrains.com/issue/VIM-2158) Fix scrolling when `scrolloff` is over half screen height, but less than full height

### Merged PRs:
* [255](https://github.com/JetBrains/ideavim/pull/255) by [Matt Ellis](https://github.com/citizenmatt): Fix various scrolling issues

## 0.60, 2020-10-09

### Features:
* Support of `virtualedit=onemore` ([VIM-844](https://youtrack.jetbrains.com/issue/VIM-844))

### Fixes:
* [VIM-2097](https://youtrack.jetbrains.com/issue/VIM-2097) Do not apply mappings for register selecting
* [VIM-2080](https://youtrack.jetbrains.com/issue/VIM-2080) Fix S command with count
* [VIM-2099](https://youtrack.jetbrains.com/issue/VIM-2099) Fix operations with backward inclusive motions
* [VIM-2104](https://youtrack.jetbrains.com/issue/VIM-2104) Use `sidescrolloff` for horizontal offset
* [VIM-1080](https://youtrack.jetbrains.com/issue/VIM-1080) Fix `zt` for virtual space enabled
* [VIM-1556](https://youtrack.jetbrains.com/issue/VIM-1556) Fix horizontal scrolling
* [VIM-1770](https://youtrack.jetbrains.com/issue/VIM-1770) Fix goto end with large inline hints
* [VIM-2110](https://youtrack.jetbrains.com/issue/VIM-2110) Fix scrolling for non-monospaced fonts

### Changes:
* `:w` works as `:wa` by default. This can be disabled with `ideawrite` option.
 
    Now features like `Prettier on save` or `Run on save for files` would work with `:w` command as well.
  
    See [VIM-1968](https://youtrack.jetbrains.com/issue/VIM-1968).
  
### Merged PRs:
* [248](https://github.com/JetBrains/ideavim/pull/248) by [Yaohui Wang](https://github.com/yaohui-wyh): Check if project is disposed when editorDeinit
* [242](https://github.com/JetBrains/ideavim/pull/242) by [Iain Ballard](https://github.com/i-e-b): Partial implementation of virtualedit config
* [252](https://github.com/JetBrains/ideavim/pull/252) by [Matt Ellis](https://github.com/citizenmatt): Fixes for scrolling

## 0.59, 2020-08-25

### Features:
* `vim-highlightedyank` plugin emulation ([VIM-1970](https://youtrack.jetbrains.com/issue/VIM-1970) | [vim-highlightedyank](https://github.com/machakann/vim-highlightedyank)).

    * <details>
            <summary><strong>Click to see details</strong></summary>
            <img src="assets/changes/0.59/highlight_yank.gif" alt="highlight yank"/>
      </details>

* [VIM-2068](https://youtrack.jetbrains.com/issue/VIM-2068) `:tabclose` command

### Fixes:
* [VIM-1421](https://youtrack.jetbrains.com/issue/VIM-1421) Escape key finishes `t` and `f` motions
* [VIM-2075](https://youtrack.jetbrains.com/issue/VIM-2075) Fix zR command
* [VIM-2059](https://youtrack.jetbrains.com/issue/VIM-2059) Fixed macro editing

### Merged PRs:
* [237](https://github.com/JetBrains/ideavim/pull/237) by [Adrià Farrés](https://github.com/adriafarres): Reset operator-pending commands on escape
* [241](https://github.com/JetBrains/ideavim/pull/241) by [Patrick Elmquist](https://github.com/patrick-elmquist): Properly reset when pressing Esc in the middle of command
* [244](https://github.com/JetBrains/ideavim/pull/244) by [Rieon Ke](https://github.com/rieonke): Implement tabc[lose] ex command
* [240](https://github.com/JetBrains/ideavim/pull/240) by [Rieon Ke](https://github.com/rieonke): add support for putting & editing macros
* [245](https://github.com/JetBrains/ideavim/pull/245) by [KostkaBrukowa](https://github.com/KostkaBrukowa): VIM-1970 | Working solution of plugin vim-highlightedyank

## 0.58, 2020-07-07

### Features:
* `exchange` plugin emulation ([VIM-921](https://youtrack.jetbrains.com/issue/VIM-921) | [vim-exchange](https://github.com/tommcdo/vim-exchange)).
* `~/.ideavimrc` file can be reloaded using the new floating action.

    * <details>
            <summary><strong>Click to see details</strong></summary>
            <img src="assets/changes/0.58/reload_ideavimrc.png" alt="IdeaVimRc reload"/>
      </details>

* Add `:buffer` command.

### Changes:
* Support IntelliJ's smooth scrolling. Use "Enable smooth scrolling" checkbox in _Preferences | Editor | General_ to disable.

### Fixes:
* [VIM-1994](https://youtrack.jetbrains.com/issue/VIM-1994) Correct paste after `y}P` command.
* [VIM-1924](https://youtrack.jetbrains.com/issue/VIM-1924) Select next occurrence doesn't become block selection.
* [VIM-2038](https://youtrack.jetbrains.com/issue/VIM-2038) Last line is now accessible in normal mode
* [VIM-1934](https://youtrack.jetbrains.com/issue/VIM-1934) Line number is not clipped for relative line numbers
* [VIM-1852](https://youtrack.jetbrains.com/issue/VIM-1852) Line number doesn't flickers for relative line numbers
* [VIM-2021](https://youtrack.jetbrains.com/issue/VIM-2021) Line numbers don't reactivating
* Fix mappings to `"\<SPACE>"` including `let mapleader="\<SPACE>"`


### Merged PRs:
* [233](https://github.com/JetBrains/ideavim/pull/233) by [valis](https://github.com/valis): [VIM-1994] Correct paste after `y}P` command.
* [224](https://github.com/JetBrains/ideavim/pull/224) by [pmnoxx](https://github.com/pmnoxx): Populate intelij navigation history together with ideavim jumplist.
* [227](https://github.com/JetBrains/ideavim/pull/227) by [angelbot](https://github.com/angelbot): Add support for buffer command.
* [230](https://github.com/JetBrains/ideavim/pull/230) by [fan-tom](https://github.com/fan-tom): VIM-1924.
* [231](https://github.com/JetBrains/ideavim/pull/231) by [citizenmatt](https://github.com/citizenmatt): Support smooth scrolling.
* [239](https://github.com/JetBrains/ideavim/pull/239) by [citizenmatt](https://github.com/citizenmatt): Use new API for relative line numbers

## 0.57, 2020-04-28

### Fixes:
* [VIM-1992](https://youtrack.jetbrains.com/issue/VIM-1992) Fix mappings to `<S-Letter>`
* [VIM-1991](https://youtrack.jetbrains.com/issue/VIM-1991) Fix working with number registers

### Merged PRs:
* [234](https://github.com/JetBrains/ideavim/pull/234) by [runforprogram](https://github.com/runforprogram): [VIM-1991] fix >0 number register not work

## 0.56, 2020-04-09

### Features:
* `ReplaceWithRegister` plugin emulation ([ReplaceWithRegister](https://www.vim.org/scripts/script.php?script_id=2703)).
* `argtextobj.vim` plugin emulation ([argtextobj.vim](https://vim.sourceforge.io/scripts/script.php?script_id=2699)).
* `vim-textobj-entire` plugin emulation ([vim-textobj-entire](https://github.com/kana/vim-textobj-entire)).
* [VIM-434](https://youtrack.jetbrains.com/issue/VIM-434) Add `'showcmd'` support, on by default.
* Support `ls/buffers/files` commands.

### Changes:
* Replace `ideastatusbar` option with `ideastatusicon`. Now you can make the icon gray.

### Deprecations:
* `ideastatusbar` option is deprecated now. See `ideastatusicon`.

### Fixes:
* [VIM-1284](https://youtrack.jetbrains.com/issue/VIM-1284) Fix mapping of digits.
* Fix handling of counts on both operator and motion, e.g. `3d2w` deletes 6 words, instead of 32.
* Allow mapping of `<C-K>` and `<C-V>`/`<C-Q>`.
* [VIM-1899](https://youtrack.jetbrains.com/issue/VIM-1899) Add argument to `:registers` command.
* [VIM-1835](https://youtrack.jetbrains.com/issue/VIM-1835) Macros record input keystrokes instead of mapped keystrokes.
* [VIM-1900](https://youtrack.jetbrains.com/issue/VIM-1900) Ensure non-printable output for `:registers`, `:marks` and `:jumps` is encoded correctly.
* [VIM-570](https://youtrack.jetbrains.com/issue/VIM-570) Print non-ascii characters in ex panel.
* [VIM-926](https://youtrack.jetbrains.com/issue/VIM-926) Fix `<S-Space>` mapping.
* [VIM-1958](https://youtrack.jetbrains.com/issue/VIM-1958) Fix `X` command for linewise selection.
* [VIM-1911](https://youtrack.jetbrains.com/issue/VIM-1911) Lookup keys respect `IDE` handler.
* [VIM-1008](https://youtrack.jetbrains.com/issue/VIM-1008) Correct `ci{` behavior.

## 0.55, 2020-01-20

### Features:
* Surround and Commentary extensions support repeating with a dot command ([VIM-1118](https://youtrack.jetbrains.com/issue/VIM-1118))
* Support XDG settings standard ([VIM-664](https://youtrack.jetbrains.com/issue/VIM-664))
* Add option to remove the status bar icon ([VIM-1847](https://youtrack.jetbrains.com/issue/VIM-1847))

### Fixes:
* [VIM-1823](https://youtrack.jetbrains.com/issue/VIM-1823) Fix multiple carets with ignorecase
* [VIM-1053](https://youtrack.jetbrains.com/issue/VIM-1053)
  [VIM-1038](https://youtrack.jetbrains.com/issue/VIM-1038)
  Implement gq+motion. Support some double `g` commands (`guu`, `gUU`, `g~~`).
* [VIM-1325](https://youtrack.jetbrains.com/issue/VIM-1325)
  [VIM-1050](https://youtrack.jetbrains.com/issue/VIM-1050)
  [VIM-1627](https://youtrack.jetbrains.com/issue/VIM-1627)
  [VIM-1867](https://youtrack.jetbrains.com/issue/VIM-1867)
  Fix bindings for active lookup
* [VIM-1845](https://youtrack.jetbrains.com/issue/VIM-1845) Show ActionGroup popups
* [VIM-1424](https://youtrack.jetbrains.com/issue/VIM-1424) CTRL-A doesn't have any restrictions now
* [VIM-1454](https://youtrack.jetbrains.com/issue/VIM-1454) Fix CTRL-W with the autocompletion lookup
* [VIM-1855](https://youtrack.jetbrains.com/issue/VIM-1855) Fix initialization error
* [VIM-1853](https://youtrack.jetbrains.com/issue/VIM-1853) Fix marks for disposed projects
* [VIM-1858](https://youtrack.jetbrains.com/issue/VIM-1858) Fix imap for autocomplete
* [VIM-1362](https://youtrack.jetbrains.com/issue/VIM-1362) Search with confirm doesn't scroll down far enough
* [VIM-1875](https://youtrack.jetbrains.com/issue/VIM-1875) Fix `isk` in `~/.ideaivmrc`
* [VIM-1874](https://youtrack.jetbrains.com/issue/VIM-1874) Fix `set clipboard=unnamed` execution from `~/.ideavimrc`
* [VIM-1878](https://youtrack.jetbrains.com/issue/VIM-1878) Fix `c` command after extract method action
* [VIM-1884](https://youtrack.jetbrains.com/issue/VIM-1884) Show quickDoc during popup with `CTRL-J`
* [VIM-987](https://youtrack.jetbrains.com/issue/VIM-987) Fix arrow keys for the NEO keyboard

## 0.54, 2019-11-20

### Features:
* EasyMotion plugin emulation ([VIM-820](https://youtrack.jetbrains.com/issue/VIM-820) | [Instructions](https://github.com/JetBrains/ideavim#emulated-vim-plugins))
* Support surrounding with a function name ([link](https://github.com/tpope/vim-surround/blob/master/doc/surround.txt#L138))
* Add `:delmarks` command ([VIM-1720](https://youtrack.jetbrains.com/issue/VIM-1720))
* Add IdeaVim icon to the status bar ([VIM-943](https://youtrack.jetbrains.com/issue/VIM-943))

### Changes:
* Remove the default IdeaVim toggle shortcut (<kbd>CTRL</kbd><kbd>ALT</kbd><kbd>V</kbd>)
* Rename `refactoring` value of `selectmode` option to `ideaselection`
* Remove `template` value of `selectmode` option and replace it with `idearefactormode` option.

### Fixes:
* [VIM-1766](https://youtrack.jetbrains.com/issue/VIM-1766) Fix disappearing caret in ex entry on Linux
* [VIM-1032](https://youtrack.jetbrains.com/issue/VIM-1032) Annotations work well with relative line numbers enabled
* [VIM-1762](https://youtrack.jetbrains.com/issue/VIM-1762) Relative line numbers respect line number theme
* [VIM-1717](https://youtrack.jetbrains.com/issue/VIM-1717) Fix incorrect scroll location if no match with `incsearch`
* [VIM-1757](https://youtrack.jetbrains.com/issue/VIM-1757) Fix incorrect search results when specifying offset as part of search command
* Fix search highlights not showing after deleting last result
* Update current line highlight during incsearch and replace operation
* [VIM-1773](https://youtrack.jetbrains.com/issue/VIM-1773) Provide fallback error stripe colour if not defined
* [VIM-1785](https://youtrack.jetbrains.com/issue/VIM-1785)
  [VIM-1731](https://youtrack.jetbrains.com/issue/VIM-1731)
  Fix some problems with yanking to clipboard
* [VIM-1781](https://youtrack.jetbrains.com/issue/VIM-1781) Fix yanking with dollar motion
* [VIM-1772](https://youtrack.jetbrains.com/issue/VIM-1772) Fix yanking with `:y` command
* [VIM-1685](https://youtrack.jetbrains.com/issue/VIM-1685) Fix `ESC` for insert mode
* [VIM-1752](https://youtrack.jetbrains.com/issue/VIM-1752) Fix `ESC` for insert mode
* [VIM-1189](https://youtrack.jetbrains.com/issue/VIM-1189)
  [VIM-927](https://youtrack.jetbrains.com/issue/VIM-927)
  Fix mappings to black hole register
* [VIM-1804](https://youtrack.jetbrains.com/issue/VIM-1804) Exit insert move after toggling IdeaVim
* [VIM-1749](https://youtrack.jetbrains.com/issue/VIM-1749) Tag surround is finished on `>`
* [VIM-1801](https://youtrack.jetbrains.com/issue/VIM-1801) Fix j/k motions with inline hints
* [VIM-1800](https://youtrack.jetbrains.com/issue/VIM-1800) Improve ideamarks option
* [VIM-1819](https://youtrack.jetbrains.com/issue/VIM-1819) Fix execution of some rider actions
* [VIM-1604](https://youtrack.jetbrains.com/issue/VIM-1604) Add IdeaVim logo


## 0.53, 2019-08-07
* [VIM-1711](https://youtrack.jetbrains.com/issue/VIM-1711) Search is not triggered during surround action
* [VIM-1712](https://youtrack.jetbrains.com/issue/VIM-1712) Fix `Y` command for visual mode
* [VIM-1713](https://youtrack.jetbrains.com/issue/VIM-1713) Surround in visual mode put caret in correct position
* [VIM-1732](https://youtrack.jetbrains.com/issue/VIM-1732) Fix SO after enabling vim mode
* [VIM-1710](https://youtrack.jetbrains.com/issue/VIM-1710) Fix opening empty file with "relative number" enabled
* [VIM-1725](https://youtrack.jetbrains.com/issue/VIM-1725) Fix problems with Japanese language
* [VIM-1648](https://youtrack.jetbrains.com/issue/VIM-1648) Fix exception while substitute with conformation
* [VIM-1736](https://youtrack.jetbrains.com/issue/VIM-1736) Fix `` for ex panel
* [VIM-1739](https://youtrack.jetbrains.com/issue/VIM-1739) Fix full-width characters for ex pane

## 0.52, 2019-07-23

* Introduce [Select Mode](https://github.com/JetBrains/ideavim/wiki/Select-mode).


* Fixed `:only` command
* [VIM-1586](https://youtrack.jetbrains.com/issue/VIM-1586) Support `:shell` command
* [VIM-801](https://youtrack.jetbrains.com/issue/VIM-801) Support `:tabnext` and `:tabprevious` commands
* [VIM-1570](https://youtrack.jetbrains.com/issue/VIM-1570) Support `g<C-A>` and `g<C-X>` commands for visual mode
* [VIM-1119](https://youtrack.jetbrains.com/issue/VIM-1119) Fixed 'e' search offset
* [VIM-1587](https://youtrack.jetbrains.com/issue/VIM-1587) Fixed end-of-line multi line percent match in visual mode
* [VIM-1303](https://youtrack.jetbrains.com/issue/VIM-1303) Fixed "Changing color schemes doesn't change find input"
* [VIM-944](https://youtrack.jetbrains.com/issue/VIM-944) Fixed navigation with keypad arrows
* [VIM-1569](https://youtrack.jetbrains.com/issue/VIM-1569) Fixed surround plugin bug by `S<tag attr="attr">`
* [VIM-1012](https://youtrack.jetbrains.com/issue/VIM-1012) Fixed wrong tab selection after`:q`
* [VIM-1245](https://youtrack.jetbrains.com/issue/VIM-1245) Clear switcher list after`:q`
* [VIM-1425](https://youtrack.jetbrains.com/issue/VIM-1425) Correct `%` command
* [VIM-1521](https://youtrack.jetbrains.com/issue/VIM-1521) Support `commentary` extension
* [VIM-907](https://youtrack.jetbrains.com/issue/VIM-907) Fix `va(` command
* [VIM-1067](https://youtrack.jetbrains.com/issue/VIM-1067) Fix repeating of `A` command
* [VIM-1615](https://youtrack.jetbrains.com/issue/VIM-1615) Fix `set so=999` command and line "bouncing" with inlays
* [VIM-1630](https://youtrack.jetbrains.com/issue/VIM-1630) Support `:tabonly` command
* [VIM-607](https://youtrack.jetbrains.com/issue/VIM-607) Fix memory leaks
* [VIM-1546](https://youtrack.jetbrains.com/issue/VIM-1546) Storing TAB key as input
* [VIM-1231](https://youtrack.jetbrains.com/issue/VIM-1231) Get indent from PsiFile
* [VIM-1633](https://youtrack.jetbrains.com/issue/VIM-1633) Fixed sequential text object commands in visual mode
* [VIM-1105](https://youtrack.jetbrains.com/issue/VIM-1105) Added the `:command` command
* [VIM-1090](https://youtrack.jetbrains.com/issue/VIM-1090) Fixed tag motion with duplicate tags
* [VIM-1644](https://youtrack.jetbrains.com/issue/VIM-1644) Fixed repeat with visual mode
* Fixed invoking IDE actions instead of command line actions with same shortcuts
* [VIM-1550](https://youtrack.jetbrains.com/issue/VIM-1550) Fixed leaving command line mode on backspace
* Fix insert position of `<C-R>` in ex commands
* Command line editing caret shape and insert digraph/register feedback
* [VIM-1419](https://youtrack.jetbrains.com/issue/VIM-1419),
  [VIM-1493](https://youtrack.jetbrains.com/issue/VIM-1493) Correctly set focus when handling cmode mapping
* Fix incorrect handling of subsequent key strokes after ex command line loses focus
* [VIM-1240](https://youtrack.jetbrains.com/issue/VIM-1240) Improve UI of ex command line and output panel
* [VIM-1485](https://youtrack.jetbrains.com/issue/VIM-1485) Remove incorrect gap between ex command line label and text
* [VIM-1496](https://youtrack.jetbrains.com/issue/VIM-1496) Fix focus for Recent Files action
* [VIM-1275](https://youtrack.jetbrains.com/issue/VIM-1275) "Change In Brackets" for string
* [VIM-941](https://youtrack.jetbrains.com/issue/VIM-941) Fix tab for visual block mode
* [VIM-1002](https://youtrack.jetbrains.com/issue/VIM-1002) Fix dot command for tab
* [VIM-1426](https://youtrack.jetbrains.com/issue/VIM-1426) Correct `%` command
* [VIM-1655](https://youtrack.jetbrains.com/issue/VIM-1655) Deleted word should is not yanked with Ctrl-W in insert mode
* [VIM-1031](https://youtrack.jetbrains.com/issue/VIM-1031),
  [VIM-1389](https://youtrack.jetbrains.com/issue/VIM-1389),
  [VIM-1666](https://youtrack.jetbrains.com/issue/VIM-1666) Fix `<BS>` for digraphs
* [VIM-1628](https://youtrack.jetbrains.com/issue/VIM-1628) Fix dead keys for JBR11
* [VIM-1061](https://youtrack.jetbrains.com/issue/VIM-1061) Fix `^K` for digraphs
* [VIM-437](https://youtrack.jetbrains.com/issue/VIM-437) Support `keymode` option
* [VIM-274](https://youtrack.jetbrains.com/issue/VIM-274) Enter select mode for refactoring
* [VIM-510](https://youtrack.jetbrains.com/issue/VIM-510) Support `Extend Selection` for visual mode
* [VIM-606](https://youtrack.jetbrains.com/issue/VIM-606) Fix select text with mouse in insert mode
* [VIM-800](https://youtrack.jetbrains.com/issue/VIM-800) Fix surround with live template
* [VIM-1013](https://youtrack.jetbrains.com/issue/VIM-1013) Fix reformat code on selection
* [VIM-1214](https://youtrack.jetbrains.com/issue/VIM-1214) Fix insert text to empty row
* [VIM-1452](https://youtrack.jetbrains.com/issue/VIM-1452) Fix reselect visual block
* [VIM-1497](https://youtrack.jetbrains.com/issue/VIM-1497) Fix rename variable action
* [VIM-1541](https://youtrack.jetbrains.com/issue/VIM-1541) Fix visual block mode problems
* [VIM-1619](https://youtrack.jetbrains.com/issue/VIM-1619) Extract method for visual mode
* [VIM-1616](https://youtrack.jetbrains.com/issue/VIM-1616) `I` with multicaret works correctly
* [VIM-1631](https://youtrack.jetbrains.com/issue/VIM-1631) Fix visual block for tab character
* [VIM-1649](https://youtrack.jetbrains.com/issue/VIM-1649) Type variable for surround live template
* [VIM-1654](https://youtrack.jetbrains.com/issue/VIM-1654) Fix NPE while indent in visual block mode
* [VIM-1657](https://youtrack.jetbrains.com/issue/VIM-1657) Fix vim repeat in visual block
* [VIM-1659](https://youtrack.jetbrains.com/issue/VIM-1658) Fix selection on empty line
* [VIM-1473](https://youtrack.jetbrains.com/issue/VIM-1473) Yanked lines are not handled as block
  selection when clipboard is used
* [VIM-714](https://youtrack.jetbrains.com/issue/VIM-714) Fixed problems with caret position by vertical movement
* [VIM-635](https://youtrack.jetbrains.com/issue/VIM-635) Supported `gn` commands
* [VIM-1535](https://youtrack.jetbrains.com/issue/VIM-1535) Use same text attributes and highlight layer as IntelliJ's own Find command
* [VIM-1413](https://youtrack.jetbrains.com/issue/VIM-1413) Fix `smartcase` option being ignored in incremental search
* Fix incremental search not matching with trailing options, e.g. `/Foo/+1`
* Move the current line as well as scrolling during incremental search
* [VIM-128](https://youtrack.jetbrains.com/issue/VIM-128) Fix `:substitute` not respecting `ignorecase` and `smartcase` options
* Fix next/previous search commands not respecting `smartcase` override
* Search highlights are updated when `ignorecase`, `smartcase` and `hlsearch` options are updated, and when plugin is disabled
* Incremental search highlights all matches in file, not just first
* Added incremental search highlights for `:substitute` command
* Fix exception when trying to highlight last CR in file
* Improve behavior of `<BS>` in command line entry
* [VIM-1626](https://youtrack.jetbrains.com/issue/VIM-1626) Add `ideajoin` option
* [VIM-959](https://youtrack.jetbrains.com/issue/VIM-959) Add `ideamarks` option
* [VIM-608](https://youtrack.jetbrains.com/issue/VIM-608) Automatic upload files on explicit save
* [VIM-1548](https://youtrack.jetbrains.com/issue/VIM-1548) Respect editor settings about tabs and spaces
* [VIM-1682](https://youtrack.jetbrains.com/issue/VIM-1682) Fix backward search with OR
* [VIM-752](https://youtrack.jetbrains.com/issue/VIM-752) Enter finishes template in normal mode
* [VIM-1668](https://youtrack.jetbrains.com/issue/VIM-1668) Fix smart step into
* [VIM-1697](https://youtrack.jetbrains.com/issue/VIM-1697) Fix wrong search with tab characters
* [VIM-1700](https://youtrack.jetbrains.com/issue/VIM-1700) Fix wrong search with tab characters
* [VIM-1698](https://youtrack.jetbrains.com/issue/VIM-1698) Paste doesn't clear clipboard
* [VIM-1359](https://youtrack.jetbrains.com/issue/VIM-1359) Fix behavior of i_CTRL-W action

## 0.51, 2019-02-12

* [VIM-1558](https://youtrack.jetbrains.com/issue/VIM-1558) Fixed scrolling for code with block inlays in Rider 2018.3 
* [VIM-1187](https://youtrack.jetbrains.com/issue/VIM-1187) Improved performance of `set relativelinenumber` on large files
* [VIM-620](https://youtrack.jetbrains.com/issue/VIM-620) Fixed handling `<C-O>` and `<Esc>` in Insert and Replace modes
* [VIM-798](https://youtrack.jetbrains.com/issue/VIM-798) Allow arrow keys for window navigation commands


## 0.50, 2018-10-18

Moved "Vim Emulation" settings into "File | Settings | Vim Emulation". Support
for vim-multiple-cursors commands `<A-n>`, `<A-x>`, `<A-p>`, `g<A-n>` (put `set
multiple-cursors` into your ~/.ideavimrc to enable it). Support for running
Vim commands for multiple cursors. Various bug fixes.

* [VIM-634](https://youtrack.jetbrains.com/issue/VIM-634) Support for vim-multiple-cursors commands `<A-n>`, `<A-x>`, `<A-p>`, `g<A-n>`
* [VIM-780](https://youtrack.jetbrains.com/issue/VIM-780) Support for running Vim commands for multiple cursors
* [VIM-176](https://youtrack.jetbrains.com/issue/VIM-176) Fixed arrow key navigation in Run/Debug tool windows
* [VIM-339](https://youtrack.jetbrains.com/issue/VIM-339) Fixed `<Esc>` in diff windows
* [VIM-862](https://youtrack.jetbrains.com/issue/VIM-862) Allow `:action` to work in visual mode
* [VIM-1110](https://youtrack.jetbrains.com/issue/VIM-1110) Put the caret in correct place after `I` in visual block mode
* [VIM-1329](https://youtrack.jetbrains.com/issue/VIM-1329) Request focus reliably for Ex entry and output panels
* [VIM-1368](https://youtrack.jetbrains.com/issue/VIM-1368) Wait for focus reliably before running an `:action`
* [VIM-1379](https://youtrack.jetbrains.com/issue/VIM-1379) Fixed `I` for short lines in visual block mode
* [VIM-1380](https://youtrack.jetbrains.com/issue/VIM-1380) Fixed `cw` with count at the end of a word
* [VIM-1404](https://youtrack.jetbrains.com/issue/VIM-1404) Fixed the ability to use `:e#` when editor tabs are hidden
* [VIM-1431](https://youtrack.jetbrains.com/issue/VIM-1431) Fixed pasting text into the empty document
* [VIM-1427](https://youtrack.jetbrains.com/issue/VIM-1427) Added the support for count to the `it` and `at` motions
* [VIM-1287](https://youtrack.jetbrains.com/issue/VIM-1287) Fixed `i(` actions inside string literals
* [VIM-1317](https://youtrack.jetbrains.com/issue/VIM-1317) Don't run Undo/Redo inside write actions
* [VIM-1366](https://youtrack.jetbrains.com/issue/VIM-1366) Don't wrap a secondary event loop for `input()` into a write action
* [VIM-1274](https://youtrack.jetbrains.com/issue/VIM-1274) Correctly process escaping when `smartcase` is on


## 0.49, 2017-12-12

Enabled zero-latency typing for Vim emulation. Added support for `iskeyword` option. Various bug fixes.

* [VIM-1254](https://youtrack.jetbrains.com/issue/VIM-1254) Enable zero-latency typing for Vim emulation
* [VIM-1367](https://youtrack.jetbrains.com/issue/VIM-1367) Support `iskeyword` option
* [VIM-523](https://youtrack.jetbrains.com/issue/VIM-523) Fixed global mark remembering only the line number

## 0.48, 2017-01-15

A bugfix release.

Bug fixes:

* [VIM-1205](https://youtrack.jetbrains.com/issue/VIM-1205) Don't move key handling into separate event for raw handlers
* [VIM-1216](https://youtrack.jetbrains.com/issue/VIM-1216) Fixed `.` resetting the last find movement while repeating change that also uses movement

Features:

* Support for zero-latency rendering


## 0.47, 2016-10-19

A bugfix release.

Bug fixes:

* VIM-1098 Don't start visual selection when mouse click was actually drag over single character
* VIM-1190 Fixed exception "Write access is allowed from write-safe contexts only"


## 0.46, 2016-07-07

Added `incsearch` option for incremental search. Added support for `it` and
`at` tag block selection. Added `vim-surround` commands `ys`, `cs`, `ds`,
`S`. Various bug fixes.

Features:

* VIM-769 Added `vim-surround` commands `ys`, `cs`, `ds`, `S`
* VIM-264 Added tag block selection
* VIM-271 Added `incsearch` option for showing search results while typing
* VIM-217 Added support for `={motion}` formatting command

Bug fixes:

* VIM-796 Fixed focus issues with `:action` command
* VIM-581 Fixed use of special registers `0`-`9` and `-` in delete commands
* VIM-965 Fixed exception in `[m` in some file types
* VIM-564 Fixed `g_` move to go to the current line
* VIM-964 Fixed marks behavior when the whole line got deleted
* VIM-259 Move caret to the line beginning after `==`
* VIM-246 Fixed `{count}==` formatting
* VIM-287 Fixed insert new line before and after folds
* VIM-139 Focus on current search and use modal confirmation for `:s///gc`
* VIM-843 Don't highlight search results after restart
* VIM-1126 Fixed warning about modifying shortcuts of global actions for 2016.2


## 0.44, 2015-11-02

A bugfix release.


* VIM-1040 Fixed typing keys in completion menus and typing with the
  plugin disabled


## 0.43, 2015-11-02

A bugfix release.

* VIM-1039 Fixed running the plugin with Java 6


## 0.42, 2015-11-01

This release is compatible with IntelliJ 15+ and other IDEs based on the
IntelliJ platform branch 143+.

* VIM-970 Fixed move commands in read-only files


## 0.41, 2015-06-10

A bugfix release.

* VIM-957 Fixed plugin version 0.40 is not compatible with IDEs other than
  IntelliJ


## 0.40, 2015-06-09

Added support for `mapleader`. Support comments in `%` brace matching. Various
bug fixes.

Features:

* VIM-650 Added support for `mapleader`
* VIM-932 Support comments in `%` brace matching

Bug fixes:

* VIM-586 Invoke Vim shortcuts handler later to restore the sequence of input
  events
* VIM-838 `J` shouldn't add whitespace if there is a trailing space
* VIM-855 Fixed regexp character class problem
* VIM-210 Fix focus issues with the Ex panel and splits
* VIM-575 Don't change cursor position of other splits in visual mode
* VIM-864 Fixed visual marks getting changed during visual substitute
* VIM-856 Fixed regex look-behind problem
* VIM-868 Allow count on `gt` and `gT`
* VIM-700 Remapping `0` should still allow it to be entered in command count
* VIM-781 Fixed expanding visual block selection past empty lines
* VIM-845 Fixed `c` and `x` functionality for visual block selections
* VIM-930 Fixed editor focus issues after closing Ex entry box on Oracle Java 6


## 0.39, 2014-12-03

A bugfix release.

Bug fixes:

* VIM-848 Show line numbers if they are enabled in the settings and there is
  no `set number`
* VIM-702 Fix infinite loop on `s/$/\r/g`
* EA-63022 Don't update line numbers in the caret movement event listener


## 0.38, 2014-12-01

Added support for `number` and `relativenumber` options, `clipboard=unnamed`
option. Added `:action` and `:actionlist` commands for executing arbitrary
IDE actions. Various bug fixes.

Features:

* VIM-476 Added support for `clipboard=unnamed` option
* VIM-410 Added support for `relativenumber` option
* VIM-483 Added support for `number` option
* VIM-652 Added `:action` and `:actionlist` commands for executing arbitrary
  IDE actions

Bug fixes:

* VIM-818 Enable key repeat on Mac OS X every time it gets reset by the OS
* VIM-624 Deselect visual selection range on opening the Ex entry field
* VIM-511 Fixed editing offset after `<BS>` for `.` command
* VIM-792 Fixed line-wise and block-wise paste commands for `*` and `+`
  registers
* VIM-501 Fixed off-by-1 error in visual block-wise selection
* VIM-613 Fixed repeat after `d$`
* VIM-705 Fixed repeated multiline indent
* VIM-567 Fixed `:!` to allow running non-filter commands
* VIM-536 Fixed `cc` on the second-to-last line
* VIM-515 Fixed `cW` command detecting end-of-word incorrectly
* VIM-794 Fixed NCDFE related to 'number' in IDEs other than IntelliJ
* VIM-771 Fix semicolon repeat for 'till char' motion
* VIM-723 Fix pasting to an empty line


## 0.37, 2014-10-15

A bugfix release.

Bug fixes:

* VIM-784 Fixed visual line selection where the start of the selection range
  was greater than its end
* VIM-407 Fixed `>>` to work if a line contains only one character


## 0.36, 2014-10-14

Added support for common window splitting and navigation commands. Various bug
fixes.

Features:

* VIM-171 Window `<C-W>` commands: split, close, next/previous windows,
  left/right/up/down windows
* VIM-265 Window `:split` and `:vsplit` commands

Bug fixes:

* VIM-632 Restored visual block mode that was broken due to multiple carets support
* VIM-770 Close the current tab on `:quit` instead of all tabs with the current
  file
* VIM-569 Fixed `<C-W>` when the caret is at the end of a line


## 0.35, 2014-05-15

The `~/.vimrc` initialization file is no longer read by default, use
`~/.ideavimrc` instead.

Features:

* VIM-690 Read initialization commands only from `~/.ideavimrc`

Bug fixes:

* VIM-676 Handle control characters in `.ideavimrc` as pressed, not typed
  keystrokes
* VIM-679 Parse characters less than U+0020 as `<C-$CHAR>`
* VIM-683 Allow `<C-PageUp>`/`<C-PagDown>` to be used outside of Vim emulation
* VIM-646 Don't update the visual selection if a command moves the caret and exits
  the visual mode
* VIM-213 Use `'<` and `'>` marks for saving and restoring the last visual
  selection


## 0.34, 2014-04-29

A bugfix release.

Bug fixes:

* VIM-674 Don't handle `<Tab>` in Insert mode in Vim emulation
* VIM-672 Ignore mappings that contain `<Plug>` and `<SID>`
* VIM-670 First character of a recursive mapping shouldn't be mapped again
* VIM-666 Support `<Bar>` in Vim key notation
* VIM-666 Ignore characters after `|` in `:map` commands
* VIM-667 Ignore potentially nested lines of .vimrc based on leading whitespace


## 0.33, 2014-04-28

Added support for `:map` key mapping commands. New keyboard shortcuts handler
that doesn't require a separate keymap for Vim emulation. Added support for
`:source` and `:sort` commands.

Features:

* VIM-288 Support for `:map` key mapping commands
* VIM-543 Allow granular enable/disable of Vim shortcut keys
* VIM-643 Support for `:source` command
* VIM-439 Support for `:sort` command

Bug fixes:

* VIM-528 Search and replace with grouping no longer works
* VIM-281 Don't disable global reformat code action for Vim emulation


## 0.32, 2013-11-15

Fixed API compatibility with IntelliJ platform builds 132.1052+.


## 0.31, 2013-11-12

A bugfix release.

Bug fixes:

* VIM-582 Fixed line comment and reformat commands with no visual selection


## 0.30, 2013-11-11

Added support for a separate `.ideavimrc` config file. Fixed long-standing
issues with merged undo/redo commands and `<Esc>` during code completion.
Various bug fixes.

Features:

* VIM-425 Read config from .ideavimrc if available

Bug fixes:

* VIM-98 Invoke actions in separate commands for better undo/redo
* VIM-193 Launch Vim action handler for `<Esc>` in completion windows
* VIM-440 Fixed `:e` open file dialog
* VIM-550 `:put` creates a new line
* VIM-551 Argument of `:put` is optional
* Fixed several reported exceptions


## 0.29, 2013-05-15

A bugfix release.

Bug fixes:

* VIM-482 Fixed repeat buffer limits
* VIM-91 Enable normal `<Enter>` handling for one-line editors
* VIM-121 Don't move cursor while scrolling


## 0.28, 2013-04-06

A bugfix release.

Bug fixes:

* VIM-478 Fixed reconfigure Vim keymap for user-defined base keymaps
* VIM-479 Don't try to activate insert mode for diff view


## 0.27, 2013-04-03

New Vim keymap generator creates better keymaps, especially for Mac OS X.
Restart after reconfiguring the keymap is no longer required.

Features:

* VIM-92 Better Vim keymaps for Mac OS X
* VIM-286 Ask if the plugin should enable repeating keys in Mac OS X

Bug fixes:

* VIM-42 Fixed code completion for the `.` command
* VIM-421 Fixed `cw` on the last character in line
* VIM-419 Fixed resetting cursor position after 'gt' and 'gT'
* VIM-233 Fixed code completion for edits in visual block mode
* VIM-404 Fixed `O` command at the first line
* VIM-472 Fixed right selection in visual mode to be one char more
* Fixed command window font size to match editor font size


## 0.26, 2012-12-26

Added support for paste in the command mode: from a register using `<C-R>`,
from the clipboard using `<S-Insert>` or `<M-V>`. Added support for the last
change position mark (the dot `.` mark). New shortcuts for Go to declaration
`<C-]>` and Navigate back `<C-T>`. Various bug fixes.

Features:

* VIM-262 Support for paste from register in command mode
* VIM-214 Key bindings for paste into command line
* VIM-43 Added support for the last change position mark
* VIM-177 Added `<C-]>` and `<C-T>` to the keymap

Bug fixes:

* VIM-302 Fixed tab switching order for `gt` and `gT`


## 0.25, 2012-12-19

A bugfix release.

* VIM-400 Fixed saving characters with key modifiers in plugin settings
* VIM-319 Fixed saving plugin settings when registers contain the null
  character


## 0.24, 2012-12-03

Added Vim string object selection motions (see help topics `v_i"`, `v_a"`).
Various bug fixes.

Features:

* VIM-132 String object selection motions

Bug fixes:

* VIM-393 Fixed restoring editor state after invalid arguments with pending
  operators
* VIM-244 Fixed `dl` for the last character in line
* VIM-394 Fixed `daw` for first and last words with no space at the right/left
  in the current line
* VIM-296 Fixed `cc` at the last line
* VIM-392 Fixed change action at the last char in word for non-word motions
* VIM-390 Fixed paste a single line at the last line
* VIM-325 External web help for Vim
* VIM-300 Fixed `cw` at the last char of a word before next word without
  whitespace
* VIM-200 Fixed `cw` at the last character of a word
* VIM-105 Fixed `w` motion for the last word in line
* VIM-223 Fixed AE: BaseCodeCompletionAction.actionPerformed
* VIM-331 Fixed word bounds in `w` motion for extended latin letters
* Fixed `w` motion to stop at empty line
* VIM-312 Fixed range and caret position after `dw` on the last single-word
  line, `w` command argument for the last word in file
* Fixed `w` motion at the last word
* VIM-85 Bug fix for gi behavior
* Always move cursor at the beginning of the deleted range
* VIM-275 Fixed edge cases for `i{` motion
* VIM-314 Made `i{` motion characterwise, not linewise/characterwise in visual
  mode
* VIM-326 Fixed IOOBE in delete inner block motion inside string literals
* VIM-157 Fixed regression in moving the cursor after `~`


## 0.23.115, 2012-11-14

A bugfix release.

* VIM-318 Fixed executing editor commands for editors not bound to a project
* VIM-321 Fixed IOOBE in delete empty range
* VIM-112 Delete a single previous word with <C-W> in insert mode, not all inserted words


## 0.23.111, 2012-11-12

A bugfix release.

* Register action for 'iW' selection
* Vim compatible regexp substitutions for '\n' and '\r'
* Index of supported commands covered with tests
* VIM-276 T and F motions are exclusive, not inclusive
* VIM-289 Fixed regexp substitute when the substitution contained newlines
* VIM-185 Fixed NPE in KeyHandler.handleKey()
* VIM-226 Added tests for the bug fixed together with VIM-146
* VIM-146 Fixed handling of '$' in search and substitute commands
* VIM-198 Fixed indexing bug in offset normalization
* VIM-311 Test for single command sub-mode of insert mode
* EA-33193 Fixed access to context data from different Swing events
* Fixed command handling when motion expected, but another type of argument
  found


## 0.23.93, 2012-03-21

A bugfix release. Vim.xml was fixed to use Command+C, Command+V on Mac OS.
Unfortunately you need to update Vim.xml manually this time.

...


Previous Releases
-----------------

... from 0.8.4
Bug Fixes
- The Escape key is passed up to IDEA if not used by VIM first. This fix solves
  minor issues such as not being able to clear highlighted text using the
  Ctrl-Shift-F7, for example.
- :quit command now works in all forms (e.g. :q, :qu, :qui, :quit).
- Performing a change command while in visual mode now properly terminates
  visual mode.
- Fixed internal error caused when trying to use visual mode with IDEA's
  "column mode".

0.8.3 from 0.8.2
Bug Fixes
- After a fresh install it is possible to get a NPE when loading the first
  project. Now fixed.
- Fixed :class and :find. These were also broken by the focus fix in 0.7.2.
- Fixed * and # commands on one letter words.
- Fixed * and # commands on last word of line with trailing punctuation.
- Fixed b and e commands when trying to move to first or last word of file and
  the first or last character of the file was punctuation.
- Fixed NullPointerException appearing in system log when viewing a .form file.
- Fixed extraneous characters getting added to a register during recording.
- Use file type's indent size instead of tab size for indenting text.
- Restore caret if plugin is disabled.
- Fixed ability to delete blank line at end of files.

0.8.2 from 0.8.1
- Fixed typo in plugin.xml for new 'since-build'

0.8.1 from 0.8.0
Bug Fixes
- Updated to show up in the plugin list for Pallada.
- Fixed NullPointerException when using the :qall, :q, or :wq commands.
- Fixed the :edit, :next, :previous, :argument, :first, and :last commands.
  These were broken by the focus fix in 0.7.2.

0.8.0 from 0.7.3
New Features
- Support for Pallada (IDEA 4.5)
- Support for the hlsearch option and the :nohlsearch command. Now when a
  search is done, all matching text is highlighted. The highlight attributes
  are based on the "General|Search result" color setting. (Not for 4.0.x)
- Support for aw, aW, iw, and iW while in visual mode or as arguments to the
  y, gu, gU, g~, c, d, and ! commands.
  
Bug Fixes
- e and E while on the last word of a file didn't work.
- b and B while on the first word of a file didn't work.

0.7.3 from 0.7.2

New Features
- Added support for digraphs. Currently you can use Ctrl-k {char1}{char2} to
  enter a special character. This works while in Insert/Replace mode, as an
  argument to the r, F, T, f, and t commands, or while entering an ex command.
  The :digraphs command has been added to display the currently supported
  digraphs. Certain special cases of the Ctrl-K {char1}{char2} sequence are not
  supported. This supports all two character digraphs as listed in RFC1345.
  This amounts to 1,338 digraphs! Ensure the file encoding can handle the
  characters you enter.
- Added support for the 'digraph' option. If set, digraphs may be entered using
  {char1} [BackSpace] {char2}. This works in Insert/Replace mode or while
  entering an ex command.
- Added support for Ctrl-v {digits}. This works while in Insert/Replace mode,
  as an argument to the r, F, T, f, and t commands, or while entering an ex
  command.
- A new Vim.xml keymap needs to be installed or Ctrl-K needs to be removed
  from all source control menus.

Bug Fixes
- Fixed backspace in ex entry. Deleting the first character was closing the ex
  entry window.

0.7.2 from 0.7.1

Bug Fixes
- Fixed c<motion and d<motion> exception if the motion was invalid.
- Fixed focus problem with : and / and ? commands.
- Fixed word motion on strings such as 1/2/3.
- Fixed <count><word motion> which didn't always match doing <count>
  independent <word motion> commands.
- Fixed <count>cw on strings such as 1/2/3.
- Fixed <count>dw which could delete <count> lines instead.
- The results of the :registers, :marks, and :set commands are now displayed
  properly. This "more" window hadn't been working for a while.
- Fixed cursor position when issuing the O command on the first line.
- The confirmation dialog used with the :s//c command now has a default button
  and mnemonics for all buttons.
- A space is now properly allowed between the range and the command in a :
  command such as :1,2 co 4

0.7.1 from 0.7.0

Bug Fixes
- Opening a non-text file resulted in some exceptions. This could happen when
  opening an image with the ImageViewer plugin.
- Better handling of trying to edit a VCS controlled read-only file.
- Properly handle multiple < or > in the :> and :< commands.
- Fixed an exception and assertions when reopening a project.
- Fixed cursor position problem when issuing a c<motion> command that changed
  text up to the end of line.
- Using the C command on an empty file caused an error.
- Changing the last word on the last line leaves cursor correctly.

0.7.0 from 0.6.5

New Features
- Highlighting lines of code by clicking and/or dragging in the line number area
  now leaves you in visual line mode.
- Undoing all changes in a file now correctly marks the file as unchanged if it
  hasn't been saved in the meantime.
- All the :write commands (:w :wn :wN :wq) save just the one file now. To save
  all files use the :wall command.
- Enhanced the :e command. Support for :e# and :e <filename> have been added.
  :e# selects the previous tab. :e <filename> will search the entire project
  and open the first matching file. Relative paths are supported too. :e with
  no argument will still bring up the File Open dialog.
- Added support for the gP and gp commands.
- Added support for the z+ and z^ commands.
- Added :class command to bring up "Go To Class" dialog. If followed by a
  classname, open the corresponding Java file. Not in VIM.
- Added :symbol command to bring up "Go To Symbol" dialog. Not in VIM.
- Editors use block cursor for command mode and a vertical bar for
  insert/replace mode.
- Better support for split view editing.
- Text selection is reflected in all editors of a file.

Bug Fixes
- Under certain conditions, highlighting text left you in multiple layers of
  visual mode. This is now fixed.
- The gv command resulted in too much text being selected in many cases.
- The gv command now properly restores the cursor position.
- Fixed exception caused by using the :undo and :redo commands.
- Re-enabled all the :write related commands. Hopefully the deadlock has been
  solved.
- Fixed error referencing unknown class FileCloseAction.
- Fixed several exceptions related to edit fields in dialog boxes.
- Fixed some exceptions related to the undo manager.
- Status was not always show proper mode.
- r<Enter> now works as expected.
- Toggling between insert and replace mode wasn't working properly.
- The cursor wasn't always restored correctly after an undo.
- Yanking the last line and then putting it elsewhere sometimes resulted in the
  old and new line not having a newline between them.
- Repeating of o and O commands, including with count, works properly now.
- dw, dW, and d[w now act like d$ if deleting the last word of a line.
- cW now properly behaves like cE.

0.6.5 from 0.6.4

Support for Aurora build #1050 and higher.

0.6.4 from 0.6.3

Support for Aurora build #1035 and higher.

New Features
- Added support for {, }, '{, '}, `{, and `} commands (previous and next
  paragraph).

Bug Fixes
- Fixed cursor movement problem introduced in version 0.6.3.
- Fixed issues with visual ranges introduced in version 0.6.3.
- Fixed bug with cursor placement when clicking on a blank line.
- Triple clicking text now properly puts the user in Visual Line mode.

Clean-up
- Removed use of newly deprecated methods in Open API.
- Some basic code cleanup.

0.6.3 from 0.6.2

Support for Aurora build #992 and higher.

0.6.2 from 0.6.1

Repackaged to install as a zip directory instead of a jar file. This provides
better support for the new plugins repository.

0.6.1 from 0.6.0

Support for Aurora build #963.

Changed Features
- Removed the VIM icon from the toolbar. This was only used to display status
  messages. Now display status messages in the IDEA status bar.

Bug Unfixes
- Removed, again, support for :w related ex commands

0.6.0 from 0.4.1

Support for Aurora build #939. It may work with slightly older versions too.
This version will not work with IDEA 3.x. For IDEA 3.x you must use IdeaVim
versions prior to 0.6.0.

Bug Fixes
- Put back file saving for the :w related ex commands

0.4.1 from 0.4.0

Bug Fixes
- Fixed vim.xml for Windows. This file was getting deleted by Idea on Windows
  due to a mismatch in the case of the name.
- The O command now properly indents the new line.
- Fixed Null Pointer Exception when editing file templates.

Temporary Work-arounds
- Disabled the saving of files when using any of the :w related commands until
  a fix can be found for the dead-lock bug. ZZ and ZQ still save files.

0.4.0 from 0.3.2

New Features
- A VIM tool window has been added. This is used to show the current mode (if
  :set showmode is set) and any messages normally shown on the last line in
  VIM. To make this useful you should do the following:
  - Show the VIM tool window.
  - Make the VIM tool window docked.
  - Turn off auto-hide for the VIM tool window.
  - Shrink the tool window so just the window title is visible.
  - Do not move the VIM tool window to the left or right - leave on the bottom
    or top.
- Various error messages are now displayed in the new status bar.
- Added support for : register
- Added support for / register

New Commands
- Added support for q{register} command - macro recording.
- Added support for @{register} and @@ commands - playback register contents.
- Added support for :@{register}, :@@, and :@: - run register as command or
  repeat last :@ command.

New :set Options
- showmode is now supported.

Bug Fixes
- Hitting escape while entering a search string resulted in a search for the
  previous search string instead of doing nothing.
- The :registers command didn't display trailing newlines in a register
- Fixed focus problem if user hits escape in the find dialog after entering
  the :find command.
- All the search and substitute commands acted strangely if the text contained
  real tab characters. Tabs are now properly handled.
- gd and gD weren't working in read-only files.

0.3.2 from 0.3.1

New Commands
- Added support for {visual}!{filter}, !{motion}{filter}, and !!{filter}.
- Added support for [p, ]p, [P, ]P - put text but do not autoindent. Note -
  This plugin's support for putting text with or without proper indenting is
  reversed from VIM.

New Features
- Entering a count before the v or V command to start Visual mode is now
  supported.
- Repeating Visual commands is now supported.

Bug Fixes
- Now properly handle :0, :1, and :<negative> commands
- More problems with Visual mode - none of the visual change commands left
  you in insert mode after deleting the text and undo wouldn't put the text
  back.
- Fixed the handling of undo/redo with regard to text added to a file while not
  in insert mode. This can happen with the use of the Generate... menu for
  adding constructors, getters, etc. This also can happen when IDEA adds an
  import statement automatically. This also allows you to undo import
  optimizations!
- Doing a cw or cW when the cursor is already on the end of a word/WORD now
  correctly deletes only the last character of the word/WORD and not the next
  word too.
- gd and gD now properly save the jump location before moving to the
  declaration.
- z<Enter>, z-, and z. now move the cursor to the start of the line.
- Visual mode is now exited after issuing the = or gq command.
- The commands c% and d% where not removing the closing match as expected.
- The d{motion} command now becomes linewise when the motion covers more than
  one line and there is just whitespace before the start and after the end.
- Renamed some source files to avoid problems on case insensitive platforms.
- Entering a count for the . (repeat) command sometimes results in an internal
  error.
- Repeating an R command resulted in the text being inserted instead of
  overwriting old text. This now works properly.
- Issuing a p command when on the last line of a file pasted the line before
  the last line instead of after the last line.

0.3.1 from 0.3.0

New Commands
- Added support for [w, ]w, [b, and ]b. These move the cursor forward to start
  of next camel word, forward to end of next camel word, backward to start of
  previous camel word, and backward to end of previous camel word respectively.
  These are NOT in VIM but are very useful when working with mixed case method
  and variable names. Like their normal w, e, b, and ge counterparts, these may
  be used as operators for the c and d commands.
- :qall, :quitall, :wqall, and :xall - closes all editors.
- :wall - same as :write - save all files.
- :xit and :exit - same :wq - save files and close current editor.
- :close and :hide - same as :quit - close current editor.
- :only - Close all editors except the current editor.
- :display - same as :registers - display register contents.
- :undo - same as u - undo last change.
- :redo - same as Ctrl-R - redo last undone change.
- :wnext - save files and move to next editor.
- :wNext and :wprevious - save files and move to previous editor.

Changed Commands
- ZZ, ZQ, :q and :wq will not exit IDEA anymore

Bug Fixes
- Visual mode became unusable without doing a Ctrl-\ Ctrl-n command after each
  visual mode command. This unstable mode also caused undo to work improperly
  resulting in garbled text.
- Ex commands that take a count instead of a range (:next, :Next, etc.) were
  getting the current line number as the count instead of one.
- The == command can now be repeated with the . command.
- Backslashes (\) in the replace text of a :substitute command was not being
  handled correctly in all cases.

0.3.0 from 0.2.0

Redone Commands
- / and ? and all their variants are now supported properly, including offsets.
- n and N are now supported properly
- Ex command ranges now fully support searches
- :substitute command now fully supports all Vim style search and replaces

New Commands
- Added support for :set. Only a small number of options are supported.
- Load .vimrc or _vimrc from user's home directory. Only set commands are
  honored.
- Added support for *, #, g*, and g# - search for word under cursor.

Supported Set Options
- gdefault - Indicates of the global flag in on by default for the :substitute
  command.
- ignorecase - The default case sensitivity for searchs and substitutes.
- matchpairs - Specify the character pairs used by the % command
- more - Indicates whether 'more' is used or not for display windows
- scroll - Specifies the number of lines scrolled by the Ctrl-D and Ctrl-U
  commands. Set to zero for half page.
- selection - Specifies how the cursor can be moved at the ends of lines in
  Visual mode. It also controls whether the Visual mode selection is inclusive
  or exclusive.
- smartcase - Overrides ignorecase if set and pattern has uppercase characters.
- undolevels - Set to 0 for Vi style undo (1 level). Set to other number to
  specify how many levels of undo are supported per editor.
- visualbell - controls whether the plugin beeps or not.
- wrapscan - Determines is searches wrap around the start or end of the file.

0.2.0 from 0.1.1

New Commands
- Added support for Ctrl-U while in insert mode
- Added support for 0 Ctrl-D to remove all indent in current line
- Added support for F1 while in insert - exit insert and bring up help topics
- Added support for F1 while in normal mode - bring up help topics
- Added support for :promptfind - Brings up Search Dialog
- Added support for :promptrepl - Brings up Search/Replace Dialog
- Added real support for :substitute - search and replace
- Added support for :& - search and replace
- Added support for :~ - search and replace
- Added support for @: - repeat last Ex command
- Added support for :{range}!{filter} [arg] command - filter text
- Added support for :{range}!! command - repeat filter
- Added support for :marks - display marks
- Added support for :registers - display registers

Bug Fixes
- Using the '%' range in Ex commands ignored the first line
- Selecting a register for a command after using Ctrl-O in insert mode sent
  the user back to insert mode before they could enter the command.
- Many commands caused exceptions if the current file is empty.
- Let mouse clicks move cursor to end-of-line while in Insert or Replace mode.

Keymappings - Install new plugin.xml or manually add keymapping
- F1

0.1.1 from 0.1.0
- Fixed text of README file (NAME and VERSION weren't properly substituted)
- Fixed issue with pressing Enter when entering an Ex command (no more beep or
  IDEA error message)
- Fixed issue with pressing Backspace in the Ex command entry window when there
  are no characters. The beep is gone and the command entry is properly exited.
