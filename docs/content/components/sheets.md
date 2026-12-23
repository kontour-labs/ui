# Sheets

Panels that come in from an edge and rest at positions you name.

| | For | Instead of |
|---|---|---|
| [`BottomSheet`](bottom-sheet.md) | Content that shares the screen with what is behind it | A `ModalBottomSheet`, when the map underneath is still the point |
| [`ModalBottomSheet`](modal-bottom-sheet.md) | A task that owns the screen until it is done | A `Dialog`, on a phone, where a sheet is easier to reach |
| [`SideSheet`](side-sheet.md) | A rail beside a page that stays usable: filters, an inspector | A `ModalSideSheet`, when the page beside it is still the point |
| [`ModalSideSheet`](modal-side-sheet.md) | Filters and detail over the content on a wide window, until they are done | A `ModalNavRail`, which is for destinations |
| [`SheetHeader`](sheet-header.md) | The title row every sheet needs | Rebuilding the title, actions and handle per sheet |
| [`DragHandle`](drag-handle.md) | The grab bar at the top of a sheet | — |

`DragHandle` is [drawn rather than draggable](#draghandle-is-drawn-not-draggable): the
sheet under it owns the gesture.

The rest of this page is the model the six of them share: where a sheet is allowed to
stop, and why those positions are values and not an enum.

---

## The model

```kotlin
val sheet = rememberSheetState(
    detents = listOf(
        SheetDetent.Hidden,
        SheetDetent.peek(140.dp),
        SheetDetent.Half,
        SheetDetent.Expanded,
    ),
    initialDetent = SheetDetent.Hidden,
)

Box(Modifier.fillMaxSize()) {
    Map(contentPadding = PaddingValues(bottom = with(density) { sheet.visibleHeight.toDp() }))

    BottomSheet(sheet) {
        SheetHeader(modifier = Modifier.sheetPeekAnchor()) { +"Perth Underground" }
        LazyColumn { … }
    }
}
```

<!--sample:SheetModel-->
```svelte
<script lang="ts">
	import { BottomSheet, SheetDetent, SheetHeader, sheetPeekAnchor, SheetState } from '@kontour-labs/ui';

	const sheet = new SheetState({
		detents: [SheetDetent.hidden, SheetDetent.peek(140), SheetDetent.half, SheetDetent.expanded],
	});
</script>

<!-- The sheet fills what it is written in, which needs a height and a `position`. -->
<div style="position: relative; height: 100dvh">
	<div class="map" style:padding-bottom="{sheet.visibleHeight}px"></div>

	<BottomSheet state={sheet} paneTitle="Perth Underground">
		<SheetHeader label="Perth Underground" {@attach sheetPeekAnchor(sheet)} />
		<StopRows />
	</BottomSheet>
</div>
```

<!--compose-->
`SheetState` is built on foundation's `AnchoredDraggableState`, which holds where the
sheet is and animates it between anchors. `SheetState` adds what is specific to sheets.
It turns detents into anchor positions as the container and content resize, reads a
release, and hands scroll off between the sheet and whatever scrolls inside it. The drag
and the throw are the sheet's own, so that a flick is read as described below.
<!--/compose-->

### Detents are values, not an enum

```kotlin
class SheetDetent(
    val id: String,
    val resolve: Density.(containerHeight: Float, sheetHeight: Float) -> Float,
)
```

```svelte
<script lang="ts">
	// How much shows, in pixels.
	const aThird = new SheetDetent('third', (container, sheet) => Math.min(sheet, container / 3));
</script>
```

A detent says **how much of the sheet is visible**, not where its top edge is: "showing
360dp", "showing just the header", "showing all of it". `SheetState` converts to offsets
internally.

| | |
|---|---|
| Hidden | Off screen |
| Expanded | As tall as its content, or the container, whichever is smaller |
| Half | Half the container |
| Full | All of the container, whatever is in the sheet |
| Peek | As tall as whatever the content marked with `sheetPeekAnchor` |
| Parts | The [pinned parts](bottom-sheet.md) and nothing else |
| A height | A fixed height |
| A fraction | A fraction of the container |

<!--compose-->
They are `SheetDetent.Hidden`, `Expanded`, `Half`, `Full`, `peek(fallback)`,
`parts(fallback)`, `height(id, dp)` and `fraction(id, f)`.
<!--/compose-->

<!--svelte-->
In Svelte they are `SheetDetent.hidden`, `expanded`, `half`, `full`,
`peek(fallback)`, `parts(fallback)`, `height(id, px)` and `fraction(id, f)`.
<!--/svelte-->

Because detents are values, a screen can define its own. A map's stop sheet can rest at
the height of its own header, and a trip planner at 360dp.

**The list can change while the sheet is in use.** Which detents apply depends on what
is in the sheet, so the state's `detents` are reassignable. The sheet can be dragged or
sent to a detent that is added. It no longer rests at one that is taken away, and a
sheet resting there moves to the nearest that is left.

<!--compose-->
`rememberSheetState` takes the list it is given on every composition. Before 0.5.3 a
detent added after the state was made was refused, so an app had to make its sheets with
every detent they might ever need. That is no longer necessary.
<!--/compose-->

**Identity is the `id`, not the function.** Two peeks made one after the other are two
objects with two different resolvers, but they are the same detent. Otherwise a list
that is made again would re-anchor and snap the sheet shut.

**Expanded is the content's height, not the window's.** A sheet with three rows in it is
three rows tall, not a full-screen panel with three rows at the top.

**A sheet can reach the top of the window.** A sheet at full, or expanded with content
taller than the window, has its top edge on the window's, under the status bar, with its
top corners the display's own. Its drag handle and header are padded below the status
bar, and the sheet itself is not moved down. A floating sheet that does not become an
edge sheet keeps its margin at the top as everywhere else.

### The detent list is reassignable

```kotlin
val sheet = rememberSheetState(
    detents = when (selection) {
        is Location -> listOf(SheetDetent.Hidden, peek)          // nothing to expand into
        is Itinerary -> listOf(SheetDetent.Hidden, half, expanded) // no peek; the header is the content
        else -> listOf(SheetDetent.Hidden, peek, half, expanded)
    },
)
```

<!--sample:SheetDetentsChange-->
```svelte
<script lang="ts">
	import { SheetDetent, SheetState } from '@kontour-labs/ui';

	let { selected }: { selected: 'stop' | 'trip' | undefined } = $props();

	const { hidden, half, expanded } = SheetDetent;
	const peek = SheetDetent.peek(140);
	const sheet = new SheetState({ detents: [hidden, peek, half, expanded] });

	$effect(() => {
		if (selected === 'stop') sheet.detents = [hidden, peek]; // nothing to expand into
		else if (selected === 'trip') sheet.detents = [hidden, half, expanded]; // no peek: the header is the content
		else sheet.detents = [hidden, peek, half, expanded];
	});
</script>
```

Which detents apply depends on what is in the sheet. Filter the list instead of defining
a second sheet.

When the list changes, the sheet keeps its position if that detent survives, and
otherwise falls to the nearest surviving one. If it fell to the first in the list, a
half-open sheet would shut every time its content changed.

Detents that resolve to the same offset are dropped, keeping the first. With two anchors
at one position it would be unclear where the sheet is, and it would flicker between two
names for the same place. This happens easily: content that is exactly half the
container makes half and expanded the same.

### `peek` is the one that matters

A sheet over a map usually rests showing exactly its header: enough to identify what is
selected, without covering it. A fixed peek height cannot do that, because a stop header
and a trip header are different heights, and both change again at 200% type.

```kotlin
BottomSheet(sheet) {
    SheetHeader(modifier = Modifier.sheetPeekAnchor()) { +"Perth Underground" }
    LazyColumn { … }
}
```

```svelte
<BottomSheet state={sheet}>
	<SheetHeader label="Perth Underground" {@attach sheetPeekAnchor(sheet)} />
	…
</BottomSheet>
```

The measurement is **the anchor's bottom edge relative to the top of the sheet**, not
the anchor's own height, so anything above the anchor counts too. The drag handle is
above it. A peek set to the header's height alone would leave no room for the handle,
and cut off the last line of the header.

<!--compose-->
The peek is derived from two separately stored measurements, not computed where the
anchor reports. `onGloballyPositioned` fires children-first, so the anchor reports
before the sheet it is inside, and it only fires again when a position changes.
Computing the difference in the anchor's callback would find the sheet's top still
unset, and the peek would stay at its fallback.
<!--/compose-->

---

## The components

| | |
|---|---|
| `BottomSheet` | Non-modal, in the layout, over the content behind it |
| `ModalBottomSheet` | Renders into the `OverlayHost`; dims and blocks |
| `SideSheet` | Slides in from an edge, for wide windows |
| `SheetHeader` | Title, supporting line, actions, close |
| `DragHandle` | The grab bar, and the way to resize the sheet without a gesture |

**`BottomSheet` is non-modal by design.** Nothing behind it is dimmed or blocked. Over a
map, the user pans the map with the sheet resting at its peek detent. The map insets its
controls by `sheet.visibleHeight`, so they stay above the sheet.

**`ModalBottomSheet` takes over.** It goes through the overlay stack, so it shares a
scrim with dialogs and menus, and back or Escape closes it. Dragging it shut calls
`onDismissRequest`, so `visible` and the sheet always agree about whether it is open.

**`SideSheet` is for wide windows.** A bottom sheet on a desktop window is a short
letterbox across something very wide. A side sheet slides and is not dragged through
detents, because it has one useful position, and a horizontal drag on a wide screen
usually meant something else.

### `DragHandle` is drawn, not draggable

The whole sheet is already draggable. If only the handle were, the user would have to
hit a target 4dp tall.

A screen reader does resize the sheet with the handle, since it cannot perform a drag,
so the handle is not marked decorative. It widens slightly on hover, which is the one
hint a pointer user gets that a sheet is draggable.

<!--compose-->
It offers only the actions that would do something: expand while there is a taller
detent to go to, collapse while there is a shorter one, and dismiss while the sheet may
be hidden and the user may hide it. The default modal sheet, open at its one size,
offers dismiss and nothing else.
<!--/compose-->

<!--svelte-->
In Svelte it is a button, which makes the sheet taller or shorter: see
[`DragHandle`](drag-handle.md).
<!--/svelte-->

---

## An empty detent list

`detents` must not be empty. Take care when you filter the list, as recommended above: a
filter can match nothing.

Making the state with an empty list, and assigning one later, both refuse with the same
message.

<!--compose-->
The check covers `rememberSheetState`, whose `initialDetent` defaults to
`detents.first()`, and an assignment to `state.detents`.
<!--/compose-->

Keep the hidden detent in the list if nothing else applies.

## Nested scrolling

A list inside a sheet needs no setup:

- Dragging **down** scrolls the list, and stops at its top. A drag that starts with the
  list at its top moves the sheet.
- Dragging **up** moves the sheet until it is expanded, then scrolls the list.

<!--compose-->
A sheet takes its content as a slot, and is not a modifier, so that it can do this.
Without the handoff, a sheet with a list inside is either undraggable or unscrollable,
depending on which modifier won.
<!--/compose-->

<!--svelte-->
In Svelte whatever is in a sheet scrolls by itself, so a list needs no scroller of its
own. The scrolling is the browser's, except where a drag goes on from the sheet into the
list.
<!--/svelte-->

**A wheel or a trackpad moves the sheet first, a size at a time.** Scrolling down over a
half-height sheet opens it, and scrolls the list only once the sheet is as far up as it
goes. Scrolling up scrolls the list to its top. The next scroll up from there lowers the
sheet a size, but never past its lowest and never closed. One gesture is one size: the
rest of a flick, which a trackpad goes on sending after the fingers have lifted, moves
nothing. Fingers that go on pushing, or a wheel that goes on turning, carry on to the
next size and into the list. A scroll across, a zoom, and anything with a wheel of its
own, such as a `WheelPicker` or a long text field, are left alone, and so is a sheet with
only one size. Until 0.6.0 the list scrolled first. `BottomSheet`'s
[`scrollExpands`](bottom-sheet.md#scrollexpands--a-list-that-scrolls-where-it-is) turned
off still does that.

Dragging a scrollbar's thumb scrolls the list and leaves the sheet where it is.

<!--svelte-->
What a sheet scrolls has the library's [scrollbar](scrollbar.md), so a browser that keeps its
own on show takes no room from it. Until the sheet is as far up as it goes there is none,
because a scroll moves the sheet.
<!--/svelte-->

<!--compose-->
A list that fills the sheet and is too short to scroll is the one the wheel doesn't open.
The sheet can't see where its rows end, and would open onto nothing. Where its last rows
are under the screen, a drag opens it.

A wheel or a trackpad that stops hands the sheet no fling, even under a list with a
fling of its own. Nor does a scrollbar's thumb when it is let go, however fast it was
moving.

A sheet's content is as tall as the window at every detent, and a sheet that is not
fully open is pushed down with part of its content below the screen. A
[`scrollbar`](scrollbar.md) on a list in a sheet stops its track at the bottom of the
screen, so its thumb shows how much of the list is on screen. When a list at half height
has scrolled to its end, the thumb stops short of the bottom of the track, because the
last rows are still below the screen.

**Inside a draggable sheet, the sheet owns the rubber band at the top of a list, and the
list owns the one at its end.** Pulled down past its top, a list has run out and the
sheet moves, so a scrollable in a sheet has no overscroll there. Pushed up past its end,
there is nothing else for the finger to move, so the list bounces or stretches as the
platform's lists do anywhere. A finger that catches that bounce on its way back closes
it first, and the sheet moves with the rest of the drag.

Horizontal scroll is not affected, so a carousel in a sheet keeps whatever bounce the
platform gives it. On desktop, which has no overscroll, nothing bounces at either end.
<!--/compose-->

**A swipe across a carousel in a sheet is the carousel's**, as far as about sixty
degrees from across. A swipe mostly up or down moves the sheet from anywhere on it, a
carousel included.

<!--compose-->
The sheet waits for a finger to go 1.75 times the platform's touch slop up or down
before it moves. Anything inside that starts first has the gesture: a carousel at its
own slop across, or a list at its own slop down. The sheet uses its own drag and not
Compose's `anchoredDraggable`, because a Compose draggable round a carousel takes every
swipe over thirty degrees from it, however long it waits.
<!--/compose-->

The same holds while the sheet is still moving. A finger on a sheet that is opening,
landing or being thrown catches it at once and holds it where it is.

<!--compose-->
From there, half a touch slop up or down, at the same sixty degrees, drags the sheet. A
swipe flatter than that goes to whatever is under it. The sheet stays where it was
caught while the swipe goes on, so the carousel does not slide under the finger. Once
the finger lifts, the sheet goes on to the detent it was on its way to.

A sheet with `draggable = false` is the exception: a list in it keeps its overscroll at
the top. The sheet does not answer a list that has reached its top, so without the
overscroll the list would stop dead.
<!--/compose-->

**The sheet ticks as it arrives, or as it is sent.** Dragged by hand, it plays its snap
as it comes within a few pixels of a detent. Let go, it plays it as the release sends it
to a detent, a frame or two after the finger lifts, and not when it has landed. A settle
spends its last third of a second on its final few pixels, so a tick at the end would
come late (changed in 0.5.5). Dragged towards hidden, the threshold where letting go
would put the sheet away is felt at that line, in and back out. A sheet moved in code is
quiet.

**A list can scroll where it is.** By default dragging a sheet's list up opens the sheet
first, as UIKit's do. With `scrollExpands` off, it scrolls the list instead above the
sheet's lowest size, which keeps a map above it in view: see
[`BottomSheet`](bottom-sheet.md#scrollexpands--a-list-that-scrolls-where-it-is).

**A flick goes where it would carry the sheet.** A release lands at the detent nearest
where the throw would have carried the sheet had it kept going for a fifth of a second.
On a phone, a sheet at its middle detent closes from a deliberate flick, about 750dp/s
after a 48dp drag, or from being pulled past half way. A twitch leaves it where it was.
It goes past the next detent only when it is thrown at 5000dp/s or more, so an ordinary
flick down from the top stops at the middle. Below 300dp/s a release settles by
position.

**A short flick, or a finger rolling off the glass, is not a throw.** A release only
counts as one if the finger's last run in one direction was at least 48dp, about seven
and a half millimetres on a phone. A flick of a couple of millimetres is still fast, and
would otherwise move a sheet a detent by accident. The run starts again where the finger
turns, so a roll-off after pulling a sheet up against its top is judged on the roll-off
alone.

<!--compose-->
**A sheet being pulled when the finger lets go owns the release**, as a sheet on an
iPhone does. If the content has handed the drag to the sheet, the sheet carries on at
the finger's speed, to where the throw carries it. That holds even when the gesture
scrolled the list up to its top first.

**A flick is read off the finger when the platform loses it.** On iOS, Compose's
velocity tracker reports no speed at all for a thumb laid on the sheet, rested a moment
and flicked, or for a throw across a slow frame. So when a release reports exactly
nothing but the finger was still moving as it lifted, the sheet reads the throw off the
last tenth of a second of the finger's own path. A finger that stopped before lifting
still settles by position.
<!--/compose-->

**A flick from the content is read as one on the handle is**, by where it would carry
the sheet, with the same 300dp/s floor and the same 48dp run. A fling the list spent on
itself does not move the sheet at all, because the reader was moving the list.

**A sheet thrown away gives the page back as it goes.** The scrim stops taking taps, and
the page is readable again, from the moment the sheet is let go on its way out. If the
sheet is caught again, or put back because `onDismissRequest` declined, it holds the
page again.

A sheet that may not be dismissed by hand is never flicked shut, however hard it is
thrown. It stops at its lowest resting place, as a drag does.

**Content taller than the window scrolls and is not cropped.** For content that fits,
expanded still means "as tall as the content".

<!--compose-->
The sheet measures its content at the room it has, so a long `Column` wrapped in
`verticalScroll` has a real viewport and the part below the fold is reachable.
<!--/compose-->

**The room is the tallest the sheet can be.** A sheet whose detents are all fixed sizes,
such as a bar and half, measures its content at the tallest of them and not at the
window. A list in a sheet that never goes above half height therefore still reaches its
last row.

<!--compose-->
You do not need a workaround for tall content, such as a fixed `heightIn`.
<!--/compose-->

**The sheet hands the gesture bar's inset to the content, and does not apply it.** Only
the caller knows whether it belongs outside a scroller or inside one, and applying it to
the wrong one clips the scroll.

<!--compose-->
The content lambda takes a `PaddingValues` carrying the bottom inset, which is the
gesture bar, or the keyboard when it is up. The sheet applies none of it:

```kotlin
BottomSheet(sheet) { safeArea ->
    LazyColumn(contentPadding = safeArea) { … }        // scrolls through the bar
    Column(Modifier.padding(safeArea)) { … }           // sits above it
}
```

If the sheet padded its content column itself, a list inside would end a gesture bar
above the window, and its last row could not scroll through the band. `Scaffold` hands
its own padding over for the same reason.

The other three sides are applied for you, and a floating sheet hands out zero, because
its margin has already cleared the inset. **Content that ignores the value draws to the
bottom of the window**, so read it and put it where it belongs.
<!--/compose-->

<!--svelte-->
In Svelte it is `var(--k-sheet-bottom)`, for the padding at the foot of whatever is last
in the sheet: `<div style="padding-bottom: var(--k-sheet-bottom)">`. The other three
sides are applied for you.
<!--/svelte-->

---

## Opening a sheet before it has been laid out

```kotlin
LaunchedEffect(Unit) { sheet.animateTo(SheetDetent.Half) }
```

```svelte
<script lang="ts">
	onMount(() => void sheet.animateTo(SheetDetent.half));
</script>
```

Use this for a screen that arrives with its sheet already open. It runs before the first
layout, so there are no anchors to move to yet. The state holds the request and applies
it when anchors arrive, so you do not have to wait for a measurement.

---

## When a finger catches a sheet you moved

```kotlin
LaunchedEffect(open) {
    if (open) return@LaunchedEffect
    snapshotFlow { sheet.currentDetent != SheetDetent.Hidden && !sheet.isMoving && !sheet.draggedByHand }
        .collect { up ->
            if (!up) return@collect
            try {
                sheet.animateTo(SheetDetent.Hidden)
            } catch (caught: CancellationException) {
                currentCoroutineContext().ensureActive()
            }
        }
}
```

A finger that lands on a sheet as it moves catches it, and holds it where it is. The
user can take back a sheet thrown the wrong way.

<!--compose-->
The `animateTo` that was moving it throws a `CancellationException`, as every Compose
animation does when another move takes over, and the sheet settles where the finger lets
it go. **Thrown inside a `collect`, it ends the collect.** A watcher like the one above,
meant to send a sheet away whenever it comes to rest up, has to catch the exception and
go on. Otherwise it works only once, and the sheet stays up the next time.
`currentCoroutineContext().ensureActive()` still lets the effect itself be cancelled.
<!--/compose-->

<!--svelte-->
In Svelte `animateTo` answers with a promise that is kept either way: when the sheet
arrives, or when a finger or another move has taken it. Read `currentDetent` afterwards
for where it is.
<!--/svelte-->

---

## Testing

There are two suites, because sheets fail in two different ways: the arithmetic of where
a detent lands, and where the sheet is actually drawn. The two can disagree, and then
the state looks right while the drawing is wrong.

See [`building/testing.md`](../../building/testing.md#how-sheets-are-tested).

## Not draggable

Turning `draggable` off removes the drag gesture **and** the drag handle, because a
handle tells the user that the sheet can be pulled.

<!--compose-->
It also removes the nested-scroll connection, which hands a list's overscroll to the
sheet. Otherwise a flick at the top of the content would still close a sheet that cannot
be dragged.
<!--/compose-->

The scrim follows the sheet's visible height, so a sheet that cannot be dragged also
cannot have its scrim faded halfway.

Turning `dismissible` off is a different setting. `draggable` is about whether the sheet
moves, and `dismissible` about whether the user can close it. Off, it closes every way
out: the tap outside, back or Escape, and a drag to the bottom, which springs back
instead of closing. A sheet can be undismissable and still be dragged freely between its
detents.

<!--compose-->
The parameter has the same name on `Dialog`, `AlertDialog`, `SideSheet` and
`CommandPalette`. It used to be called `dismissOnOutside`, and covered only the tap.
<!--/compose-->

Pair it with an `onClose` of `null` on the `SheetHeader`, or the sheet has a close
button that contradicts it.
