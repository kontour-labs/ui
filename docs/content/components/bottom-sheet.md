# `BottomSheet`

*Also on this page: `ControlGroup`.*

A panel from the bottom edge that shares the screen with whatever is behind it. A map
behind it stays usable, and the sheet rests at a detent and is dragged between them.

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

It is non-modal, unlike [`ModalBottomSheet`](modal-bottom-sheet.md): there is no scrim,
nothing is blocked, and the user can work with both the sheet and the page. Use it for a
stop list over a map, and not for a form.

Its resting positions are the `detents` its state is made with. Hidden, half, expanded,
full and a peek are values and not a fixed list of names, so an app can add its own.
[The sheet guide](sheets.md#the-model) explains why that matters and what a peek
measures.

<!--svelte-->
In Svelte the state is a `new SheetState({ detents, initialDetent })`. The sheet fills
what it is written in, which needs a height and a `position`.
<!--/svelte-->

**Both ends stretch.** Pulled above its tallest detent, the sheet follows the finger a
little way, less with each pixel, and springs back when the finger lifts. A sheet that
stopped dead would seem to have stopped answering. The stretch is only drawn: it changes
no anchor, no detent and nothing the caller sees.

**A sheet with `dismissible` turned off does the same downward**, here as well as on
[`ModalBottomSheet`](modal-bottom-sheet.md): a drag past the lowest resting detent
stretches and springs back instead of putting the sheet away. The app can still close it
with the state's `hide()`. The flag only stops the user. On a modal sheet it also turns
off the tap outside and back, neither of which a plain sheet has.

A sheet at [full](sheets.md) does not draw the stretch. It already fills its container,
so moving it up would show a band of background under it. It still absorbs the pull, so
the couple of dozen pixels a finger travels back down as it leaves the glass are not
read as a flick.

**Laying it out**: a `SheetHeader` and a part pinned to the bottom inset themselves.
Give the rest of the content the sheet's 16dp inset at its sides yourself.
[Patterns](../patterns.md#a-form-and-the-buttons-under-it) has a sheet with a form in
it.

---

## `part` — content that belongs to the sizes that can show it

A sheet that collapses to a bar and opens to half a screen shows two different things.
Choosing between them by the current detent needs two code paths that have to agree. **A
part declares which sizes it is for instead.**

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

Without a `from`, a part is there at every size. It is still worth writing: every piece
of the sheet then has the same shape, and it is clear which ones you have to drag for.

### Nothing appears, and that is the point

**A part is laid out in place, at its full height, whatever the sheet is doing.** The
sheet's own bottom edge hides it. A sheet is a column pinned to the top of a card, the
card is only so tall, and a part further down the column is already drawn below what the
card shows. Dragging the sheet up uncovers it at the speed of the finger. Nothing fades
in, and nothing is built as the gesture starts, so nothing can arrive late.

<!--compose-->
A part is always composed, and is not revealed when the sheet settles.
<!--/compose-->

**So order the content the way it is read.** The sheet hides its content at the bottom,
so put a part that belongs to a taller detent below the parts that are always shown. A
gated part written above them is visible whatever its `from` says.

What `from` does decide is whether the part is in the **assistive tree**. Off the bottom
of the window a part cannot be seen or tapped, and it is not read out either.

<!--compose-->
The content lambda's receiver is a `SheetContentScope`, which is a `ColumnScope` with
`part` added, so `weight`, `align` and everything else a column offers are unchanged.
<!--/compose-->

---

## `part(pin = …)` — what stays put while the sheet moves

A part can be **pinned**: drawn by the sheet in a place of its own, and not where it is
written in the content. The pins are for three uses:

- a search bar held at the bottom of a sheet, like a navigation bar
- a search bar at the top of the sheet, like Apple Maps', that other content scrolls
  under
- something that normally scrolls with the content, such as a search bar at the top of a
  list, and becomes the only thing showing when the sheet collapses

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

**The parts detent, `SheetDetent.parts()`, shows the pinned parts and nothing else**:
the handle, the parts, and the safe area under them. It makes a collapsed sheet that is
only a search field, at whatever height the field turns out to be at the reader's font
scale. Until the parts have been measured, and on a sheet with none, it uses its
`fallback`.

As the sheet comes down to it from the next size up, the content behind the parts fades
into the sheet's own colour, so nothing of a list shows round a pinned bar or through
its fade. A sheet whose smallest size is a half or a peek keeps its content in view
there.

**The padding the content is handed** starts below a top part and ends above a bottom
one, with 16dp to spare. A list that takes it as its own padding scrolls its first and
last rows out from behind them, just as it does for the safe area. The padding has no
inset at the sides, so rows that should line up with a part take the sheet's 16dp there
themselves, as the examples do.

<!--svelte-->
In Svelte the padding is two variables on the sheet, `var(--k-sheet-top)` and
`var(--k-sheet-bottom)`.
<!--/svelte-->

**Write a pinned part at the top level of the content**, outside any list, because the
sheet draws it and not the place it is written. The one exception is a collapsed one,
which keeps a place of its own height where it is written: put it in the list, as its
first item. There is one part to each pin, and a second replaces the first. Pinned parts
are always on the sheet, so always in the assistive tree.

<!--compose-->
A list also disposes of what it has scrolled away, and a pinned part in it would go too.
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

**It stays at the foot of what the sheet shows, on every frame**, as a navigation bar
stays at the foot of a screen. As the sheet is dragged up, the content appears above it.
As the sheet is dragged down, it stays put until the sheet is shorter than it, and then
goes down with the sheet's top edge. It is inset by 16dp at the sides and below, above
the safe area.

**The content fades out under it, as it does under a floating [`NavBar`](nav-bar.md)**:
the sheet's colour, solid from the part's middle down and thinning out over 24dp above
it. A row passing behind shows faintly above the field and is gone under it. What is in
the part, such as a search field's own ground and words, is drawn whole over that.
Turning `fadeUnder` off leaves the content as it is, showing round the part. At high
contrast a line marks the edge instead.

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

**It sits under the drag handle, out of the scroll**, laid out as the content is. A
[`SheetHeader`](sheet-header.md) pinned there insets itself as it does anywhere in a
sheet, and moves in from a display's rounder corners. The content scrolls up under the
part and fades as it goes, as a page does under a [`TopBar`](top-bar.md). The sheet's
colour is behind the part, thinning out over its inner 12dp and gone 4dp past it.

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

**It stays in the content where it is written**, scrolling with it, until the sheet
collapses. Between the sheet's two lowest sizes it is carried from its place to the top,
under the handle, while the rest of the content fades out of the way. Collapsed, it is
the whole of the sheet. If it had scrolled out of view, it fades in at the top instead.
It is the same field throughout, so what was typed in it stays. The list keeps where it
was scrolled to for when the sheet opens again.

<!--compose-->
A lazy list may not have composed it at all, and then it fades in too.
<!--/compose-->

The sheet's lowest size is the one it collapses to, so give the sheet
`SheetDetent.parts()` as its lowest detent.

<!--compose-->
### Before 0.4.3

In 0.4.2 the sheet's pinned content was a `pinned { }` call in the content. It sat at
the foot of what the sheet showed, or on its top with `to = SheetPin.Top`, on a band of
the sheet's colour. [Migrating](../migrating.md) has the change to parts.
<!--/compose-->

---

## A list in a sheet, and the sheet

**A drag that starts with the list at its top moves the sheet.** Down, the sheet goes
down, and it closes if it is let go far enough. Up, the sheet opens first and the list
scrolls once it is at full height. See `scrollExpands` below for the other way round.

**A drag that scrolls the list stops at the list's top.** Swipe back up a long list and
it comes to its first row and stops there, however far the finger goes on. The sheet
does not move until that finger lifts and drags again.

<!--compose-->
Until 0.5.7 the rest of the drag went on to the sheet, and could drag it down or shut
it.
<!--/compose-->

**A fling never moves the sheet.** One that reaches the top of the list stops there.

**Nor does a scroll the content makes for itself**, in code or by a keyboard's arrows.
Whatever of it the list cannot scroll stops at the list's end. Only a finger on the
sheet drags it.

<!--svelte-->
In Svelte there is one exception: when the keyboard moves the focus to something below
the sheet's visible foot, the sheet comes up so that it can be seen.
<!--/svelte-->

<!--compose-->
The same goes for `bringIntoView`, a focus moving to a row out of sight and
`animateScrollTo`. Until 0.5.13 the rest of a `bringIntoView` went on to the sheet as a
drag's would, and could close it.
<!--/compose-->

---

## `scrollExpands` — a list that scrolls where it is

By default, dragging a sheet's list up opens the sheet first and scrolls the list once
it is at full height, as UIKit's sheets do. Over a map, the reader may want to read the
list with the map still in view. Turned off, `scrollExpands` scrolls the list where it
is at any size above the sheet's lowest, and the sheet stays put, as Apple Maps' does.

```kotlin
BottomSheet(state = sheet, scrollExpands = false) { padding ->
    LazyColumn(contentPadding = padding) { items(stops) { StopRow(it) } }
}
```

- **Collapsed, the sheet still comes up.** At its lowest size the sheet is all that
  shows, and dragging it up is how it opens.
- **Down from the list's top is the sheet's.** A drag that starts there moves the sheet,
  and so do the rest of that drag both ways and the throw it ends with. A pull down and
  back up in one gesture brings the sheet back and does not scroll the list. A drag that
  scrolled the list to its top stops there.
- **Up past the list's end is the end.** The sheet does not open from there.
- **On its way open, a finger on the list is the list's.** Swipe the sheet open from its
  list and scroll straight away: the list scrolls, and the sheet goes on to where it was
  heading. A finger on the handle or on a part pinned to the top still catches it, as
  does one on anything inside that doesn't take the drag, once it moves. Any finger
  catches it on its way down to its lowest size or away, where the sheet is all that
  shows.
- **Give the content its `padding`.** A sheet's content is laid out as tall as the sheet
  goes and slid down, so at half the foot of a list is under the screen. With
  `scrollExpands` off, the padding grows at its foot by as much as is under the screen,
  so a list given it can bring its last rows up. It is for a list that fills the sheet.
  It is measured only as the sheet comes to rest, so a moving sheet doesn't lay its list
  out again on every frame.

**A mouse's wheel or a trackpad scrolls the content and leaves the sheet where it is**,
whatever `scrollExpands` says. A wheel opens the sheet a detent only in two cases: when
it is carried on past the end of a list it has scrolled, so a reader at the foot of a
long list sees the rest, or over content shorter than the sheet's full height, such as a
form, that the screen cuts off. A list too short to scroll leaves the sheet alone, as
does a turn of the wheel up, so a wheel never closes a sheet or drops it. A list that
fits without scrolling but runs under the screen at half is opened by a drag, because
the sheet can't see where the rows in a list that fills it end.

<!--compose-->
Until 0.5.8 every finger on a moving sheet caught it, so the list couldn't be scrolled
until the sheet had landed.
<!--/compose-->

**Something floating at the sheet's foot takes `atVisibleFoot`.** A button placed with
the padding sits where the foot was when the sheet last rested, so it is left behind
while the sheet moves and jumps when it settles. `atVisibleFoot` draws it where the foot
is now, on every frame, without laying anything out again. It follows a sheet dragged by
the handle or the list, thrown, or moved in code.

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

To try it, the gallery's bottom sheet has a *List scrolls in place* knob, with a button
at the foot. Flick the sheet from collapsed to half and scroll the board while it lands.

## `presentation` — a drawer out of the screen, or a panel over it

**`BottomSheet` floats by default.** `Floating` lifts the sheet off all three edges and
rounds every corner. It reads as a panel over the screen, and it can shrink to the size
of a control: at the height of a bar it looks like a search field, where a sheet flush
to the bottom of the window looks like a drawer that failed to open. Expanded, it stops
floating: see below.

`Edge` is flush to the bottom and to both sides, with the top corners rounded and the
bottom corners square. **It is the default for
[`ModalBottomSheet`](modal-bottom-sheet.md).** A modal sheet recedes the page behind it
into a frame of its own, and a floating panel in front of that would be two frames
around one thing. Ask for `Edge` by name on a `BottomSheet` that should read as a drawer
out of the window at every size, or for `Floating` on a modal one. The side sheets are
always flush to their edge.

<!--compose-->
**A floating sheet costs about what an edge sheet does to drag.** Its bottom edge is
seen, so its surface changes height on every frame it moves. Its shadow, two blurred
layers, is not blurred again each time. It is blurred once, round a small tile of the
sheet's own shape, and drawn at any size by stretching the tile's straight middle
between its corners. While a floating sheet takes on its expanded corners, its shape is
one object that reads how far along it is, and a squircle corner's curve is worked out
once per radius and not per size. A drag still redraws the surface's colour and outline.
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

**To collapse instead of dismissing, choose the detents, not the presentation.** A sheet
rests only where its own detent list says, so one with no hidden detent has nowhere to
be dragged away to, and stretches past its lowest detent exactly as it does above its
top. That works at either presentation. `presentation` only decides what it looks like.

<!--compose-->
Both are checked on every build.
<!--/compose-->

The margin is the theme's `sheetFloatingInset`, unioned with the window insets and not
added to them. It is a minimum clearance, so on a phone with a 24dp gesture bar the
sheet floats 24dp up and not 36.

<!--compose-->
This also lifts a floating search field above the keyboard, since the sheet's insets
carry the IME.

**Only the part of an inset that reaches the sheet's container counts**, as for an
[anchored overlay](../overlays.md). An app whose root has made room for the keyboard
ends the container where the keyboard begins, and the sheet lifts no further. That is so
for `imePadding()`, a scaffold padded by `safeDrawing`, or a window that resized. The
same goes for every edge: a container below the status bar gives the sheet's chrome
nothing to clear at the top. A dialog, a side sheet and a toast keep the same rule.

The library cannot see one double lift. An Android window that pans for the keyboard
moves everything up, sheet included, and reports the keyboard as well. Set
`android:windowSoftInputMode="adjustResize"` on the activity, as
[`TextField`](text-field.md) asks. A debuggable app whose window pans, or has not said,
gets one line in its log saying so.

A floating sheet does have one cost. An edge sheet's surface is as tall as its container
at every detent and is only moved, so its size never changes and its shadow is
rasterised once. The surplus is off the bottom of the screen. A floating sheet's bottom
edge is seen, so the sheet is exactly as tall as it is visible, and that changes on
every frame of a drag.
<!--/compose-->

**The margin closes up on the way out.** Below its lowest resting detent the sheet is
leaving, so the margin shrinks to zero and the sheet lands on the window's edge as it
goes. Otherwise a strip of background would show under it all the way down. The margin
follows the sheet's visible height, not a clock: a sheet dragged down by hand closes it
at the speed of the hand, and one let go at the speed of the spring.

### Expanded, a floating sheet becomes an edge sheet

A sheet pulled up to fill the screen should not have a strip of background round three
sides and rounded corners at the bottom. So **across the last step of its travel**, from
the resting detent just below the top to the top, a floating sheet morphs into an edge
sheet. Its margins close up and its corners become the edge sheet's as it arrives.

**The edges it reaches are the ones the edge sheet reaches**, so no size of device needs
a rule of its own:

| Window | Where the expanded sheet ends up |
|---|---|
| Phone, portrait or landscape | The bottom and both sides, top corners concentric with the display's, up to 40dp |
| Tablet or desktop, wider than the 480dp cap | The bottom only, at the cap's width, wherever `alignment` put it |
| Cutouts, side insets, a gesture bar | The surface reaches the window's edge and the **content** is handed the insets, exactly as an edge sheet's is |

It follows the sheet's position and not a clock, like the margin on the way out. Held
halfway through the step by a finger, the sheet is halfway there. Let go, it finishes at
the speed of the spring carrying it.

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

**For a sheet with only one detent it can rest at, where it rests decides.** A floating
`ModalBottomSheet` on its default detents, hidden and expanded, is one: it has no step
to morph across. Content tall enough to reach the top of the window is an edge sheet
from the first frame of opening to the last of closing, and short content floats the
whole way. Content that rests within `nearTop` (64dp) of the top is partly morphed. Set
`from` to morph over a step of your own.

**The content widens with the sheet as it fills to the sides.** Floating, the margin
clears the window's insets and the content has the surface's whole width. As an edge
sheet, the content is padded by the insets themselves and nothing more, so an expanded
sheet has no floating margin left inside it. On the way, the padding is the insets times
how far the morph has got, following the finger, and margin plus padding never falls
short of the inset. A line of text that wraps differently at a new width can change the
height of a sheet sized to its content.

---

## `alignment` — where a sheet sits once the window is wider than it

A sheet stops at 480dp, the same width as a side sheet. On a phone 480dp is wider than
the screen, so the sheet fills the screen and **nothing in this section applies**. On a
tablet in landscape or a desktop window the sheet is a panel with room either side of
it. `alignment` says where the panel goes: in the middle by default, or against the
start or end edge. Start and end follow the layout direction, so an end-aligned sheet
moves to the left in a right-to-left locale on its own.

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

**A sheet narrower than the window meets its top square.** At the top of the window,
rounded corners would leave two notches of page showing either side of the sheet. So
they flatten over the last corner's height of its travel, are square once it is there,
and are round again as it comes down, under the finger. Only a sheet that comes to rest
on the window's top edge does this. One whose highest detent stops short, or whose box
starts lower down the window, keeps its corners round. **Don't square the corners
yourself** with a `shape` of your own: a shape with square corners is square at every
height.

<!--compose-->
A narrow sheet has met the top square since 0.5.10.
<!--/compose-->

It is the same choice a `Popover`, a `DropdownMenu` and a `Select` give: how something
lines up along the edge it sits on.

**`floatingControlsAlignment` is relative to the sheet, not the window.** The controls
row is exactly the sheet's width and stands exactly over it. Aligning it to the start
puts a recentre button over the sheet's own left corner, which on an end-aligned sheet
in a wide window is nowhere near the window's left edge. The default is the end.

<!--compose-->
**Do not align the sheet with a modifier**, such as
`Modifier.align(Alignment.BottomCenter)` on a sheet's `modifier` inside a `Box`. The
sheet places itself against the top of its container and moves down by its own offset,
so aligning it to the bottom as well counts its height twice. It would also override
`alignment`. The sheet fills whatever it is put in, and needs nothing else from you.
<!--/compose-->

<!--svelte-->
In Svelte, leave the sheet unpositioned too: it fills what it is written in, and needs
nothing else from you.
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

A sheet pulled to the top of the screen takes its floating controls off the top with it.
That is right for a recentre on a map the sheet now covers, and it is what a control
does by default. For other controls, `atFullHeight` on one of the row's children says
where it goes instead:

| | Where | For |
|---|---|---|
| Rides off | Off the top with the sheet | What means nothing once the sheet covers what is behind it |
| Top | Stops at the top of the safe area and slides down into the top of the sheet, under its handle. Then it scrolls with the content, unless it is told to stay there while the content scrolls under it | What says what the sheet is showing: a status, a mode |
| Bottom | Comes up from the foot of the screen as it leaves the top, and floats at the foot of the sheet over its content | What the reader still wants at hand: play, share, the next one |
| Beside | Stops at the top of the safe area, then goes along a belt out of the sheet's side and down its outside edge, the nearest the side first and at the foot | A sheet narrower than its window: a tablet, a desktop, a phone on its side. Where there's no room, another placement, the bottom unless given |

<!--compose-->
It is `Modifier.atFullHeight(…)`, with a `FloatingControlPlacement`: `RidesOff`, `Top`,
or `top(scrolls = false)`, `Bottom` and `beside(otherwise)`. Before 0.5.14 every control
rode off.
<!--/compose-->

<!--svelte-->
In Svelte it is a prop of `<FloatingControl>`, which goes round the control:
`'ridesOff'`, `'top'`, `'bottom'` or `'beside'`. The two with more to say are
`{ kind: 'top', scrolls: false }` and `{ kind: 'beside', otherwise: 'top' }`.
<!--/svelte-->

Give a group of buttons that go together one placement round them all, and they move as
one. Beside the sheet, the row then stands across. To stand them down the sheet's edge
one under another, put them in a `ControlGroup` and give each its own placement. At the
top or the foot they go together just the same:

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
Top and bottom keep their place across the row. A status at the start that goes into the
top, and buttons at the end that go to the foot, need one placement each.

**The controls move with the sheet.** Top and bottom move over the last stretch of the
sheet's way up, the row's height and its gap, to the first detent at which the row would
no longer fit above the sheet. Under a finger they go as far as the finger has taken the
sheet and stop when it stops. In a fling or a settle they go on the sheet's curve and
arrive with it. Nothing moves after the sheet has stopped. A sheet whose detents all
leave room for the row above it never moves its controls at all.

A bottom control goes up out of the top of the screen as far as it comes up from the
foot. The one leaving fades as it goes and the one coming fades in, so they read as one
control.

Beside controls move over the same stretch. Every control starts at once, along the
row's line, round the corner and down the sheet's edge. The one nearest the side goes
first, so it ends at the foot of the stack and the one furthest from it at the top. None
ever goes over another: the one in front goes a little faster, by just enough that the
one behind never clips it as it turns, and lands a little sooner. The last lands with a
top control beside it.

**The sheet makes room.** A top control pushes the content down by the control's height
and a gap, under the handle's band, so a `SheetHeader` or a pinned top part sits under
it with nothing to do. A bottom one adds its height and a gap to the bottom of the
padding the content is handed, as the safe area is. Give that padding to a list and the
last row scrolls up from behind the control.

Both grow with the move. A top control's room grows as fast as the content's top would
rise without it. So the content comes up with the sheet to its place and stands still
there, while the edge goes on up under the status bar and the control slides in. The
content never moves against the sheet. The sheet's detents count all of the room from
the start, so a sheet sized to its content lands once, at the height it ends at. Under a
floating handle the top room is in the padding too.

**A top control scrolls with the content.** Once it is in, the sheet's content scrolling
up takes the control with it, as the first thing in the content. Its room collapses
first, as a collapsing top bar does, with the control going up by as much and cut off
under the handle. Then the content scrolls. Content that fits, with nothing to bring up
from below, leaves the control and the room where they are.

Scrolled back to the content's top, the room and the control come back before anything
moves the sheet, so a drag down from there moves the sheet as usual. When the sheet is
moved down with its content scrolled, it brings the control back to the row as it goes.
Out of sight, a screen reader no longer finds the control, as with a row scrolled out of
a list. For a control that stays in the top of the sheet while the content scrolls under
it, such as a mode the reader changes while reading, turn its `scrolls` off.

**In a navigation, each page takes its own room.** The room is one space above all of
the sheet's content, so with pages in the sheet every page moves down as a top control
comes in, the page leaving as well as the one arriving. In a push or a pop between a
page with a status and a page without one, the one without drops by the status's height
and rises again.

To avoid that, give `floatingControlsRoom` to the outermost layout of each page that
puts a control at the top. The room is then that page's top padding, sliding in and out
with it. While any layout in the sheet takes it, the sheet takes none itself. It is the
same room: it grows as the controls come in and collapses under the content's scroll.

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

**It is the same control, moved.** Nothing is built twice, so a control keeps its state
and focus, and it is tapped where it is drawn. A bottom control is drawn a second time
while it leaves the top and comes up from the foot, but the copy is a picture, which
can't be read or touched. In the reading order the controls come before the sheet's
content wherever they are drawn, so a screen reader finds them in the same place however
the sheet was dragged. Under reduced motion none of them travels: each fades out where
it rode and in where it goes, halfway through the stretch.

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

The handle sits in a band of the sheet's colour above the content. That is right for a
list, but a picture stops a band short of the sheet's edge. At full height, where the
sheet holds its content below the status bar, it also stops a status bar short of the
screen's top. With `dragHandleFloats` the content runs to the sheet's top edge and the
handle is drawn over it, in the same place.

**The content is told how far the handle and the status bar reach**, in the top of the
padding it is handed, as it is told the bottom inset. A list padded by it starts below
the handle, and at full height below the status bar too. A picture that ignores it runs
under both.

<!--svelte-->
In Svelte that is `var(--k-sheet-top)`, and `var(--k-sheet-reach)` for the handle and
the status bar alone.
<!--/svelte-->

**A `TopBar` or a `SheetHeader` at the top of the content keeps clear of both on its
own.** In such a sheet a bar keeps clear of the handle's row, and of the part of the
status bar the sheet is under. A hero's back button and title stay below the handle and
the status bar, and its picture runs under them to the sheet's edge, as it runs under
the status bar at the top of a screen. The handle is still the sheet's: a finger catches
it and a screen reader finds it.

**Nothing else moves.** The handle is laid out where it was, so the detents, the parts
pinned to the top and the bottom, and a peek measured from the content rest where they
did.

<!--compose-->
Added for 0.5.12.
<!--/compose-->

---

## Back — a sheet that follows the gesture

<!--svelte-->
In Svelte no browser tells a page how far a back gesture has got, so there is none to
follow. `followBack` and `cancelBack` are on the state all the same, for a progress you
have from somewhere else. For back to do something to a `BottomSheet`, make what it
undoes a step in the history, with SvelteKit's shallow routing.
<!--/svelte-->

<!--compose-->
A [`ModalBottomSheet`](modal-bottom-sheet.md) follows a predictive back gesture by
itself, towards hidden. A `BottomSheet` has no back of its own, because the app decides
what back means beside one: put the sheet away, lower it a size, or leave it and go back
a page. **The app's own back handler moves it with `SheetState.followBack`**, a frame of
the gesture at a time, towards the detent back takes it to:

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

It moves the sheet by its own offset, as a drag does, so everything that follows the
sheet follows the gesture. Top corners that are square at the top of the screen round as
it comes down, a floating sheet's morph runs back, and what rides its edge goes with it.
It stops short of the detent, so nothing settles until the gesture is let go. Then
`animateTo` or `hide` finishes from where it is. `cancelBack` puts an abandoned
gesture's sheet back.

`travel` says how far the whole gesture takes it. `BottomSheetDefaults.BackTravel` is
nearly all the way, so the gesture is the move. A third previews it, for a sheet that
should not look gone before the gesture commits. Added for 0.5.13.
<!--/compose-->

---

## Accessibility

Pass **`paneTitle`**, so a screen reader says what the region that just appeared is.
Without it, the user is told only that a new area exists. It is optional in the
signature because a sheet whose first child is a titled [`SheetHeader`](sheet-header.md)
already says so. In any other case, always pass it.

A non-modal sheet leaves the content behind it reachable, so nothing here traps focus,
and the reader can move between the map and the sheet freely.

<!--compose-->
The detents are reachable without the gesture. [`DragHandle`](drag-handle.md) exposes
`expand` and `collapse` as semantic actions, so the sheet can be resized from a screen
reader's rotor. It is also a Tab stop whose arrows step the detent and whose Home and
End go to the tallest and the shortest.
<!--/compose-->

<!--svelte-->
In Svelte the detents are reachable without the gesture. The
[`DragHandle`](drag-handle.md) is a button that a screen reader can press, and a Tab
stop whose arrows step the detent and whose Home and End go to the tallest and the
shortest.
<!--/svelte-->

A handle that floats over the content, `dragHandleFloats`, is drawn after the content
but stays first in the sheet's reading order. A screen reader reaches it before what is
under it, as it does with the handle in its band.

At [high contrast](../accessibility.md#what-high-actually-changes) the sheet takes an
edge in the scheme's `outline`, since its raised ground is otherwise barely distinct
from the page. Nothing else about it changes.

Under [reduced motion](../tokens.md#motion) a sheet the app opens or closes fades in at
its detent and out where it rests instead of sliding, and a move between two open
detents takes the new height at once. A drag is untouched: the sheet follows the finger
at every setting.
