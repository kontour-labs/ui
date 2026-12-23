# Sheets

Panels that come in from an edge and rest at positions you name.

| | For | Instead of |
|---|---|---|
| [`BottomSheet`](bottom-sheet.md) | Content that shares the screen with what is behind it | A `ModalBottomSheet`, when the map underneath is still the point |
| [`ModalBottomSheet`](modal-bottom-sheet.md) | A task that owns the screen until it is done | A `Dialog`, on a phone, where a sheet is easier to reach |
| [`SideSheet`](side-sheet.md) | A rail beside a page that stays usable — filters, an inspector | A `ModalSideSheet`, when the page beside it is still the point |
| [`ModalSideSheet`](modal-side-sheet.md) | Filters and detail over the content on a wide window, until they are done | A `ModalNavRail`, which is for destinations |
| [`SheetHeader`](sheet-header.md) | The title row every sheet needs | Rebuilding the title, actions and handle per sheet |
| [`DragHandle`](drag-handle.md) | The grab bar at the top of a sheet | — |

`DragHandle` is a row affordance as much as a sheet one, and it is
[drawn rather than draggable](#draghandle-is-drawn-not-draggable) — the sheet
under it owns the gesture.

Everything below is the model the six of them share: where a sheet is allowed
to stop, and why those positions are values rather than an enum.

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
Built on foundation's `AnchoredDraggableState`, which holds where the sheet is
and animates it between anchors. The drag and the throw are the sheet's own, so
that a flick is read as below. What `SheetState` adds is the part that is
actually specific to sheets: turning detents into anchor positions as the
container and content resize, reading a release, and handing scroll off between
the sheet and whatever scrolls inside it.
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

A detent says **how much of the sheet is visible**, not where its top edge is.
That is how the positions are actually thought about — "showing 360dp", "showing
just the header", "showing all of it" — and `SheetState` converts to offsets
internally.

| | |
|---|---|
| Hidden | Off screen |
| Expanded | As tall as its *content*, or the container — whichever is smaller |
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

Being values rather than an enum is what lets a screen define its own. The map's
stop sheet rests at the height of its own header; the trip planner rests at
360dp. Neither is a case the library could have enumerated in advance.

**The list can change while the sheet is in use.** Which detents apply depends
on what is in the sheet, so the state's `detents` are reassignable. A detent
added is somewhere the sheet can be dragged or sent; one taken away is somewhere
it no longer rests, and a sheet resting there moves to the nearest that is left.

<!--compose-->
`rememberSheetState` takes the list it is given on every composition.
Before 0.5.3 a detent added after the state was made was refused, and apps made
their sheets with every detent they might ever need to get round it; that is no
longer necessary.
<!--/compose-->

**Identity is the `id`, not the function.** Two peeks made one after the other are
two objects with two different resolvers, and if they were not the same detent, a
list that is made again would re-anchor and snap the sheet shut.

**Expanded is the content's height, not the window's.** A sheet with three
rows in it should be three rows tall, not an empty full-screen panel with three
rows at the top.

**And any of them can reach the top of the window.** A sheet at full, or
expanded with content taller than the window, has its top edge on the window's,
under the status bar, with its top corners the display's own. Its drag handle and
header are padded below the status bar; the sheet itself is not moved down. It
used to stop 12dp short, with a strip of page showing above it. A floating sheet
that does not become an edge sheet keeps its margin at the top as everywhere else.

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

Which detents apply depends on what is in the sheet. Filtering a list beats
defining a second sheet.

When the list changes, the sheet keeps its position if that detent survives, and
otherwise falls to the *nearest surviving* one. Falling to the first in the list
would slam a half-open sheet shut every time its content changed underneath it.

Detents that resolve to the same offset are dropped, keeping the first. Two
anchors at one position make it ambiguous where the sheet is, and it flickers
between two names for the same place — which happens easily, since content that
is exactly half the container makes half and expanded collide.

### `peek` is the one that matters

A sheet over a map has to rest showing exactly its header: enough to identify
what is selected, not enough to cover the thing it is about. A fixed peek height
cannot do that, because a stop header and a trip header are different heights and
both change again at 200% type.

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

The measurement is **the anchor's bottom edge relative to the top of the
sheet**, not the anchor's own height — anything above it counts too. The drag
handle is what makes the difference: a peek set to the header's height alone
shows the bottom of the sheet up to that height, which is the header minus the
handle, and the last line of the header is cut off.

<!--compose-->
It is also derived from two separately-stored measurements rather than computed
where the anchor reports. `onGloballyPositioned` fires children-first, so the
anchor reports before the sheet it is inside — and it only fires again when a
position actually changes, so computing the difference at the anchor's callback
finds the sheet's top still unset and never gets a second chance. That is how the
peek silently stayed at its fallback in the first version.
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

**`BottomSheet` is non-modal by design.** Nothing behind it is dimmed or
blocked, which is the whole point over a map: the user pans the map with the
sheet resting at its peek detent, and `sheet.visibleHeight` is what the map
insets its controls by so they stay above it.

**`ModalBottomSheet` takes over.** It goes through the overlay stack, so it
shares a scrim with dialogs and menus, back or Escape closes it, and dragging it shut calls
`onDismissRequest` — `visible` and the sheet cannot disagree about whether it is
open.

**`SideSheet` is the wide-window shape.** A bottom sheet on a desktop window is a
short letterbox across something very wide. It slides rather than dragging
through detents: a side sheet has one useful position, and a horizontal drag on a
wide screen usually meant something else.

### `DragHandle` is drawn, not draggable

The whole sheet is already draggable. A handle that is the *only* draggable part
makes a 4dp-tall target the user has to hit.

It is how a screen reader resizes the sheet, though, since a drag is not a gesture
one can perform, which is why it is not marked decorative. It widens slightly on
hover — the one hint a pointer user gets that a sheet is draggable at all.

<!--compose-->
It offers only what would do something, as actions: expand while there is a taller detent to go
to, collapse while there is a shorter one, and dismiss while the sheet may be
hidden and the user may hide it. The default modal sheet, open at its one size,
offers dismiss and nothing else.
<!--/compose-->

<!--svelte-->
In Svelte it is a button, which makes the sheet taller or shorter; see
[`DragHandle`](drag-handle.md).
<!--/svelte-->

---

## An empty detent list

`detents` must not be empty, and this is worth its own heading because the model
above actively recommends filtering: which positions apply depends on what is in
the sheet, and a filter can match nothing.

Both routes to an empty list, making the state with one and assigning one later,
refuse with the same message.

<!--compose-->
Passing one to `rememberSheetState` used to fail with `NoSuchElementException: List is empty` —
because `initialDetent` defaults to `detents.first()`, and a default argument is
evaluated at the call site, before the friendlier check inside `SheetState` could
run. Assigning one to `state.detents` afterwards used to succeed, and took the
frame down some frames later inside the drag handle, where the header reads
`detents.last()`.
<!--/compose-->

Keep the hidden detent in the list if nothing else applies.

## Nested scrolling

A list inside a sheet works without ceremony:

- Dragging **down** scrolls the list, and stops at its top. A drag that starts
  with the list at its top moves the sheet.
- Dragging **up** moves the sheet until it is expanded, then scrolls the list.

<!--compose-->
That handoff is why a sheet takes its content as a slot rather than being a
modifier. Without it, a sheet with a list inside is either undraggable or
unscrollable, depending on which modifier won.
<!--/compose-->

<!--svelte-->
In Svelte whatever is in a sheet scrolls by itself, so a list needs no scroller of
its own. The scrolling is the browser's, except where a drag goes on from the
sheet into the list.
<!--/svelte-->

**A wheel or a trackpad scrolls the list, not the sheet.** The handoff above is
for a finger, and on a desk a half-height sheet stays half height while the
list in it scrolls, both ways. At the end of the list, if the sheet's content
carries on below the screen, a turn further down opens the sheet a detent, which
shows the rest. A turn up at the list's top does nothing, so a wheel never
closes a sheet or moves it down. Dragging a scrollbar's thumb scrolls the list
too, and leaves the sheet where it is.

<!--compose-->
A wheel or a trackpad that stops hands the sheet no fling, under a list with a
fling of its own as under any other, and nor does a thumb let go, however fast it
was moving.

A sheet's content is as tall as the window at every detent, and a sheet that
is not fully open is pushed down with part of its content below the screen. A
[`scrollbar`](scrollbar.md) on a list in a sheet stops its track at the bottom of
the screen, so its thumb shows how much of the list is on screen. When a list
at half height has scrolled to its end, the thumb stops short of the bottom of
the track, because the last rows are still below the screen.

**Inside a draggable sheet, the sheet owns the rubber band at the top of a
list, and the list owns the one at its end.** A list and the sheet it is in
share one axis. Pulled down past its top, a list has run out and the sheet moves,
so a scrollable in a sheet is given no overscroll there, and the pixels it
declines reach the sheet. Pushed up past its end, there is nothing else for the
finger to move, so the list bounces or stretches there as the platform's lists
do anywhere. A finger that catches that bounce on its way back closes it first,
and the sheet moves with the rest of the drag. Sideways is untouched: a sheet
has no opinion about horizontal scroll, so a carousel in one keeps whatever
bounce the platform gives it. On desktop, which has no overscroll, nothing
bounces at either end.
<!--/compose-->

**A swipe across a carousel in a sheet is the carousel's, as far as about sixty
degrees from across.** A swipe mostly up or down moves the sheet from anywhere on
it, a carousel included.

<!--compose-->
The sheet waits for a finger to go 1.75 times the
platform's touch slop up or down before it moves, and anything inside that sets
off first — a carousel at its own slop across, a list at its own slop down — has
the gesture. The sheet's drag is its own rather than Compose's
`anchoredDraggable`: a Compose draggable waiting round a carousel takes every
swipe over thirty degrees from it, however long it would have waited.
<!--/compose-->

The same holds while the sheet is still moving. A finger on a sheet that is
opening, landing or being thrown catches it at once and holds it where it is.

<!--compose-->
From there half a touch slop up or down, at the same sixty degrees, is a drag
of the sheet, and a swipe flatter than that is let go to whatever is under it.
The sheet stays where it was caught while the swipe goes on, so the carousel
does not slide under the finger, and goes on to the detent it was on its way
to once the finger lifts.

This was reported from an iPhone, as two symptoms of one cause — a flick that had
to be thrown harder than on Android, and a downward drag that *sometimes* pulled
the list's content down instead of moving the sheet. Each platform installs a
different overscroll effect on a scrollable, and that effect wraps the whole
scroll: one with a band already open takes the finger *before* the sheet is
offered anything, and it is handed the release as well, where it can keep velocity
for its own spring. Desktop has no such effect at all, which is why desktop was
the behaviour that read as correct. None of the platforms' rubber-band curves
changed; what changed is whose gesture a declined vertical drag is.

A sheet with `draggable = false` is the exception, and for the reason the
nested-scroll connection has the same exception: nothing would answer a list that
has reached its top, and a list that stops dead is a boundary the finger cannot
feel.
<!--/compose-->

**The sheet ticks as it arrives, or as it is sent.** Dragged by hand, it plays
its snap as it comes within a few pixels of a detent. Let go, it plays it as
the release sends it to a detent, a frame or two after the finger lifts, rather
than when it has landed: a settle spends its last third of a second on its final
few pixels, and a tick at the end of that came well after the sheet had visibly
gone where it was going (changed in 0.5.5). It used to play half way between two
detents, where a release would change which one it landed on — mid-drag, with
nothing under the finger. Dragged towards hidden, the threshold where letting go
would put it away is still felt at that line, in and back out. A sheet moved in
code is quiet.

**A list can scroll where it is.** By default dragging a sheet's list up opens
the sheet first, as UIKit's do. Turning `scrollExpands` off scrolls the list
instead above the sheet's lowest size, keeping a map above it in view: see
[`BottomSheet`](bottom-sheet.md#scrollexpands--a-list-that-scrolls-where-it-is).

**A flick goes where it would carry the sheet, so it has to be meant.** A
release lands at the detent nearest where the throw would have carried the sheet
had it kept going for a fifth of a second. On a phone, a sheet at its middle
detent closes from a deliberate flick, about 750dp/s after a 48dp drag, or from
being hauled past half way; a twitch leaves it where it was. It goes past the
next detent only when it is thrown at 5000dp/s or more, so an ordinary flick down
from the top stops at the middle. Below 300dp/s a release settles by position.
A throw used to be projected half a second, and any flick over the floor moved
a whole detent, so a sheet went away on a finger moved by accident.

**A short flick, or a finger rolling off the glass, is not a throw.** A release
only counts as one if the finger's last run in one direction was at least 48dp,
about seven and a half millimetres on a phone. A flick of a couple of millimetres
is still fast, and would otherwise move a sheet a detent, which from its lowest
one puts it away. The run starts again
where the finger turns, so a roll-off after pulling a sheet up against its top
is judged on the roll-off alone.

<!--compose-->
**A sheet being pulled when the finger lets go owns the release**, as a sheet on
an iPhone does. If the content has handed the drag to the sheet, the release
belongs to the sheet: it carries on at the finger's speed, to where the throw
carries it. That holds even when the gesture scrolled the
list up to its top first. A release used to stop the sheet dead for a few frames
and then ease it away from rest. A pull that followed a scroll was also read as
the list's, and sprang back.

**A flick is read off the finger when the platform loses it.** On iOS, Compose's
velocity tracker reports no speed at all for a thumb laid on the sheet, rested a
moment, and flicked — it takes the rest for the finger stopping — and the same for
a throw across a slow frame. So when a release reports exactly nothing but the
finger was still moving as it lifted, the sheet reads the throw off the last tenth
of a second of the finger's own path. A finger that stopped before lifting still
settles by position.
<!--/compose-->

**A flick from the content is read as one on the handle is**, by where it would
carry the sheet, with the same 300dp/s floor and the same 48dp run. A fling the
list spent on itself does not move the sheet at all: a reader who scrolled the
list and let go was moving the list, and its leftovers are not a request.

**A sheet thrown away gives the page back as it goes.** The scrim stops taking
taps, and the page is readable again, from the moment the sheet is let go on its
way out, not once it has landed. If the sheet is caught again, or put back
because `onDismissRequest` declined, it holds the page again.

A sheet that may not be dismissed by hand is never flicked shut, however hard it
is thrown: its lowest resting place is the floor a drag already stops at.

**Content taller than the window scrolls rather than being cropped.** Content that
fits is unaffected — expanded still means "as tall as the content".

<!--compose-->
The sheet measures its content at the room it actually has, so a long `Column`
wrapped in `verticalScroll` has a real viewport and the part below the fold is
reachable.
<!--/compose-->

**The room is the tallest the sheet can be.** A sheet whose detents are all fixed
sizes — a bar and half, say — measures its content at the tallest of them rather
than at the window, so a list in a sheet that never goes above half height still
reaches its last row.

<!--compose-->
It used to be measured a window tall with only half of that ever on screen.

This used to be the other way round: the content was measured at an unbounded
height and then placed in the room the sheet had, so anything past the window's
bottom edge simply was not drawn — and adding a `verticalScroll` to fix it threw,
because Compose refuses a scroller measured at an infinite height. If you carried
a workaround for that — a fixed `heightIn` on the content, say — you no longer
need it.
<!--/compose-->

**The gesture bar is handed to the content rather than reserved from it.** Only
the caller knows whether the number belongs outside a scroller or inside one, and
applying it to the wrong one clips the scroll.

<!--compose-->
The content lambda takes a `PaddingValues` carrying the bottom inset — the gesture
bar, or the keyboard when it is up — and the sheet applies none of it:

```kotlin
BottomSheet(sheet) { safeArea ->
    LazyColumn(contentPadding = safeArea) { … }        // scrolls through the bar
    Column(Modifier.padding(safeArea)) { … }           // sits above it
}
```

The sheet used to pad its content column itself, which is the first of those two
for everybody — so a list inside ended its viewport a gesture bar above the
window and its last row stopped short of the band rather than travelling through
it and coming to rest clear. Reported as content being cut off at the safe zone.
`Scaffold` has handed its own padding over for the same reason since it was
written.

The other three sides are still applied for you, and a floating sheet hands out
zero — its margin has already cleared the inset. **Content written before this
existed now draws to the bottom of the window**, which is the behaviour change:
read the value and put it where it belongs.
<!--/compose-->

<!--svelte-->
In Svelte it is `var(--k-sheet-bottom)`, for the padding at the foot of whatever
is last in the sheet: `<div style="padding-bottom: var(--k-sheet-bottom)">`. The
other three sides are applied for you.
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

This is the normal case — a screen that arrives with its sheet already open — and
it runs before the first layout, so there are no anchors to move to yet.
The state holds the request and applies it when anchors arrive, so callers do
not have to wait for a measurement they should not have to know about.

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

A finger landing on a sheet as it moves catches it, and holds it where it is:
that is how a sheet thrown the wrong way is taken back.

<!--compose-->
The `animateTo` that was moving it throws a `CancellationException`, as every Compose animation
does when another move takes over, and the sheet settles where the finger lets
it go. **Thrown inside a `collect`, it ends the collect.** A watcher like the
one above, meant to send a sheet away whenever it comes to rest up, catches the
throw and goes on, or it watches once: an app's sheet stayed at its peek after
a second tap of its close button caught it on the way down (November 2026).
`currentCoroutineContext().ensureActive()` still lets the effect itself be
cancelled.
<!--/compose-->

<!--svelte-->
In Svelte `animateTo` answers with a promise that is kept either way, when the
sheet arrives or when a finger or another move has taken it. Read `currentDetent`
afterwards for where it is.
<!--/svelte-->

---

## Testing

Two suites, because sheets fail in two different ways: the arithmetic of where a
detent lands, and where the sheet is actually drawn. They can disagree, and when
they do the state is the half that looks right — both bugs found while building
sheets were of exactly that kind.

See [`building/testing.md`](../../building/testing.md#how-sheets-are-tested).

## Not draggable

Turning `draggable` off removes the drag gesture **and** the drag handle. A handle is
the only part of a sheet that says "pull me", so one that does nothing is a lie
about what the sheet will do.

<!--compose-->
It takes the nested-scroll connection with it. That connection exists to hand a
list's overscroll to the sheet, so leaving it behind would mean a flick at the
top of the content still closed a sheet that cannot be dragged.
<!--/compose-->

The scrim follows the sheet's visible height, so a sheet that cannot be dragged
also cannot fade its scrim halfway — there is no halfway for it to be at.

Turning `dismissible` off is the other half, and it is a different question:
`draggable` is about whether the sheet *moves*, this is about whether the user can
get *out*. It closes every route — the tap outside, back or Escape, and a drag
to the bottom, which springs back instead of closing. A sheet can be
undismissable and still be dragged freely between its detents.

<!--compose-->
It was called `dismissOnOutside` and covered only the tap, which was the wrong
name for a surface with three ways out of it. The same parameter, under the same
name, is now on `Dialog`, `AlertDialog`, `SideSheet` and `CommandPalette` — the
palette had never had one.
<!--/compose-->

Pair it with an `onClose` of `null` on the `SheetHeader`, or the sheet grows a close
button that contradicts it. The tap, the drag and the spring back are all
checked.
