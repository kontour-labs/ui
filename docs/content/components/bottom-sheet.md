# `BottomSheet`

*Also on this page: `ControlGroup`.*

A panel from the bottom edge that shares the screen with whatever is behind it.
The map stays usable; the sheet rests at a detent and is dragged between them.

<!--sample:BottomSheetBasics-->
```kotlin
val sheet = rememberSheetState(
    detents = listOf(
        SheetDetent.Hidden,
        SheetDetent.peek(140.dp),
        SheetDetent.Half,
        SheetDetent.Expanded,
    ),
    initialDetent = SheetDetent.peek(140.dp),
)

BottomSheet(
    state = sheet,
    // Controls that ride up with the sheet rather than being covered by
    // it — the map's "recentre" button is the case this is for.
    floatingControls = {
        IconButton(
            icon = Tabler.Outline.CurrentLocation,
            contentDescription = "Recentre",
            onClick = { recentre() },
            variant = ButtonVariant.Secondary,
        )
    },
) {
    // `sheetPeekAnchor` is what makes `peek` mean "as tall as this", so the
    // peek height follows the header instead of being a number to maintain.
    SheetHeader(modifier = Modifier.sheetPeekAnchor()) {
        +"Perth Underground"
        supporting { +"Platform 2 · Joondalup line" }
    }
    Departures()
}
```

<!--sample:BottomSheetBasics-->
```svelte
<script lang="ts">
	import { BottomSheet, IconButton, SheetDetent, SheetHeader, sheetPeekAnchor, SheetState } from '@kontour-labs/ui';
	import { IconCurrentLocation } from '@tabler/icons-svelte-runes';

	const peek = SheetDetent.peek(140);
	const sheet = new SheetState({
		detents: [SheetDetent.hidden, peek, SheetDetent.half, SheetDetent.expanded],
		initialDetent: peek,
	});
</script>

<BottomSheet state={sheet} paneTitle="Perth Underground">
	<!-- Controls that ride up with the sheet rather than being covered by it:
	     the map's "recentre" button is the case this is for. -->
	{#snippet floatingControls()}
		<IconButton icon={IconCurrentLocation} aria-label="Recentre" variant="secondary" onclick={recentre} />
	{/snippet}

	<!-- `sheetPeekAnchor` is what makes `peek` mean "as tall as this", so the
	     peek height follows the header instead of being a number to maintain. -->
	<SheetHeader label="Perth Underground" supporting="Platform 2 · Joondalup line" {@attach sheetPeekAnchor(sheet)} />
	<Departures />
</BottomSheet>
```

Non-modal, which is the whole difference from
[`ModalBottomSheet`](modal-bottom-sheet.md): there is no scrim, nothing is
blocked, and the sheet is a second surface rather than an interruption. That is
what makes it right for a stop list over a map and wrong for a form.

