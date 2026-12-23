# `SelectableText`

<!--compose-->
<!--sample:SelectableTextBasics-->
```kotlin
SelectableText {
    Column(verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs)) {
        Text("Replacement buses", style = Theme.typography.titleMedium)
        Text("Midland line, Saturday 14 June, 6am to 10pm. Buses leave from stand 4.")
        Button(onClick = { plan() }) { +"Plan around it" }
    }
}
```

Lets the reader select and copy the text inside it. **Nothing in the library is
selectable until it is inside one.** Labels that light up under a stray drag make a
screen of controls feel broken, so you choose the regions that can be selected. Wrap
what is read, such as an article, a notice, an address, or an error someone will want
to paste into a message. Don't wrap the whole app.

**Use one region for a piece of reading, not one per paragraph.** A selection runs
across everything in its region and stops at the region's edge, so with a region per
paragraph a drag stops at every paragraph. Around a lazy list, wrap the list: a
selection then reaches as far as the list has composed, which is as far as the window
goes.

**Controls inside a region stay unselectable.** A drag across the notice above picks
up the title and the sentence and not "Plan around it". The same holds for every
control's label (buttons, chips, tabs, navigation destinations, a segmented control's
options, menu items, a stepper's value) and for any row with an `onClick`. A row
without one is content, and is selectable: people do copy a `KeyValueList` of a stop's
details.

**Redacted text is never selectable.** A placeholder bar keeps its string so that it
can measure like the real thing, and must not hand it over on copy.

To keep something else out, such as a live demo or a canvas that takes drags, wrap it
in Compose's own `DisableSelection`. The library does the same itself.

### Colours

The highlight is the accent at 35% and the handles are the accent. `KontourTheme`
provides both to every selection beneath it, so a selection in a paragraph and one in
a `TextField` beside it are the same colour. A subtree under `ProvideTokens` with
another scheme gets that scheme's accent.

### Copying on the web

⌘C and Ctrl+C copy through the browser's own copy event. Copy from the selection's
toolbar, or from a right-click menu, goes through Compose's web clipboard instead,
which does not reach the browser at the time of writing: [measured, and
why](../../building/testing.md#three-fixes-no-number-moved-all-three-reverted). On
Android, iOS and the desktop both go to the platform clipboard.
<!--/compose-->

<!--svelte-->
In Svelte there is no `SelectableText`, because words on a page can be selected
already. The library leaves out what isn't for reading: a control's label, anything
else that is pressed, and a placeholder's words inside [`Redacted`](redaction.md).
`KontourTheme` draws the highlight in the accent at 35%, in a field as well. To keep
something of your own out, give it `user-select: none`, and
`-webkit-user-select: none` for Safari.
<!--/svelte-->

---

## Accessibility

Being selectable changes nothing a screen reader reads: each `Text` is announced as it
was, and a control keeps its role. Selection is for a pointer and a keyboard. Screen
readers have their own ways to read and copy text.

On touch, a long press starts a selection and shows the platform's handles and
toolbar. With a mouse, a drag selects and a double-click selects a word. Both work
with the keyboard's copy shortcut once something is selected.

At high contrast the highlight is the enhanced scheme's accent at the same 35%
wash, and nothing else changes.

<!--compose-->
Its handles are in the solid accent.
<!--/compose-->

The library adds no animation to a selection, so reduced motion changes nothing.
