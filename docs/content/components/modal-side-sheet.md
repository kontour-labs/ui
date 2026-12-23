# `ModalSideSheet`

A panel from the side that owns the screen until it is dealt with: filters, a detail, a
second level of something. It has a scrim behind it and holds the focus inside. It is
dismissed by a tap outside, by back, or by its own close button. On every platform it
can also be dragged towards its own edge. It follows the drag, and closes past half or
on a flick.

<!--compose-->
On iOS that drag is how back closes it: see
[Overlays](../overlays.md#back-and-dismissal).
<!--/compose-->

<!--sample:ModalSideSheetBasics-->
```kotlin
var open by remember { mutableStateOf(false) }

ModalSideSheet(
    visible = open,
    onDismissRequest = { open = false },
    side = SheetSide.End,
    // Given a back arrow, the sheet becomes a second level rather than a
    // dead end — the filters open, and closing them returns to the list.
    onBack = { open = false },
) {
    SheetHeader { +"Filters" }
    Column(
        modifier = Modifier.padding(horizontal = Theme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
    ) {
        Text("Only show routes that run in the next hour")
    }
}
```

<!--sample:ModalSideSheetBasics-->
```svelte
<script lang="ts">
	import { Button, ModalSideSheet, SheetHeader, Text } from '@kontour-labs/ui';

	let open = $state(false);
</script>

<Button onclick={() => (open = true)}>Filters</Button>

<!-- Given a back arrow, the sheet becomes a second level rather than a dead
     end: the filters open, and closing them returns to the list. -->
<ModalSideSheet bind:visible={open} side="end" onBack={() => (open = false)} paneTitle="Filters">
	<SheetHeader label="Filters" />
	<div style="padding-inline: var(--k-spacing-md)">
		<Text>Only show routes that run in the next hour</Text>
	</div>
</ModalSideSheet>
```

It is the wide-screen counterpart of [`ModalBottomSheet`](modal-bottom-sheet.md). On a
phone, use a bottom sheet: the content is near the thumb and the screen is taller than
it is wide. On a tablet or desktop the same sheet is a short letterbox across a very
wide window, and a side sheet fits the screen better. For a panel that shares the screen
with the page, use [`SideSheet`](side-sheet.md).

It is **flush to its side**, the top and the bottom, at one width, as
[`SideSheet`](side-sheet.md#one-width-flush-to-its-side) is. `ModalNavRail` is one of
these.

A `scrim` of `None` lets the page behind take pointer events and stops the sheet
trapping focus, but it is still an overlay in the `OverlayHost`, above everything in the
page. For a rail that belongs in the layout, use a `SideSheet`.

For destinations, use [`ModalNavRail`](modal-nav-rail.md), which has the same motion
with a navigation model attached. Don't build a sidebar from a sheet full of links.

---

## Accessibility

Pass **`paneTitle`**, for the same reason as on [`BottomSheet`](bottom-sheet.md). It has
no default here either.

`onBack` adds a labelled back button (`backLabel`), so the user does not have to rely on
the platform gesture. It shows that the sheet is a second level: filters open, and going
back returns to the list instead of closing everything.

<!--svelte-->
In Svelte the panel is a `role="dialog"`, and the page behind it is `inert` while
it is dimmed. Escape closes it.
<!--/svelte-->

`side` is `Start` or `End`, not left and right, so the sheet follows the layout
direction. A sheet pinned to the left would slide in from the wrong edge in Arabic.

At high contrast the panel takes an edge in `outline`, where otherwise its shadow is its
only boundary. The back button, a ghost, gains an outline of its own.

Under reduced motion the sheet fades in and out where it rests instead of sliding its
own width across the window, and the page behind it does not recede. `recedes` off keeps
the page still at every setting, for a map or a video behind the sheet, as a
[`ModalBottomSheet`](modal-bottom-sheet.md)'s does. A drag towards the sheet's own edge
is the exception: it carries the panel with the finger, and the rest of that close, or
the way back, slides with it.

<!--compose-->
A back swipe does the same.
<!--/compose-->
