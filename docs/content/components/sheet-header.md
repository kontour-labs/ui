# `SheetHeader`

The title row a sheet needs: a label, optional supporting text and actions. The
[`DragHandle`](drag-handle.md) above it is the sheet's, not the header's.

<!--sample:SheetHeaderBasics-->
```kotlin
SheetHeader(
    actions = {
        IconButton(
            icon = Tabler.Outline.Star,
            contentDescription = "Add to favourites",
            onClick = { save() },
        )
    },
) {
    +"Perth Underground"
    supporting { +"Platform 2 · Joondalup line" }
}
```

<!--sample:SheetHeaderBasics-->
```svelte
<script lang="ts">
	import { IconButton, SheetHeader } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';
</script>

<SheetHeader label="Perth Underground" supporting="Platform 2 · Joondalup line">
	{#snippet actions()}
		<IconButton icon={IconStar} aria-label="Add to favourites" onclick={save} />
	{/snippet}
</SheetHeader>
```

<!--compose-->
It takes a `ListItemScope`, as [`ListItem`](list-item.md) and [`TopBar`](top-bar.md) do,
so `+"Title"` and `supporting { … }` mean the same thing in all three. See
[`../dsls.md`](../dsls.md).
<!--/compose-->

<!--svelte-->
In Svelte it takes `label`, `supporting`, `leading` and `actions`, as `TopBar`
does, and the title and its supporting line can each be a snippet.
<!--/svelte-->

A peek anchor on the header, `sheetPeekAnchor`, tells a `peek` detent how tall to be.
The sheet measures what is anchored and does not take a number, so a two-line title
peeks taller than a one-line one without anybody computing it.

The title and its supporting line **start where the sheet's own content starts**.

---

## The space round it

**In a sheet, the header has the sheet's inset, 16dp, at the sides of what it draws and
below it, and the handle's band above.** That is 16dp from the sheet's side to the
title, from the icon's edge to the sheet's other side, and from the header's row to the
bottom of a sheet collapsed to it. Above, the drag handle's 24dp band is the header's
top padding, so the header adds none of its own there. The row starts at the band's
foot, with the handle in the middle of the band over it.

The inset is measured to what is drawn, not to what is laid out. A close button is a
48dp target round a 24dp icon, with 12dp of nothing above the icon. The header gives
that slack back by reaching up into the band, where nothing is drawn. The button keeps
all 48dp of its target, since the header is on top of the band.

**Inside the content's own scrolling list, that reach is cut off.** A list clips what it
draws at its top edge, which is the band's foot, so the top 12dp of a pressed or toggled
button's wash is missing there. Put the header above the list, in the sheet's column,
where it can draw into the band. Or, for a header that scrolls away with the page, lay
the list out 12dp taller, placed 12dp higher, with as much more top padding. It then
starts in the band, and the header sits where it was. Under a [floating
handle](bottom-sheet.md#draghandlefloats--content-to-the-sheets-edge-under-the-handle)
the content already starts at the sheet's edge and keeps clear of the handle itself, so
nothing is cut off.

Outside a sheet with a handle the header has the inset above as well as below.

**On a display whose corners are rounder than the sheet's, it moves in along the
corner.** An edge sheet's top corners are the display's own, about 55pt on an iPhone and
51dp on a newer Pixel, against the sheet's 34dp. With 16dp alone, the title's corner
would be 5dp from the curve. So the header, the handle's band above it and the sheet's
`header` move in by what the rounder corner cuts into its diagonal, 1 − 1/√2 of the
difference: 5dp at 51, 6dp at 55, and nothing at the floating sheet's 28 or the sheet's
own 34. Each side follows its own corner, and the band grows by the deeper of the two.

This is worked out once for a sheet, from the roundest corners it will have, and not on
every frame. A floating sheet that becomes an edge sheet as it rises therefore keeps the
same room all the way, and its detents do not move under the finger. Your own content
below the header keeps the sheet's own inset.

## Three sizes

There are the same three as a [`TopBar`](top-bar.md) has, with the same names.

| Style | Shape | For |
|---|---|---|
| `Small` | One line, title leading | The default; a panel over something |
| `Centred` | One line, title centred, or `Small` where it cannot be | A control on both sides, where a leading title reads off-balance |
| `Large` | Two lines: controls, then a large title | A sheet that is the destination: a whole trip, a form |

<!--compose-->
The parameter is `style`, a `SheetHeaderStyle`.
<!--/compose-->

<!--svelte-->
In Svelte the prop is `headerStyle`: `small`, `centred` or `large`.
<!--/svelte-->

`Centred` centres on the **header**, not on the room its controls left over. The two are
the same only when both sides are the same width, so centring in the room left would
move the title when the only control is a close button. The header's own padding counts
towards the centre too. It is wider at the start, where the title lines up with the
sheet's content.

**Only the title has to fit for it to be centred.** A supporting line under it is fitted
to the width the title is centred in, and ends in an ellipsis if it is longer. A title
that is itself too wide to sit in the middle without being squeezed is laid out
**exactly as `Small` lays it out**, against the leading edge, with its supporting line
in full. The title is centred on the header or not centred at all.

`Large` gives the title the full width, on a line of its own under the controls, so a
long title never truncates around a button. Unlike a large top bar, it does not collapse
on scroll: the sheet already answers that drag by moving between its detents, and two
things cannot respond to one gesture.

---

## A way back

`onBack` puts a back button at the leading end, as a [`TopBar`](top-bar.md)'s does. Use
it for a sheet that goes a step in, such as a list and then one of its items, and comes
back out without closing. `backLabel` is what a screen reader calls it, and `navigation`
leads with something else in its place.

<!--sample:SheetHeaderBack-->
```kotlin
// One sheet, two steps: the list, then one of its items.
var stop by remember { mutableStateOf<String?>(null) }
SheetHeader(onBack = if (stop != null) ({ stop = null }) else null) {
    +(stop ?: "Stops nearby")
}
```

<!--sample:SheetHeaderBack-->
```svelte
<script lang="ts">
	import { SheetHeader } from '@kontour-labs/ui';

	// One sheet, two steps: the list, then one of its items.
	let stop = $state<string>();
</script>

<SheetHeader label={stop ?? 'Stops nearby'} onBack={stop ? () => (stop = undefined) : undefined} />
```

Its icon is as far in from the leading side as the close button's is from the trailing
one, and the title follows it. A `Large` title stays in line with the sheet's content
under it, whatever the row above leads with.

---

## Accessibility

The title is marked as a heading, so a screen reader can jump to it in a long sheet.

The close button carries `closeLabel`, and `onClose` defaults to closing the enclosing
sheet, so the caller does not have to wire it. **Pass an `onClose` of `null` for no
close button**, on a sheet that cannot be closed from inside. Pair it with `dismissible`
off on the sheet itself, so the two agree.

<!--svelte-->
In Svelte the button is there by itself only in a bottom sheet, with a hidden
detent to go to. In a side sheet give the header its `onClose`.
<!--/svelte-->

Actions are ordinary buttons and need a name of their own when they are icons.

At high contrast the close button, a ghost, gains an outline in the colour of its glyph,
and the title and supporting line take the enhanced scheme's colours. Nothing else about
the header changes.

Under reduced motion the close button keeps its tonal wash and does not shrink when
pressed. The default close hides the sheet by the sheet's own rule, which under reduced
motion is a fade where it rests.
