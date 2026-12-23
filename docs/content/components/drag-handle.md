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

**It is drawn, not draggable.** The whole sheet is already draggable. If only the handle
were, the user would have to hit a target 4dp tall.

A screen reader does resize the sheet with it, since it cannot perform a drag, so the
handle is not marked decorative. It widens slightly on hover and under a press, which is
the one hint a pointer user gets that a sheet is draggable.

**Its band is all of the content's top padding.** In a sheet the handle sits in the
middle of a 24dp band, and nothing under it adds more: a `SheetHeader` starts at the
band's foot. The sides and the bottom have the sheet's inset, 16dp. On a display whose
corners are rounder than the sheet's, the band is taller by what the corner cuts in,
with the handle still in its middle: see [the
header's](sheet-header.md#the-space-round-it).

`BottomSheet` and `ModalBottomSheet` draw one by default and take a `dragHandle` slot to
replace or remove it. [Sheets](sheets.md) covers the detents, the nested scrolling and
the rest.

---

## Accessibility

<!--compose-->
The handle is the sheet's resize control for anyone not using the gesture. It carries
`expand` and `collapse` as **semantic actions** wired to the sheet state, so the detents
are reachable from a screen reader's actions rotor.
<!--/compose-->

<!--svelte-->
In Svelte the handle is a button, the sheet's resize control for anyone not using the
gesture. Pressed by a screen reader it makes the sheet taller, and at its tallest
shorter again. On a sheet with one size it closes it, where the reader may.
<!--/svelte-->

**And from the keyboard.** On a sheet given more than one size to open to, the handle is
a Tab stop with a ring round the bar. Up and Page Up take the sheet to the next taller
detent, Down and Page Down to the next shorter, Home to the tallest and End to the
shortest. None of them hides the sheet. A sheet with one size has nothing for the keys
to do, and its handle takes no focus.

<!--compose-->
Its `contentDescription` tracks the current detent: `Theme.strings.collapseSheet` when
the sheet is at its last detent, `expandSheet` otherwise.
<!--/compose-->

<!--svelte-->
In Svelte its name follows the sheet: `collapseLabel` when it is at its tallest,
and `expandLabel` otherwise.
<!--/svelte-->

A `dragHandle` of `null` removes it. Do that only with `draggable` off, where a handle
would advertise a gesture the sheet does not have. Anywhere else it also takes away the
way to resize the sheet without a gesture.

At high contrast the bar is drawn in the enhanced scheme's colours at the same size.
Nothing else about it changes.

Under reduced motion the bar still widens under a pointer or a finger, over a short
tween with no overshoot. Expanded or collapsed from the handle, the sheet is at its new
detent at once instead of sliding there.