Its resting positions are the `detents` its state is made with. Hidden, half,
expanded, full and a peek are values rather than a fixed list of names, so an app
can add its own — [the sheet guide](sheets.md#the-model) explains why that
matters and what a peek measures.

<!--svelte-->
In Svelte the state is a `new SheetState({ detents, initialDetent })`. The sheet
fills what it is written in, which needs a height and a `position`.
<!--/svelte-->

**Both ends give.** Pulled above its tallest detent the sheet follows the finger
a little way, each pixel buying less than the last, and springs back when the
finger lifts — a sheet that stops dead at a boundary is a gesture that has
stopped answering. The stretch is drawn and nothing else: no anchor, no detent
and nothing the caller sees knows it happened.

**A sheet whose bottom is held rather than open does the same thing downward.**
That is `dismissible` turned off, here as well as on
[`ModalBottomSheet`](modal-bottom-sheet.md): a drag past the lowest resting detent
stretches and springs back instead of putting the sheet away. The app can still
close it with the state's `hide()` — what the flag refuses is the *user* doing it.
On a modal sheet it also closes the tap outside and back, neither of which a
plain sheet has.

A sheet at [full](sheets.md) is the exception, and only to the
*drawing*: it already fills its container, so moving it up would lift its bottom
edge off the bottom of the screen and show a band of background under it. It
still absorbs the pull, which it did not used to — a full-height sheet that did
nothing with an upward drag left the gesture live, so the couple of dozen pixels
a finger travels back down as it leaves the glass read as a flick and dropped the
sheet a detent.

**Laying it out**: a `SheetHeader` and a part pinned to the bottom inset
themselves, and the rest of the content takes the sheet's 16dp inset at its sides
from you.
[Patterns](../patterns.md#a-form-and-the-buttons-under-it) has a sheet with a
form in it.

---

## `part` — content that belongs to the sizes that can show it

A sheet that collapses to a bar and opens to half a screen is showing two
different things, and writing that as a choice by the current detent is two
code paths that have to agree. **A part declares which sizes it is for instead.**

```kotlin
BottomSheet(state) {
    part { StopHeader(stop) }
    part(from = SheetDetent.Half) { Departures() }
}
```

<!--sample:BottomSheetParts-->
```svelte
<script lang="ts">
	import { BottomSheet, SheetDetent, SheetHeader, SheetPart, sheetPeekAnchor, SheetState } from '@kontour-labs/ui';

	const sheet = new SheetState({ detents: [SheetDetent.peek(140), SheetDetent.half] });
</script>

<BottomSheet state={sheet} paneTitle="Perth Underground">
	<SheetPart>
		<SheetHeader label="Perth Underground" {@attach sheetPeekAnchor(sheet)} />
	</SheetPart>
	<SheetPart from={SheetDetent.half}><Departures /></SheetPart>
</BottomSheet>
```

Without a `from`, a part is there at every size. It is worth writing anyway:
it puts every piece of the sheet in the same shape, and makes the ones further
down read as the ones you have to drag for.

### Nothing appears, and that is the point

**A part is laid out in place, at its full height, whatever the sheet is doing.**
What hides it is the sheet's own bottom edge — a sheet is a column pinned to the
top of a card, the card is only so tall, and a part further down the column is
already drawn below what the card shows. Dragging the sheet up uncovers it at
exactly the speed of the finger. Nothing fades in, nothing is built on the frame
the gesture starts, and nothing can arrive late.

<!--compose-->
Two earlier versions appeared instead, and both were reported as appearing: one
composed the part when the sheet settled at its detent, the other composed it
always and revealed it with a clipped height once the drag committed. The third
answer is to stop revealing anything.
<!--/compose-->

**So order the content the way it is read.** The sheet hides its content at the
bottom, so a part that belongs to a taller detent goes *below* the parts that are
always shown — which is the order a header and its details are written in anyway.
A gated part written above them is above the fold, and will be visible whatever
its `from` says.

What `from` does decide is whether the part is in the **assistive tree**: off the
bottom of the window a part cannot be seen or tapped, and it is not read out
either.

<!--compose-->
The content lambda's receiver is a `SheetContentScope`, which is a `ColumnScope`
with `part` added — so `weight`, `align` and everything else a
column offers are unchanged, and content written before this existed reads and
behaves the same.
<!--/compose-->

---

## `part(pin = …)` — what stays put while the sheet moves

A part can be **pinned**: drawn by the sheet in a place of its own, rather than
where it is written in the content. Asked for as a rethink of the sheet's pinned
content around three uses — *"a search bar that's basically locked at the bottom
of a sheet, basically acting like a nav bar"*, *"an apple maps-style search bar
that's glued to the top of the header, that other content scrolls under"*, and
*"some content that's normally scrollable (e.g. the search bar might be at the
top of that scrollable list), but then when the sheet collapses, it smoothly
animates into being the only visible thing"*.

| `pin` | Where it is | The content |
|---|---|---|
| `None`, the default | in the content, where it is written | — |
| `Bottom` | at the foot of what the sheet shows, on every frame, a drag included | appears above it as the sheet grows, and fades under it |
| `Top` | under the drag handle, out of the scroll | scrolls up under it, and fades as it goes |
| `Collapsed` | in the content where it is written; at the top, and the only thing left, as the sheet collapses | fades out of the way as the part goes to the top |

<!--compose-->
`pin` is a `SheetPartPin`.
<!--/compose-->

<!--svelte-->
In Svelte a part is a `<SheetPart>`, with `from`, or with `pin` as `'bottom'`,
`'top'` or `'collapsed'`.
<!--/svelte-->

**The parts detent, `SheetDetent.parts()`, shows the pinned parts and nothing
else**: the handle,
the parts, and the safe area under them. That is the collapsed sheet that is
only a search field, at whatever height the field turns out to be at the
reader's font scale. Until they have been measured, and on a sheet with none, it
uses its `fallback`. As the sheet comes down to it from the next size up, the
content behind the parts fades into the sheet's own colour, so collapsed there
is nothing of a list showing round a pinned bar or through its fade. A sheet
whose smallest size is a half or a peek keeps its content in view there.

**The padding the content is handed** starts below a top part and ends above a
bottom one, with 16dp to spare. A list that takes it as its own padding scrolls
its first and last rows out from behind them, just as it does for the safe area.
The padding has no inset at the sides, so rows that should line up with a part
take the sheet's 16dp there themselves, as the examples do.

<!--svelte-->
In Svelte the padding is two variables on the sheet, `var(--k-sheet-top)` and
`var(--k-sheet-bottom)`.
<!--/svelte-->

**Write a pinned part at the top level of the content**, outside any list: it
is drawn by the sheet, not where it is written. The one exception is a
collapsed one, which keeps a place of its own height where it is written — so
it goes *in* the list, as its first item. One part to each pin; a second replaces the first. Pinned parts are always
on the sheet, so always in the assistive tree.

<!--compose-->
In a list a pinned part would go, too: a list disposes of what it has scrolled
away.
<!--/compose-->

### `Bottom` — a search bar as a navigation bar

<!--sample:BottomSheetSearchBar-->
```kotlin
val sheet = rememberSheetState(
    detents = listOf(SheetDetent.parts(), SheetDetent.Half, SheetDetent.Expanded),
    initialDetent = SheetDetent.parts(),
)
val query = rememberTextFieldState()

BottomSheet(state = sheet) { padding ->
    // At the foot of what the sheet shows, whatever it is doing, as a
    // navigation bar is, with the sheet's inset round it and the list
    // fading out under it. Collapsed, it is all there is: the search, and
    // the account beside it.
    part(pin = SheetPartPin.Bottom) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SearchField(query, placeholder = "Search stops", modifier = Modifier.weight(1f))
            IconButton(onClick = {}, icon = Tabler.Outline.User, contentDescription = "Account")
        }
    }
    // The padding ends above it, so the last row scrolls out from behind
    // it. At the sides, the sheet's inset, the same as the field's.
    LazyColumn(
        // In the list's content padding, not on the list: as wide as the sheet,
        // it scrolls from edge to edge, and a scrollbar given to it sits on the edge.
        contentPadding = PaddingValues(
            start = BottomSheetDefaults.ContentPadding,
            top = padding.calculateTopPadding(),
            end = BottomSheetDefaults.ContentPadding,
            bottom = padding.calculateBottomPadding(),
        ),
    ) { stopRows() }
}
```

<!--sample:BottomSheetSearchBar-->
```svelte
<script lang="ts">
	import { BottomSheet, IconButton, SearchField, SheetDetent, SheetPart, SheetState } from '@kontour-labs/ui';
	import { IconUser } from '@tabler/icons-svelte-runes';

	const sheet = new SheetState({ detents: [SheetDetent.parts(), SheetDetent.half, SheetDetent.expanded] });
	let query = $state('');
</script>

<BottomSheet state={sheet} paneTitle="Stops">
	<!-- At the foot of what the sheet shows, whatever it is doing, as a
	     navigation bar is, with the sheet's inset round it and the list
	     fading out under it. Collapsed, it is all there is: the search, and
	     the account beside it. -->
	<SheetPart pin="bottom">
		<div class="bar">
			<SearchField bind:value={query} placeholder="Search stops" aria-label="Search stops" style="flex: 1" />
			<IconButton icon={IconUser} aria-label="Account" />
		</div>
	</SheetPart>
	<div class="list"><StopRows /></div>
</BottomSheet>

<style>
	.bar {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xs);
	}
	/* The bottom ends above the bar, so the last row scrolls out from behind
	   it. At the sides, the sheet's inset, the same as the field's. */
	.list {
		padding: var(--k-sheet-top) var(--k-spacing-md) var(--k-sheet-bottom);
	}
</style>
```

**It stays at the foot of what the sheet shows, on every frame**, as a
navigation bar stays at the foot of a screen: dragging the sheet up, the content
appears above it; dragging it down, it stays put until the sheet is shorter than
it and then goes down with the sheet's top edge. It is inset by 16dp at the sides
and below, above the safe area.

**The content fades out under it the way it does under a floating
[`NavBar`](nav-bar.md)**: the sheet's colour, solid from the part's middle down
and thinning out over 24dp above it, so a row passing behind shows faintly above
the field and is gone under it. What is in the part is drawn whole over that — a
search field's own ground and its words. Turning `fadeUnder` off leaves the content
as it is, showing round it. At high contrast a line marks the edge instead.

### `Top` — a search bar on top of the sheet

<!--sample:BottomSheetTopSearch-->
```kotlin
val sheet = rememberSheetState(
    detents = listOf(SheetDetent.parts(), SheetDetent.Half, SheetDetent.Expanded),
    initialDetent = SheetDetent.Half,
)
val query = rememberTextFieldState()

BottomSheet(state = sheet) { padding ->
    // Under the handle, out of the scroll: the list starts below it and
    // scrolls up under it, fading as it goes.
    part(pin = SheetPartPin.Top) {
        SearchField(
            query,
            placeholder = "Search places",
            modifier = Modifier.padding(horizontal = BottomSheetDefaults.ContentPadding),
        )
    }
    LazyColumn(
        // In the list's content padding, not on the list: as wide as the sheet,
        // it scrolls from edge to edge, and a scrollbar given to it sits on the edge.
        contentPadding = PaddingValues(
            start = BottomSheetDefaults.ContentPadding,
            top = padding.calculateTopPadding(),
            end = BottomSheetDefaults.ContentPadding,
            bottom = padding.calculateBottomPadding(),
        ),
    ) { stopRows() }
}
```

<!--sample:BottomSheetTopSearch-->
```svelte
<script lang="ts">
	import { BottomSheet, SearchField, SheetDetent, SheetPart, SheetState } from '@kontour-labs/ui';

	const sheet = new SheetState({
		detents: [SheetDetent.parts(), SheetDetent.half, SheetDetent.expanded],
		initialDetent: SheetDetent.half,
	});
	let query = $state('');
</script>

<BottomSheet state={sheet} paneTitle="Places">
	<!-- Under the handle, out of the scroll: the list starts below it and
	     scrolls up under it, fading as it goes. -->
	<SheetPart pin="top" style="padding-inline: var(--k-spacing-md)">
		<SearchField bind:value={query} placeholder="Search places" aria-label="Search places" />
	</SheetPart>
	<div class="list"><StopRows /></div>
</BottomSheet>

<style>
	.list {
		padding: var(--k-sheet-top) var(--k-spacing-md) var(--k-sheet-bottom);
	}
</style>
```

**Under the drag handle, out of the scroll**, laid out as the content is: a
[`SheetHeader`](sheet-header.md) pinned there insets itself as it does anywhere
in a sheet, and moves in from a display's rounder corners. The content scrolls
up under it and fades as it goes, as a page does under a [`TopBar`](top-bar.md):
the sheet's colour behind it, thinning out over its inner 12dp and gone 4dp
past it.

### `Collapsed` — part of the list until the sheet collapses

<!--sample:BottomSheetCollapsingSearch-->
```kotlin
val sheet = rememberSheetState(
    detents = listOf(SheetDetent.parts(), SheetDetent.Half, SheetDetent.Expanded),
    initialDetent = SheetDetent.Half,
)
val query = rememberTextFieldState()

BottomSheet(state = sheet) { padding ->
    val sheetParts = this
    LazyColumn(
        // In the list's content padding, not on the list: as wide as the sheet,
        // it scrolls from edge to edge, and a scrollbar given to it sits on the edge.
        contentPadding = PaddingValues(
            start = BottomSheetDefaults.ContentPadding,
            top = padding.calculateTopPadding(),
            end = BottomSheetDefaults.ContentPadding,
            bottom = padding.calculateBottomPadding(),
        ),
    ) {
        // The head of the list, scrolling with it. Collapse the sheet and it
        // is carried to the top while the stops fade away — from wherever
        // it had scrolled to, or fading in there if it was out of view — and
        // what was typed in it stays.
        item(key = "search") {
            sheetParts.part(pin = SheetPartPin.Collapsed) {
                SearchField(
                    query,
                    placeholder = "Search stops",
                    modifier = Modifier.padding(horizontal = BottomSheetDefaults.ContentPadding),
                )
            }
        }
        stopRows()
    }
}
```

<!--sample:BottomSheetCollapsingSearch-->
```svelte
<script lang="ts">
	import { BottomSheet, SearchField, SheetDetent, SheetPart, SheetState } from '@kontour-labs/ui';

	const sheet = new SheetState({
		detents: [SheetDetent.parts(), SheetDetent.half, SheetDetent.expanded],
		initialDetent: SheetDetent.half,
	});
	let query = $state('');
</script>

<BottomSheet state={sheet} paneTitle="Stops">
	<div class="list">
		<!-- The head of the list, scrolling with it. Collapse the sheet and it is
		     carried to the top while the stops fade away, from wherever it had
		     scrolled to, and what was typed in it stays. -->
		<SheetPart pin="collapsed">
			<SearchField bind:value={query} placeholder="Search stops" aria-label="Search stops" />
		</SheetPart>
		<StopRows />
	</div>
</BottomSheet>

<style>
	.list {
		padding: var(--k-sheet-top) var(--k-spacing-md) var(--k-sheet-bottom);
	}
</style>
```

**In the content where it is written**, scrolling with it, until the sheet
collapses. Between the sheet's two lowest sizes it is carried from its place to
the top, under the handle, while the rest of the content fades out of the way;
collapsed, it is the whole of the sheet. Where it had scrolled out of view it
fades in at the top instead. It is the same field throughout, so what was typed
in it stays, and the list keeps where it was scrolled to for when the sheet opens
again.

<!--compose-->
A lazy list may not have composed it at all, and then it fades in too.
<!--/compose-->

The sheet's lowest size is the one it collapses to, so give the sheet
`SheetDetent.parts()` as its lowest detent.

<!--compose-->
### Before 0.4.3

The sheet's pinned content was a `pinned { }` call in the content in 0.4.2, at
the foot of what the sheet showed, or on its top with `to = SheetPin.Top`, on a
band of the sheet's colour. [Migrating](../migrating.md) has the
change to parts.
<!--/compose-->

---

## A list in a sheet, and the sheet

**A drag that starts with the list at its top moves the sheet.** Down, the
sheet goes down, and it closes if it is let go far enough. Up, the sheet opens
first and the list scrolls once it is at full height; see `scrollExpands` below
for the other way round.

**A drag that scrolls the list stops at the list's top.** Swipe back up a long
list and the list comes to its first row and stops there, however far the
finger goes on: the sheet does not move until that finger lifts and drags
again.

<!--compose-->
Until 0.5.7 the rest of the drag went on to the sheet, and a long swipe
to the top of a list dragged the sheet down, or shut it, in the same movement.
<!--/compose-->

**A fling never moves the sheet.** One that reaches the top of the list stops
there, and its speed goes nowhere.

**Nor does a scroll the content makes for itself.** A list scrolled in code, or by
a keyboard's arrows: whatever of it the list cannot scroll stops at the list's
end. Only a finger on the sheet drags it.

<!--svelte-->
In Svelte there is one more: focus that goes from the keyboard to something below
the sheet's visible foot brings the sheet up, so that it can be seen.
<!--/svelte-->

<!--compose-->
The same goes for `bringIntoView`, a focus moving to a row out of sight and
`animateScrollTo`. Until 0.5.13 the rest of
a `bringIntoView` went on to the sheet as a drag's would, and a click that
focused a row near the top of a paywall on the web closed the paywall.
<!--/compose-->

---

## `scrollExpands` — a list that scrolls where it is

Dragging a sheet's list up opens the sheet first and scrolls the list once it
is at full height, as UIKit's sheets do. Over a map that is the wrong way round:
the reader wants the list read with the map still in view. Turned off,
`scrollExpands` scrolls the list where it is at any size above the sheet's lowest, and the
sheet stays put, as Apple Maps' does.

```kotlin
BottomSheet(state = sheet, scrollExpands = false) { padding ->
    LazyColumn(contentPadding = padding) { items(stops) { StopRow(it) } }
}
```

- **Collapsed, the sheet still comes up.** At its lowest size the sheet is all
  that shows, and dragging it up is how it opens.
- **Down from the list's top is the sheet's**, a drag that starts there, the
  rest of that drag both ways and the throw it ends with, as it always is: a
  pull down and back up in one gesture brings the sheet back rather than
  scrolling the list. A drag that scrolled the list to its top stops there.
- **Up past the list's end is the end.** The sheet does not open from there.
- **On its way open, a finger on the list is the list's.** Swipe the sheet
  open from its list and scroll straight away: the list scrolls, and the sheet
  goes on to where it was heading. A finger on the handle or on a part pinned to
  the top still catches it, as does one on anything inside that doesn't take
  the drag, once it moves; so does any finger on its way down to its lowest size
  or away, where the sheet is all that shows.
- **Give the content its `padding`.** A sheet's content is laid out as tall as
  the sheet goes and slid down, so at half the foot of a list is under the
  screen. Off, the padding grows at its foot by as much as is under the screen,
  measured as the sheet comes to rest, and given to a list it lets the last rows
  come up. It is for a list that fills the sheet. Only at
  rest, so a moving sheet doesn't lay its list out again on every frame.

**A mouse's wheel or a trackpad scrolls the content and leaves the sheet
where it is**, whatever `scrollExpands` says: the finger's rule is for a
finger. A wheel opens the sheet a detent only when it is carried on past the
end of a list it has scrolled, so a reader at the foot of a long list sees the
rest, or over content shorter than the sheet's full height, a form, that the
screen cuts off. A list too short to scroll leaves the sheet alone, as does a
turn of the wheel up: a wheel never closes a sheet or drops it. A list that
fits without scrolling but runs under the screen at half is opened by a drag,
because the sheet can't see where the rows in a list that fills it end.

<!--compose-->
Until 0.5.8 every finger on a moving sheet caught it, so the list couldn't be
scrolled until the sheet had landed, slow end and all.
<!--/compose-->

**Something floating at the sheet's foot takes `atVisibleFoot`.** A button
placed with the padding sits where the foot was when the sheet last rested, so
while the sheet moves it is left behind, and it jumps when the sheet settles.
`atVisibleFoot` draws it where the foot is now, on every frame, without anything
being laid out again: dragged by the handle or the list, thrown, or moved in
code.

```kotlin
BottomSheet(state = sheet, scrollExpands = false) { padding ->
    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = padding) { items(stops) { StopRow(it) } }
        FloatingActionButton(
            onClick = ::addStop,
            icon = Icons.Plus,
            contentDescription = "Add a stop",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = padding.calculateBottomPadding())
                .atVisibleFoot(sheet),
        )
    }
}
```

<!--sample:BottomSheetScrollsInPlace-->
```svelte
<script lang="ts">
	import { atVisibleFoot, BottomSheet, FloatingActionButton, SheetDetent, SheetState } from '@kontour-labs/ui';
	import { IconPlus } from '@tabler/icons-svelte-runes';

	const sheet = new SheetState({ detents: [SheetDetent.half, SheetDetent.expanded] });
</script>

<BottomSheet state={sheet} scrollExpands={false} paneTitle="Stops">
	<div class="list"><StopRows /></div>
	<div class="add" {@attach atVisibleFoot(sheet)}>
		<FloatingActionButton icon={IconPlus} aria-label="Add a stop" onclick={addStop} />
	</div>
</BottomSheet>

<style>
	.list {
		padding-bottom: var(--k-sheet-bottom);
	}
	.add {
		position: absolute;
		right: var(--k-spacing-md);
		bottom: calc(var(--k-sheet-bottom) + var(--k-spacing-md));
	}
</style>
```

<!--compose-->
UIKit's name for it is `prefersScrollingExpandsWhenScrolledToEdge`.
<!--/compose-->

The gallery's bottom sheet has a *List scrolls in place* knob, with a button at the
foot: flick the sheet from collapsed to half and scroll the board while it
lands.

## `presentation` — a drawer out of the screen, or a panel over it

**`BottomSheet` floats by default.** `Floating` lifts the sheet
off all three edges and rounds every corner. It reads as a panel *over* the screen rather
than a drawer pulled out of it, and it can shrink to the size of a control without
looking broken — **a bar-height sheet flush to the bottom of the window reads as a
drawer that failed to open**, and the same thing floating reads as a search field.
And expanded, it stops floating: see below.

`Edge` is flush to the bottom and to both sides, top corners
rounded, bottom corners square because there is no bottom edge to round. **It is
the default for [`ModalBottomSheet`](modal-bottom-sheet.md).** A modal sheet recedes
the page behind it into a frame of its own, and a floating panel in front of that
is two frames around one thing; tried on a phone, it did not feel right. Ask for
`Edge` by name on a `BottomSheet` that should read as a drawer out of the window
at every size, or for `Floating` on a modal one. The side sheets are always flush
to their edge.

<!--compose-->
**A floating sheet costs about what an edge sheet does to drag.** Its bottom edge
is seen, so its surface changes height on every frame it moves, and its shadow —
two blurred layers — used to be drawn again with it each frame: an app measured
25% janky frames dragging one on an Android phone, against 5% for an edge sheet,
and switched to edge sheets to get rid of them. The shadow is blurred once now,
round a small tile of the sheet's own shape, and drawn at any size by stretching
the tile's straight middle between its corners, so it looks the same and is not
blurred again as the sheet moves or grows. While a floating sheet takes on its
expanded corners, its shape is one object that reads how far along it is, and a
squircle corner's curve is worked out once per radius rather than per size: what
a drag still redraws is the surface's colour and outline, not a blur.
<!--/compose-->

```kotlin
val search = rememberSheetState(
    // No `Hidden`, so there is nowhere to be swiped away to.
    detents = listOf(SheetDetent.height("bar", 64.dp), SheetDetent.Half),
    initialDetent = SheetDetent.height("bar", 64.dp),
)

BottomSheet(state = search) {
    TextField(state = query, placeholder = "Search stops")
}
```

<!--sample:BottomSheetBar-->
```svelte
<script lang="ts">
	import { BottomSheet, SearchField, SheetDetent, SheetState } from '@kontour-labs/ui';

	// No `hidden`, so there is nowhere to be swiped away to.
	const sheet = new SheetState({ detents: [SheetDetent.height('bar', 64), SheetDetent.half] });
	let query = $state('');
</script>

<BottomSheet state={sheet} paneTitle="Search">
	<SearchField bind:value={query} placeholder="Search stops" aria-label="Search stops" />
</BottomSheet>
```

**Collapsing instead of dismissing is a detent question, not a presentation
one.** A sheet rests only where its own detent list says, so one with no hidden
detent in it has nowhere to be dragged away to, and stretches
past its lowest detent exactly as it does above its top. That works at either
presentation; `presentation` only decides what it looks like while it does.

<!--compose-->
Both halves are checked on every build.
<!--/compose-->

The margin is the theme's `sheetFloatingInset`, unioned with the window insets
rather than added to them — it is a *minimum* clearance, so on a phone with a
24dp gesture bar the sheet floats 24dp up and not 36.

<!--compose-->
The same line is what lifts a floating search field above the keyboard, since the
sheet's insets carry the IME.

**Only the part of an inset that reaches the sheet's container counts**, the rule
an [anchored overlay](../overlays.md) already keeps. An app whose root has made room
for the keyboard — `imePadding()`, a scaffold padded by `safeDrawing`, a window
that resized — ends the container where the keyboard begins, and the sheet lifts
no further. It used to lift by the whole keyboard again, and stood a keyboard's
height above it. The same goes for every edge: a container below the status bar
gives the sheet's chrome nothing to clear at the top. A dialog, a side sheet and a
toast keep the same rule.

One double lift is out of the library's sight: an Android window that *pans* for
the keyboard moves everything up, sheet included, and reports the keyboard as
well. Set `android:windowSoftInputMode="adjustResize"` on the activity, as
[`TextField`](text-field.md) asks; a debuggable app whose window pans, or has not
said, gets one line in its log saying so.

One cost, and it is structural. An edge sheet's surface is as tall as its
container at every detent and merely translated, so its size never changes and
its shadow is rasterised once; the surplus hangs off the bottom of the screen
where nothing sees it. A floating sheet has a bottom edge that *is* seen, so it
is exactly as tall as it is visible and that changes on every frame of a drag.
Two edges that both move cannot be drawn by a box that never resizes.
<!--/compose-->

**The margin is given back on the way out.** Below the lowest detent that is
somewhere to *be*, the sheet is leaving and there is nothing under it but hidden,
so the margin shrinks to zero and the sheet lands on the window's edge as it
goes. It used to keep the full margin at every offset, which meant a closing sheet
had a strip of background under it the whole way down and then vanished with the
strip still there — reported as the sheet staying floating while it closed.
Because the pay-back is linear in the sheet's visible height rather than timed, a
sheet dragged down by hand gives it back at the speed of the hand and one let go
gives it back at the speed of the spring, with no second animation to keep in
step.

### Expanded, a floating sheet becomes an edge sheet

A floating panel is right at a sheet's smaller sizes and wrong at its largest: a
sheet pulled up to fill the screen *is* the screen, and a screen with a strip of
background round three sides and rounded corners at the bottom reads as a card
that has been stretched. So **across the last step of its travel** — from the
resting detent just below the top, to the top — a floating sheet morphs into the
edge sheet it would otherwise have been. Its margins close up, its corners become
the edge sheet's, and it arrives as one exactly as it settles.

**The edges it reaches are the ones the edge sheet reaches**, which is what makes
it right on every size of device without a rule per size:

| Window | Where the expanded sheet ends up |
|---|---|
| Phone, portrait or landscape | The bottom and both sides, top corners concentric with the display's, up to 40dp |
| Tablet or desktop, wider than the 480dp cap | The bottom only, at the cap's width, wherever `alignment` put it |
| Cutouts, side insets, a gesture bar | The surface reaches the window's edge and the **content** is handed the insets, exactly as an edge sheet's is |

It follows the sheet's position rather than a clock, like the margin paid back on
the way out: held halfway through the step by a finger, the sheet is halfway
there, and let go it finishes at the speed of the spring carrying it.

```kotlin
BottomSheet(
    state = sheet,
    // The default: the last step, into the edge sheet's shape.
    edgeMorph = SheetEdgeMorph(),
    // Or finish earlier, from the bar up to Half:
    // edgeMorph = SheetEdgeMorph(from = bar, until = SheetDetent.Half),
    // Or never: a floating panel at every size.
    // edgeMorph = null,
) { … }
```

```svelte
<!-- The default is the last step, into the edge sheet's shape. This finishes
     earlier, from the bar up to half, and `null` never does it. -->
<BottomSheet state={sheet} edgeMorph={{ from: bar, until: SheetDetent.half }}>
	…
</BottomSheet>
```

`expandedShape` is what `shape` becomes, and defaults to the edge sheet's.

<!--compose-->
Corners and the squircle's curve interpolate when both are corner-based shapes.
<!--/compose-->

**A sheet with only one detent it can rest at** — a floating `ModalBottomSheet`
on its default detents, hidden and expanded — has no step to morph across, so **where it
rests decides**: content tall enough to reach the top is an edge sheet from the
first frame of opening to the last of closing, and short content floats the whole
way. The top is where a full-height sheet actually stops: the top of the window.
Content that rests within `nearTop` (64dp) of it is partly morphed, which is the
edge of the rule and why the distance is short; say `from` to morph over a step
of your own. It used to follow the live position over that last 64dp, and a tall
sheet opened floating and changed shape in its final frames — reported as the
sheet "snapping" open near the top.

**The content widens with the sheet as it fills to the sides.** Floating, the
margin clears the window's insets and the content has the surface's whole width;
as an edge sheet it is padded by the insets themselves, and nothing more, so an
expanded sheet has no floating margin left inside it. On the way the padding is
the insets times how far the morph has got, following the finger, and margin
plus padding never falls short of the inset. A line of text that wraps
differently at a new width can change the height of a sheet sized to its
content as it does.

---

## `alignment` — where a sheet sits once the window is wider than it

A sheet stops at 480dp, a side sheet's width, so on a wide window the two kinds of
sheet are one width. It stopped at 640dp until a modest desktop showed that as half
the screen. On a phone 480dp is wider than the screen, so the sheet is the screen
and nothing in this section applies: **a phone never sees any of it.**
On a tablet in landscape or a desktop window the sheet is a panel with room either
side of it, and `alignment` says where the panel goes — in the middle by default,
or against the start or end edge. Start and end follow the layout direction, so an
end-aligned sheet moves to the left in a right-to-left locale on its own.

```kotlin
BottomSheet(
    state = sheet,
    alignment = OverlayAlignment.End,
    floatingControlsAlignment = OverlayAlignment.Start,
    floatingControls = { RecentreButton() },
) { … }
```

```svelte
<BottomSheet state={sheet} alignment="end" floatingControlsAlignment="start" {floatingControls}>
	…
</BottomSheet>
```

**A sheet narrower than the window meets its top square.** Pulled up to the
top of the window, its rounded corners would leave two notches of page showing
either side of it, so they flatten over the last corner's height of its travel
and are square once it is there, and round again as it comes down, under the
finger. Only a sheet that comes to rest on the window's top edge does it: one
whose highest detent stops short, or whose box starts lower down the window,
keeps its corners round. **Don't square the corners yourself** with
a `shape` of your own: the sheet flattens the corners its shape has, and a shape
with square ones is square at every height, dragged down or not.

<!--compose-->
A narrow sheet has met the top square since 0.5.10.

**The cap is older than the parameter, and did not work until the parameter
arrived.** The width was always meant to stop at a cap; the sheet was built as
`fillMaxWidth()` and then `widthIn(max = …)`, and `fillMaxWidth` fixes the
minimum width at the window's, which a later maximum cannot lower. So every sheet on
every desktop spanned the whole window. The fix is the other order — cap, then fill
— and a capped sheet then has to sit *somewhere*, which is what this decides.
<!--/compose-->

It is the same choice a `Popover`, a `DropdownMenu` and a `Select` give
for the same question: how something lines up along the edge it sits on.

**`floatingControlsAlignment` is relative to the sheet, not the window.** The
controls row is exactly the sheet's width and stands exactly over it, so
aligning it to the start puts a recentre button over the sheet's own left corner —
which, on an end-aligned sheet in a wide window, is nowhere near the window's left
edge. It is at the end by default, which is where the controls always were.

<!--compose-->
**Do not align the sheet with a modifier.** `Modifier.align(Alignment.BottomCenter)`
on a sheet's `modifier` looks natural inside a `Box` and is wrong twice over: the
sheet places itself against the top of its container and moves down by its own
offset, so aligning it to the bottom as well counts its height twice, and it would
override `alignment` besides. The sheet fills whatever it is put in; that is all it
needs from you.
<!--/compose-->

<!--svelte-->
In Svelte, leave the sheet unpositioned too: it fills what it is written in, and
that is all it needs from you.
<!--/svelte-->

## Floating controls at full height

<!--sample:FloatingControlsAtFullHeight-->
```kotlin
val sheet = rememberSheetState(
    detents = listOf(SheetDetent.Hidden, SheetDetent.Half, SheetDetent.Full),
    initialDetent = SheetDetent.Half,
)

BottomSheet(
    state = sheet,
    floatingControls = {
        // What the sheet is showing: into its top when it is full.
        Button(
            onClick = { openStop("Perth Underground") },
            modifier = Modifier.atFullHeight(FloatingControlPlacement.Top),
            variant = ButtonVariant.Secondary,
        ) { +"Live · 2 min" }
        Spacer(Modifier.weight(1f))
        // Still at hand when it is full: beside the sheet where there is
        // room, at its foot where there isn't.
        Row(
            modifier = Modifier.atFullHeight(FloatingControlPlacement.beside()),
            horizontalArrangement = Arrangement.spacedBy(Theme.spacing.xs),
        ) {
            IconButton(
                icon = Tabler.Outline.Stack2,
                contentDescription = "Layers",
                onClick = { openLayers() },
                variant = ButtonVariant.Secondary,
            )
            IconButton(
                icon = Tabler.Outline.CurrentLocation,
                contentDescription = "Recentre",
                onClick = { recentre() },
                variant = ButtonVariant.Secondary,
            )
        }
    },
) { padding ->
    // The padding grows at its foot by the buttons, once they are there,
    // so the last stop scrolls up from behind them.
    LazyColumn(contentPadding = padding) { stopRows() }
}
```

<!--sample:FloatingControlsAtFullHeight-->
```svelte
<script lang="ts">
	import { BottomSheet, Button, FloatingControl, IconButton, SheetDetent, SheetState } from '@kontour-labs/ui';
	import { IconCurrentLocation, IconStack2 } from '@tabler/icons-svelte-runes';

	const sheet = new SheetState({
		detents: [SheetDetent.hidden, SheetDetent.half, SheetDetent.full],
		initialDetent: SheetDetent.half,
	});
</script>

<BottomSheet state={sheet} paneTitle="Stops">
	{#snippet floatingControls()}
		<!-- What the sheet is showing: into its top when it is full. -->
		<FloatingControl atFullHeight="top">
			<Button variant="secondary" onclick={() => openStop('Perth Underground')}>Live · 2 min</Button>
		</FloatingControl>
		<span style="flex: 1"></span>
		<!-- Still at hand when it is full: beside the sheet where there is room,
		     at its foot where there isn't. -->
		<FloatingControl atFullHeight="beside">
			<IconButton icon={IconStack2} aria-label="Layers" variant="secondary" onclick={openLayers} />
			<IconButton icon={IconCurrentLocation} aria-label="Recentre" variant="secondary" onclick={recentre} />
		</FloatingControl>
	{/snippet}

	<!-- It grows by the buttons, once they are there, so the last stop scrolls
	     up from behind them. -->
	<div style="padding-bottom: var(--k-sheet-bottom)"><StopRows /></div>
</BottomSheet>
```

Pulled to the top of the screen, a sheet takes its floating controls off the
top with it. For a recentre on a map the sheet now covers that is right, and
it is still what a control does unless told otherwise. For the rest,
`atFullHeight` on one of the row's children says where it goes instead:

| | Where | For |
|---|---|---|
| Rides off | Off the top with the sheet | What means nothing once the sheet covers what is behind it |
| Top | Stops at the top of the safe area and slides down into the top of the sheet, under its handle, then scrolls with the content, unless it is told to stay there while the content scrolls under it | What says what the sheet is showing: a status, a mode |
| Bottom | Comes up from the foot of the screen as it leaves the top, and floats at the foot of the sheet over its content | What the reader still wants at hand: play, share, the next one |
| Beside | Stops at the top of the safe area, then along a belt out of the sheet's side and down its outside edge, the nearest the side first and at the foot | A sheet narrower than its window: a tablet, a desktop, a phone on its side. Where there's no room, another placement, the bottom unless given |

<!--compose-->
It is `Modifier.atFullHeight(…)`, with a `FloatingControlPlacement`: `RidesOff`,
`Top`, or `top(scrolls = false)`, `Bottom` and `beside(otherwise)`. Before 0.5.14
every control rode off.
<!--/compose-->

<!--svelte-->
In Svelte it is a prop of `<FloatingControl>`, which goes round the control:
`'ridesOff'`, `'top'`, `'bottom'` or `'beside'`. The two with more to say are
`{ kind: 'top', scrolls: false }` and `{ kind: 'beside', otherwise: 'top' }`.
<!--/svelte-->

A group of buttons that go together is given one placement round them all, and
they move as one, beside the sheet too, where the row stands across. For them to
stand down the sheet's edge one under another, put them in a `ControlGroup`
and give each its own placement. At the top or the foot they go together just the
same:

```kotlin
ControlGroup {
    IconButton(
        icon = Tabler.Outline.Stack2,
        contentDescription = "Layers",
        onClick = { openLayers() },
        modifier = Modifier.atFullHeight(FloatingControlPlacement.beside()),
        variant = ButtonVariant.Secondary,
    )
    IconButton(
        icon = Tabler.Outline.CurrentLocation,
        contentDescription = "Recentre",
        onClick = { recentre() },
        modifier = Modifier.atFullHeight(FloatingControlPlacement.beside()),
        variant = ButtonVariant.Secondary,
    )
}
```

<!--sample:FloatingControlGroup-->
```svelte
<script lang="ts">
	import { BottomSheet, ControlGroup, FloatingControl, IconButton, SheetDetent, SheetState } from '@kontour-labs/ui';
	import { IconCurrentLocation, IconStack2 } from '@tabler/icons-svelte-runes';

	const sheet = new SheetState({ detents: [SheetDetent.half, SheetDetent.full] });
</script>

<BottomSheet state={sheet} paneTitle="Stops">
	{#snippet floatingControls()}
		<ControlGroup>
			<FloatingControl atFullHeight="beside">
				<IconButton icon={IconStack2} aria-label="Layers" variant="secondary" onclick={openLayers} />
			</FloatingControl>
			<FloatingControl atFullHeight="beside">
				<IconButton icon={IconCurrentLocation} aria-label="Recentre" variant="secondary" onclick={recentre} />
			</FloatingControl>
		</ControlGroup>
	{/snippet}
	<StopRows />
</BottomSheet>
```
Top and bottom keep their place across the row, so the
whiteboard this was asked for with, a status at the start going into the top
and the buttons at the end going to the foot, is one placement each.

**Where the sheet is says where they are.** Top and bottom move over the
last stretch of the sheet's way up, the row's height and its gap, to the first
detent at which the row would no longer fit above the sheet. They are part of
the sheet's own movement: under a finger they go as far as the finger has
taken the sheet and stop when it stops, and in a fling or a settle they go on
the sheet's curve and arrive with it. Nothing moves after the sheet has
stopped. A sheet whose detents all leave room for the row above it never moves
its controls at all. Bottom goes round like a belt, up out of the top of the
screen as far as it comes up from the foot, the one leaving fading as it goes
and the one coming fading in, so they read as one control handed round.
Beside moves over the same stretch as a belt: every control starts at once,
along the row's line, round the corner and down the sheet's edge, the one
nearest the side first, so it ends at the foot of the stack and the one
furthest from it at the top. None ever goes over another: the one in front
goes a little faster, by just enough that the one behind never clips it as it
turns, and lands a little sooner. The last lands with a top control beside it.

**The sheet makes room.** A top control pushes the content down by the control's
height and a gap, under the handle's band, so a `SheetHeader` or a pinned top
part sits under it with nothing to do. A bottom one adds its height and a gap to
the bottom of the padding the content is handed, as the safe area is: give it to
a list and the last row scrolls up from behind it. Both grow with the
move. A top control's room grows as fast as the content's top would rise
without it, so the content comes up with the sheet to its place and stands
still there, while the edge goes on up under the status bar and the control
slides in. It never moves against the sheet.
The sheet's detents count all of the room from the start, so a sheet sized
to its content lands once, at the height it ends at. Under a floating handle
the top room is in the padding too.

**A top control scrolls with the content.** Once it is in, the sheet's
content scrolling up takes the control with it, as the first thing in the
content: its room collapses first, as a collapsing top bar does, with the
control going up by as much and cut off under the handle, and then the content
scrolls. Content that fits, with nothing to bring up from below, leaves
the control and the room where they are. Scrolled back to the content's top, the room and the control come
back before anything moves the sheet, so a drag down from there moves the
sheet as it always did. Moved down with its content scrolled, the sheet brings
the control back to the row as it goes. Out of sight, a screen reader no longer
finds it, as it wouldn't find a row scrolled out of a list. For a control that
stays in the top of the sheet while the content scrolls under it, a mode the
reader changes while reading, turn its `scrolls` off.

**In a navigation, each page takes its own room.** The room is one space
above all of the sheet's content, so with pages in the sheet every page moves
down as a top control comes in, the page leaving as well as the one
arriving: in a push or a pop between a page with a status
and a page without one, the one without drops by the status's height and rises
again. Give `floatingControlsRoom` to the outermost layout of each
page that puts a control at the top, and the room is that page's top padding
instead, sliding in and out with it. While any layout in the sheet takes it,
the sheet takes none itself. It is the same room: it grows as the controls
come in and collapses under the content's scroll.

```kotlin
BottomSheet(
    state = sheet,
    floatingControls = { StatusPill(Modifier.atFullHeight(FloatingControlPlacement.Top)) },
) { padding ->
    NavDisplay(backStack, entryProvider = entryProvider {
        entry<Trip> { TripPage(Modifier.floatingControlsRoom(), padding) }
        entry<Route> { RoutePage(padding) }
    })
}
```

<!--sample:FloatingControlsRoom-->
```svelte
<script lang="ts">
	import { floatingControlsRoom, SheetHeader } from '@kontour-labs/ui';

	// In the page that puts a control at the top.
	const room = floatingControlsRoom();
</script>

<div {@attach room}>
	<SheetHeader label="Your trip" />
	<StopRows />
</div>
```

**The same control, moved.** Nothing is built twice, so a control keeps its state
and focus, and it is tapped where it is drawn. A bottom control is
drawn a second time while it leaves the top and comes up from the foot; the
copy is a picture, which can't be read or touched. In the reading order the
controls come before the sheet's content wherever they are drawn, which is
where they were while they rode above it: a screen reader finds them in the
same place however the sheet was dragged. Under reduced motion none of
them travels: each fades out where it rode and in where it goes, halfway
through the stretch.

## `dragHandleFloats` — content to the sheet's edge, under the handle

```kotlin
BottomSheet(state, dragHandleFloats = true) { padding ->
    val list = rememberLazyListState()
    val collapse = rememberTopBarCollapseState(list)
    Box {
        LazyColumn(
            state = list,
            modifier = Modifier.topBarCollapse(collapse),
            contentPadding = PaddingValues(top = collapse.openHeight, bottom = padding.calculateBottomPadding()),
        ) {
            stopRows()
        }
        TopBar(
            style = TopBarStyle.Hero,
            onBack = { back() },
            image = { StopPhoto(Modifier.fillMaxSize()) },
            collapseState = collapse,
        ) {
            +"Kings Park"
        }
    }
}
```

<!--sample:BottomSheetHero-->
```svelte
<script lang="ts">
	import { BottomSheet, SheetDetent, SheetState, TopBar } from '@kontour-labs/ui';

	const sheet = new SheetState({ detents: [SheetDetent.half, SheetDetent.expanded] });
</script>

<BottomSheet state={sheet} dragHandleFloats paneTitle="Kings Park">
	<TopBar barStyle="hero" label="Kings Park" onBack={back}>
		{#snippet image()}<img src={photo} alt="" />{/snippet}
	</TopBar>
	<div style="padding-bottom: var(--k-sheet-bottom)"><StopRows /></div>
</BottomSheet>
```

The handle sits in a band of the sheet's colour above the content, which is
right for a list and wrong for a picture: a hero in a sheet stopped a band short
of the sheet's edge, and at full height, where the sheet holds its content below
the status bar, a status bar short of the screen's top as well. With
`dragHandleFloats` the content runs to the sheet's top edge and the
handle is drawn over it, where it always was.

**The content is told how far the handle and the status bar reach**, in the top
of the padding it is handed, as it is told the bottom inset. A list padded by it
starts below the handle as before, and under the status bar at full height it
starts below that too. A picture that ignores it runs under both.

<!--svelte-->
In Svelte that is `var(--k-sheet-top)`, and `var(--k-sheet-reach)` for the handle
and the status bar alone.
<!--/svelte-->

**A `TopBar` or a `SheetHeader` at the top of the content keeps clear of both on
its own.** A bar keeps clear of the handle's row in such a sheet, and of the part
of the status bar the sheet is under, rather than the status bar alone: a hero's back button and title stay below the handle and the status bar,
and its picture runs under them to the sheet's edge, as it runs under the
status bar at the top of a screen. The handle is the sheet's, drawn over the
picture: still the one a finger catches and a screen reader finds.

**Nothing else moves.** The handle is laid out where it was, so the detents,
the parts pinned to the top and the bottom, and a peek measured from the
content rest where they did.

<!--compose-->
Added for 0.5.12, asked for by an app that drew its hero up into the band by hand.
<!--/compose-->

---

## Back — a sheet that follows the gesture

<!--svelte-->
In Svelte no browser tells a page how far a back gesture has got, so there is none
to follow. `followBack` and `cancelBack` are on the state all the same, for a
progress you have from somewhere else. For back to do something to a `BottomSheet`,
make what it undoes a step in the history, with SvelteKit's shallow routing.
<!--/svelte-->

<!--compose-->
A [`ModalBottomSheet`](modal-bottom-sheet.md) follows a predictive back gesture
by itself, towards hidden. A `BottomSheet` has no back of its own, since what
back means beside one is the app's to say: put the sheet away, lower it a size,
or leave it and go back a page. **The app's own back handler moves it with
`SheetState.followBack`**, a frame of the gesture at a time, towards the detent
back takes it to:

```kotlin
// Back lowers an expanded sheet to half, and the sheet follows the gesture.
val back = rememberNavigationEventState(NavigationEventInfo.None)
NavigationBackHandler(
    state = back,
    isBackEnabled = sheet.currentDetent == SheetDetent.Expanded,
    onBackCancelled = { scope.launch { sheet.cancelBack() } },
    onBackCompleted = { scope.launch { sheet.animateTo(SheetDetent.Half) } },
)
LaunchedEffect(back) {
    snapshotFlow { (back.transitionState as? NavigationEventTransitionState.InProgress)?.latestEvent?.progress }
        .filterNotNull()
        .collect { sheet.followBack(SheetDetent.Half, it) }
}
```

It moves the sheet by its own offset, as a drag does, so everything that
follows the sheet follows the gesture: top corners square at the top of the
screen round as it comes down, a floating sheet's morph runs back, and what
rides its edge goes with it. It stops short of the detent, so nothing settles
until the gesture is let go; then `animateTo` or `hide` finishes from where it
is. `cancelBack` puts an abandoned gesture's sheet back. `travel` says how far
the whole gesture takes it: `BottomSheetDefaults.BackTravel`, nearly all the
way, so the gesture is the move, or a third to preview it, for a sheet whose
going away should not look done before the gesture commits. Added for 0.5.13,
asked for by an app that moved its sheet under back with a translation of its
own, whose corners stayed square as it slid away from the top.
<!--/compose-->

---

## Accessibility

Pass **`paneTitle`**, which is how a screen reader says what the region that just
appeared *is* — without it the user is told
a new area exists and not what it holds. It is optional in the signature because
a sheet whose first child is a titled [`SheetHeader`](sheet-header.md) already
says so; it is not optional in any other case.

A non-modal sheet leaves the content behind it reachable, which is the whole
reason to choose one — so nothing here traps focus, and the reader can move
between the map and the sheet freely.

<!--compose-->
The detents are reachable without the gesture: [`DragHandle`](drag-handle.md)
exposes `expand` and `collapse` as semantic actions, so the sheet can be resized
from a screen reader's rotor rather than only by dragging, and it is a Tab stop
whose arrows step the detent and whose Home and End go to the tallest and the
shortest.
<!--/compose-->

<!--svelte-->
In Svelte the detents are reachable without the gesture: the
[`DragHandle`](drag-handle.md) is a button that a screen reader can press, and a
Tab stop whose arrows step the detent and whose Home and End go to the tallest
and the shortest.
<!--/svelte-->

A handle that floats over the content, `dragHandleFloats`, is drawn after the
content but stays first in the sheet's reading order: a screen reader reaches it
before what is under it, as it does with the handle in its band.

At [high contrast](../accessibility.md#what-high-actually-changes) the sheet
takes an edge in the scheme's `outline`, since its raised ground is otherwise
barely distinct from the page; nothing else about it changes.

Under [reduced motion](../tokens.md#motion) a sheet the app opens or closes fades in at its detent and out where it rests
instead of sliding, and a move between two open detents takes the new height at
once. A drag is untouched: the sheet follows the finger at every setting.
