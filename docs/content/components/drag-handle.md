# `DragHandle`

The grab bar at the top of a sheet.

<!--sample:DragHandleBasics-->
```kotlin
val sheet = rememberSheetState(
    detents = listOf(SheetDetent.peek(140.dp), SheetDetent.Expanded),
    initialDetent = SheetDetent.peek(140.dp),
)

// Every sheet draws one already. Pass `dragHandle` only to replace it, or
// `null` to take it away — a sheet with `draggable = false` should not
// advertise a gesture it does not have.
BottomSheet(state = sheet, dragHandle = { DragHandle(state = sheet) }) {
    SheetHeader(modifier = Modifier.sheetPeekAnchor()) { +"Perth Underground" }
    Departures()
}
```

<!--sample:DragHandleBasics-->
```svelte
<script lang="ts">
	import { BottomSheet, DragHandle, SheetDetent, SheetHeader, sheetPeekAnchor, SheetState } from '@kontour-labs/ui';

	const sheet = new SheetState({ detents: [SheetDetent.peek(140), SheetDetent.expanded] });
</script>

<!-- Every sheet draws one already. Pass `dragHandle` only to replace it, or
     `null` to take it away: a sheet with `draggable={false}` should not
     advertise a gesture it does not have. -->
<BottomSheet state={sheet} paneTitle="Perth Underground">
	{#snippet dragHandle()}<DragHandle />{/snippet}
	<SheetHeader label="Perth Underground" {@attach sheetPeekAnchor(sheet)} />
	<Departures />
</BottomSheet>
```

**It is drawn, not draggable.** The whole sheet is already draggable, and a
handle that is the *only* draggable part makes a 4dp-tall target the user has to
hit.

It does resize the sheet for a screen reader, though, since a drag is not a
gesture one can perform, which is why it is not marked decorative. It widens slightly on hover and
under a press — the one hint a pointer user gets that a sheet is draggable at
all.

**Its band is the content's top padding, and all of it.** In a sheet the handle
sits in the middle of a 24dp band, and nothing under
it adds more: a `SheetHeader` starts at the band's foot. The
header used to add its own padding and its close button's empty space under the
band, reported as *"a fair bit of extra space between the top of the sheet header
… and the sheet handle"*. For a while the band was 16dp, the sheet's inset at the
sides, and the handle then sat on the content: *"the top of it looks a bit cramped
now"*. So the top has the handle's room, and the sides and the bottom have the sheet's
inset, 16dp. On a display whose corners are rounder
than the sheet's, the band is taller by what the corner cuts in, with the handle
still in its middle: see [the header's](sheet-header.md#the-space-round-it).

`BottomSheet` and `ModalBottomSheet` draw one by default and take a `dragHandle`
slot to replace or remove it. [Sheets](sheets.md) is where the detents, the
nested scrolling and the rest of the sheet story live.

---

## Accessibility

<!--compose-->
The handle is the sheet's resize control for anyone not using the gesture. It
carries `expand` and `collapse` as **semantic actions** wired to the sheet state,
so the detents are reachable from a screen reader's actions rotor.
<!--/compose-->

<!--svelte-->
In Svelte the handle is a button, the sheet's resize control for anyone not using
the gesture. Pressed by a screen reader it makes the sheet taller, and at its
tallest shorter again; on a sheet with one size it closes it, where the reader may.
<!--/svelte-->

**And from the keyboard.** On a sheet given more than one size to open to, the
handle is a Tab stop with a ring round the bar. Up and Page Up take the sheet to
the next taller detent, Down and Page Down to the next shorter, Home to the
tallest and End to the shortest. None of them hides the sheet. A sheet with one size has nothing for the keys to do,
and its handle takes no focus.

<!--compose-->
Its `contentDescription` tracks the current detent: `Theme.strings.collapseSheet`
when the sheet is at its last detent, `expandSheet` otherwise. A handle that
always announced "expand" would be lying half the time.
<!--/compose-->

<!--svelte-->
In Svelte its name follows the sheet: `collapseLabel` when it is at its tallest,
and `expandLabel` otherwise.
<!--/svelte-->

A `dragHandle` of `null` removes it. That is correct with `draggable` off — a
sheet should not advertise a gesture it does not have — and wrong in every other
case, because it takes the way to resize the sheet without a gesture away with it.

At high contrast the bar is drawn in the enhanced scheme's colours at the same
size; nothing else about it changes.

Under reduced motion the bar still widens under a pointer or a finger, over a
short tween with no overshoot. Expanded or collapsed from the handle, the sheet is
at its new detent at once instead of sliding there.
