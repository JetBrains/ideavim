# Clipboard

Have you ever had this situation: you do `"+yy`, close vim, hit `ctrl+v` in another app and it pastes nothing?

Most likely you didn't dig into what exactly was going on with the clipboard, and neither did I until I started working on IdeaVim.
Turns out it's way more complex than it looks and the number of combinations can give you a headache.

In this article I'll try to show what happens on every layer, from the operating system all the way up to vim registers.

Before we get to vim it's worth understanding what the operating system does, and that's not so trivial because every one of them does it differently. Hell, Linux does it differently depending on the display server.

## MacOS

The clipboard in the form we know today was first popularized by the Macintosh (you could count Apple Lisa or Xerox PARC
as earlier ancestors, but let's skip that).
The model Apple came up with is simple and has survived in a similar form to this day.
MacOS has one central pasteboard server that manages what's in the clipboard, and apps talk to it through the `NSPasteboard` class.
When app A wants to put something in the clipboard it calls `clearContents` to wipe the current clipboard first and then
`setString` to write the new data.
Simple as that

![Clipboard data flow on macOS](../images/clipboard/macos.svg)

## Windows

Windows works very similarly, the only difference is the naming of the system functions: `OpenClipboard`, `EmptyClipboard`,
`SetClipboardData` and finally `CloseClipboard`.

![Clipboard data flow on Windows](../images/clipboard/windows.svg)

To sum up, Windows and macOS keep the clipboard data directly in the system, so after you close an app
the clipboard content is still available to other apps.

## Linux/UNIX

Here it's not that easy anymore... This is where the real spaghetti begins, and I'm saying this as a Linux fan in general, but how
complex the clipboard is on Linux is truly terrifying.

### X11

#### The 80s

To understand how the clipboard evolved we have to go back to the 80s for a moment. Unix systems back then
were powerful servers (with the computing power of an Arduino) with lots of client terminals connected to them.
Such a terminal was running an X server, which is quite funny considering that it's the client connecting to a server, but
don't worry, it's not the last weird naming in this story.
It's the X server because it's the one sharing the screen and the keyboard, and the clients are the apps running on the computer in the server room, sending it
information about what to draw on the screen.

#### Clipboard flow

Because of this architecture apps don't store every change in the clipboard, they pass it along lazily.
(Windows and macOS can do that too, but there it's just an option and here the whole clipboard works like this)
The exact flow for two apps A and B looks like this:

1. A does ctrl-C
2. A calls `SetSelectionOwner(Clipboard)` - it tells the X server "Hey, I'm the clipboard owner now"
3. B does ctrl-V
4. B calls `ConvertSelection(Clipboard)`, so it asks for the data from the clipboard.
5. The X server sends `SelectionRequest` to app A, so it asks A for the clipboard data.
6. App A writes the data to B's window in the X server
7. App A sends `SelectionNotify` to app B to let it know that the clipboard data is ready
8. App B reads the data from the X server and pastes it

![Clipboard data flow on X11](../images/clipboard/x11.svg)

And this is only the beginning of the complexity... but a few problems already show up here.
What happens when A dies? Well, the clipboard stops working and the data is gone.

The second question you might have is why do we pass the Clipboard parameter to `SetSelectionOwner` and `ConvertSelection`?
Isn't it obvious that we're pasting from the clipboard?
Oh sweet summer child. If you don't come from the Linux world you may not know this, but X11 has two
kinds of clipboard: `CLIPBOARD` and `PRIMARY`.
`CLIPBOARD` works like the regular clipboard on Windows or macOS, we copy with ctrl-c and paste with ctrl-v.
`PRIMARY` on the other hand works on selection. You can paste the selected text into another app by clicking
the middle mouse button.

#### The war over ctrl-c

So X11 got PRIMARY, the one for selections... well, actually
At first it wasn't that obvious and different apps couldn't agree on what `PRIMARY` was for and what `CLIPBOARD` was for.
One camp wanted everything to go to `PRIMARY`: mouse selection, ctrl+c, middle click. The other camp wanted ctrl+c to go to `CLIPBOARD`.
Since the system doesn't care how we put data into the clipboard, this caused a lot of inconsistent behavior. In the first camp it was enough to select something else after ctrl+c and your clipboard was already overwritten.
In the end camp number 2 won and `PRIMARY` and `CLIPBOARD` were separated. In December 2000 it was written down in a freedesktop specification.

#### The closed app problem

Back to our problem, what happens when app A closes? The clipboard stops working and the data is gone.
To solve this we need a clipboard manager, an app that keeps its own copy of the data. The idea itself is old and was already described in ICCCM
(a document that says how apps in X11 should get along with each other).
The problem is that to track clipboard changes the clipboard manager had to take over the clipboard itself. That's why X11 got an extension called `XFixes` which, as the name suggests, fixes X11...
It doesn't save the data on its own, but it added an event for when the clipboard owner changes.
So every time app A says it's now the clipboard owner, the clipboard manager gets this event and reads the clipboard content from app A.
When app A dies the manager becomes the new clipboard owner (some do it right after the copy) and then app B gets the data from the manager and not from app A.
Remember how they made the clipboard architecture lazy so it wouldn't keep clipboard data in memory for no reason? Well, now they've slapped a patch on top of that.

![Clipboard data flow on X11 with a clipboard manager](../images/clipboard/x11-manager.svg)

### Wayland

At some point people decided that this X11 architecture with a server is, well, not the best fit for desktop computers. Who would guess?
So Kristian Høgsberg decided to design a new protocol, Wayland, which would get rid of the X11 pains.
One of the main differences is that Wayland has a compositor by default, which is the main program for displaying windows and managing what gets displayed.
The idea was simple: throw out the middleman and let the compositor be the server itself. On top of that Wayland focuses more on isolating apps, which affects our clipboard.

Now an app needs focus to paste something, without it the app won't even know what's in the clipboard, which also has its consequences... Another difference is how the data is passed between app A and B.
Previously in X11 the data landed on B's window in the X server, and in Wayland app B creates a pipe and passes one end of it through the compositor to app A, which writes the data into it.

![Clipboard data flow on Wayland](../images/clipboard/wayland.svg)

At first Wayland didn't have `PRIMARY` at all, it was officially bolted on only a few years later lol

#### The dead app

Wayland fixed the X11 pains, right? right?
Well, closed apps are still a problem. After app A closes there's no one to write to the pipe, so the data doesn't get passed.

So again someone has to manage the clipboard. Sometimes the compositor does it itself, e.g. Mutter in GNOME saves a copy and takes over the clipboard when app A dies.
And if it doesn't, we need an external app again. After every copy the clipboard manager grabs what was copied, and after A dies app B pastes from the clipboard manager.
But here too there was no information about clipboard changes. The clipboard manager runs in the background so it can't see them on its own, and that's why a separate protocol for managers was created (data-control). Kinda like XFixes but for Wayland and on steroids.

![Clipboard data flow on Wayland with a clipboard manager](../images/clipboard/wayland-manager.svg)

### XWayland

The coolest thing in all of software architecture is backward compatibility... And it's no different here.
Even though we have a new and shiny display protocol, there's still a bazillion apps written for X11.
So we need a bridge between these two worlds, and that's XWayland.
It's a full-blown X11 server which is itself a Wayland client. It only works one way, so you can run X11 apps on Wayland but not the other way around.
The clipboard however has to work both ways, and that's handled by the compositor, which moves the data between the X11 clipboard and the Wayland clipboard.

![Data flow from a Wayland app to an X11 app through XWayland](../images/clipboard/xwayland.svg)

## Vim

Now that we know how the clipboard works at the system level we can move on to the layer of vim itself.
First we'll explain copying and pasting without the system clipboard.

### Registers

The basis for remembering different pieces of text are registers. So basically named memory cells.
Some of them are for general use and are simply named with letters `a-Z` (an uppercase letter is the same register, it just appends to it instead of overwriting).

There are also more specialized registers like `":` with the last entered command, or `"_`, the black hole, where whatever falls in is gone for good.

But in the context of the clipboard we care the most about the `""` - `unnamed`, `"*` and `"+` registers.

- `unnamed` - by default this is where text copied by a yank lands, `yy`, `yw` etc. And text deleted by `d`, `c`...
- `"+` - the plus register, it's a window to the system CLIPBOARD
- `"*` - the star register, it's a window to the system PRIMARY (on macOS and Windows it works the same as plus)

With the default settings every yank goes to the unnamed register and `p` pastes from it.
Of course vim also lets us paste from the system clipboard with `"*p` and `"+p`.

So to sort it out: by default every yank and paste uses unnamed and doesn't care about the system clipboard unless we tell it to.

### clipboard options

We can however override this default behavior and use the system clipboard for yank and paste.

If we want to use CLIPBOARD we need to set `set clipboard^=unnamedplus`[^prepend], very intuitive, right?
The idea was that this name says we're replacing the default unnamed register with the plus register.
Now every yank will be written to both unnamed and plus, and pasting will be from plus. Deleting too, so a plain `dd` or `x` will overwrite your system clipboard. Star stays untouched, unless we set both at once with `set clipboard^=unnamed,unnamedplus`, then a yank will go there too.

`set clipboard^=unnamed` on the other hand will only sync the star register. Now this name seems even less intuitive, but historically it makes sense because `unnamed` is older than the plus register.

Just watch out for `autoselect`[^autoselect]: selected text then goes to `"*`, so combined with `unnamed` the next `p` will paste the selection and not what we copied.

### How does vim sync the system clipboard?

This is exactly what we needed the knowledge from the first chapter for, the one explaining how the clipboard works on different operating systems. Now let's see how vim deals with it.

And it gets even more complicated depending on which operating system we use and even which vim implementation (is it vim/nvim/IdeaVim).

#### Vim

Vim decided to call the system APIs natively to interact with the clipboard. (Although now you can also plug in your own clipboard provider and use external tools just like nvim)
Since vim decided to be one program that handles both the terminal and the system GUI windows, the downside is a whole lot of `#ifdef`s in the code depending on the platform it runs on.

The problem on X11 and Wayland is that without a clipboard manager the clipboard content won't survive closing the app.

#### Nvim

Nvim on the other hand runs an app installed on the given operating system to interact with the clipboard. For example on X11 it will run `xsel`, and if it's not there then `xclip`, on Wayland `wl-copy` and on macOS `pbcopy`. The problem here is that there's no guarantee that the app is installed on the given system. In that case nvim can still try OSC 52, which is copying through the terminal itself (as long as the terminal supports it and we haven't set the `clipboard` option), and if that fails too it will show the message `clipboard: No provider`

Here the clipboard will survive closing the app because nvim runs an external app which is responsible for holding the clipboard content.
On X11 `xsel` or `xclip` stays in the background as the clipboard owner. So the dead app problem didn't disappear, it just moved, because if we kill that process then without a clipboard manager the data is gone anyway.

## IdeaVim

My whole interest in the clipboard came from developing IdeaVim and the never-ending rabbit holes related to the clipboard.
Here the situation is further complicated by the layer of Java AWT (a library built into Java that programs use to talk to the system about windows, the keyboard and, well, the clipboard) and the IntelliJ platform itself.

And so it's not too easy, IdeaVim does one thing differently than vim. With `unnamedplus` on X11 a yank goes not only to plus but also to PRIMARY, so star doesn't stay untouched after all. Same thing the other way around, with `unnamed` a yank also goes to CLIPBOARD.

### Wayland: middle click pastes old text in another program

This problem affected the IDE running natively on Wayland and not through XWayland.
When you select text, the PRIMARY change is published to Mutter on the Wayland side, but it also has to be synced with the bridge to XWayland.
The problem is that when you select text quickly PRIMARY changes all the time, the IDE publishes every such change and the bridge from Wayland to X11 couldn't keep up and lost some of them. Because of that middle click in another app pasted old text.

The fix is to publish PRIMARY through `xclip`, so directly on the X11 side. X11 apps then see the new version directly, and for Wayland apps the text still goes through the bridge, just in the other direction, and that one happens to work. If someone doesn't have `xclip` installed we fall back to plain AWT.

At first there was also `wl-copy` as a plan B, but the whole IDE flickered on every selection change. Most likely because `wl-copy` was stealing focus for a moment, and as we already know, on Wayland there's no clipboard without focus. So it got kicked out.

### `"+p` sometimes did nothing on X11

When `p` pastes text from the system clipboard that was copied in another app, the platform waits 300ms for the list of available formats. If that app didn't respond in that time the platform considered the clipboard empty.
The solution was to add a plan B. We still ask the platform first, because its clipboard holds extra data, e.g. for imports, and only if there's no text there do we bypass it and query the X11 clipboard ourselves through AWT with a normal, longer timeout.

### `yy` turned into a characterwise yank

Vim can paste text in different forms - characterwise, blockwise and linewise.
But PRIMARY only holds the text itself without any information about the format, so we had to guess it. The heuristic is simple: if it ends with `\n` it's linewise and if not it's characterwise.
The problem is that PRIMARY could come back with its ending cut off. We copy the line `foo   \n`, only `foo` comes back and suddenly `p` pastes in the middle of a line instead of below it.
A plain `p` only broke like this with `unnamed` set in the `clipboard` option, because only then does it read from PRIMARY.
The solution is to save the format if it was us who copied the text in IdeaVim. It works as long as our text is still in the clipboard, because if we copy something in another app we're still left with guessing.

## Summary

The answer to the question from the beginning is now obvious. `"+yy` on Linux without a clipboard manager keeps the text only in the memory of vim itself and not in the system, so after closing it the other app has no one to ask for the copied text.

As you can see, the number of combinations and layers in which a simple copy paste can work is surprisingly complicated.
Because of that every architecture change has to take each of the possible scenarios into account.

I hope that after reading this article you'll have a better idea where the weird clipboard options and the weird clipboard behavior in different vim distributions come from.

Happy copying and pasting!

[^prepend]: Why `^=` and not `=`? Because `=` wipes the default values, e.g. `ideaput` in IdeaVim. And why not `+=`? Because on X11 the default value of this option in vim ends with `exclude:cons\|linux` and you can't add anything after `exclude:`, so you have to add it at the beginning. Nvim doesn't have this problem and `+=` works normally.

[^autoselect]: `set clipboard^=autoselect` puts the selected text into the star register and syncs it with the system PRIMARY. In vim with X11/Wayland clipboard support it's on by default, in the GUI the `a` flag in `guioptions` does this instead, and nvim doesn't support it at all.
