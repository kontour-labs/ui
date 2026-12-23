# `SideSheet`

A panel from the side that shares the screen with the page beside it: a filter rail
beside a list, an inspector beside a canvas. Nothing behind it is dimmed or blocked, so
the user sees a filter take effect as they change it.

<!--sample:SideSheetBasics-->
```kotlin
var filtersOpen by remember { mutableStateOf(true) }

Box(Modifier.fillMaxSize()) {
    // The list stays the list: nothing is dimmed or blocked, so a filter
    // changed in the sheet is seen taking effect beside it.
    Departures()

    SideSheet(visible = filtersOpen, paneTitle = "Filters") {
        // No scrim to tap and no back gesture to catch — the app owns
        // `visible`, so the header's close button is how it goes away.
        SheetHeader(onClose = { filtersOpen = false }) { +"Filters" }
        Column(
            modifier = Modifier.padding(horizontal = Theme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
        ) {
            Text("Only show routes that run in the next hour")
        }
    }
}
```

<!--sample:SideSheetBasics-->
```svelte
<script lang="ts">
	import { SheetHeader, SideSheet, Text } from '@kontour-labs/ui';

	let filtersOpen = $state(true);
</script>

<div style="position: relative; height: 100dvh">
	<!-- The list stays the list: nothing is dimmed or blocked, so a filter
	     changed in the sheet is seen taking effect beside it. -->
	<Departures />

	<SideSheet visible={filtersOpen} paneTitle="Filters">
		<!-- No scrim to press and no Escape to catch. The app owns `visible`, so
		     the header's close button is how it goes away. -->
		<SheetHeader label="Filters" onClose={() => (filtersOpen = false)} />
		<div style="padding-inline: var(--k-spacing-md)">
			<Text>Only show routes that run in the next hour</Text>
		</div>
	</SideSheet>
</div>
```

For a sheet that owns the screen until it is answered, use
[`ModalSideSheet`](modal-side-sheet.md). The two differ as
[`BottomSheet`](bottom-sheet.md) and [`ModalBottomSheet`](modal-bottom-sheet.md) do.

**It lives in your layout**, not in the `OverlayHost`. Put it over the content it sits
beside. It fills the box the two of them are in and places itself against its side.
Everywhere it is not, the page underneath gets every touch and every click.

**The app owns `visible`.** There is no scrim to tap and no back gesture to catch, so
nothing here asks to be closed. Give the sheet's header an `onClose` that sets `visible`
to false. The sheet slides in and out on its own spring, or under reduced motion fades
where it rests, and is not in the page at all once it has gone.

<!--svelte-->
In Svelte the box needs a `position`: `relative` will do.
<!--/svelte-->

`side` is `Start` or `End`, not left or right, because the whole library lays out by
direction. In a right-to-left locale a start sheet comes from the right, as a reader of
that locale expects.

---

## One width, flush to its side

A side sheet is **flush to its side, the top and the bottom**, at the width it was
given, with only the corners facing the content rounded. It does not float clear of its
edges, and cannot be dragged out to the whole window. For a panel that needs more room,
use a different layout, such as a pane.

---

## Accessibility

**Focus is not trapped.** The sheet is beside the page, not over it, and a keyboard or
switch user moves between the two as a pointer does. Trapping focus in a rail would lock
them out of the list it is filtering. Its controls are read together, and not
interleaved with the page's.

Pass **`paneTitle`**, so a screen reader announces the region by name when focus enters
it, for the same reason as on [`BottomSheet`](bottom-sheet.md). It has no default here
either.

At high contrast the panel takes an edge, because its raised ground is barely apart from
the page's at that tier, and its shadow does not change between tiers.

Under reduced motion it does not slide. It fades in and out where it rests.
