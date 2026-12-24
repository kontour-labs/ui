# `Scrollbar`

*Also on this page: `Modifier.scrollbar`.*

A position indicator you can also drag. It is hidden from the accessibility tree,
since it says nothing the list does not already.

<!--sample:ScrollbarBasics-->
```kotlin
val scroll = rememberScrollState()
// On the scroller itself, before its scroll. Under touch it appears while
// the content moves and fades after; with a mouse or a keyboard it is there
// all along. Either way it can be dragged while it is there.
Column(Modifier.fillMaxWidth().scrollbar(scroll).verticalScroll(scroll)) { Screen() }

// Any scroller foundation ships — a lazy list, a grid, a pager — across or
// down: a row's runs along its foot.
val row = rememberLazyListState()
LazyRow(Modifier.scrollbar(row, Orientation.Horizontal), state = row) {
    items(stops) { Text(it.name) }
}
```

<!--sample:ScrollbarBasics-->
```svelte
<script lang="ts">
	import { ListGroup, ListItem, scrollbar, Tag } from '@kontour-labs/ui';
</script>

<!-- On the scroller itself. Under a finger it appears while the content moves
	and fades after; with a mouse or a keyboard it is there all along. Either way
	it can be dragged while it is there. -->
<div style="height: 100%; overflow-y: auto" {@attach scrollbar()}>
	<ListGroup>
		{#each stops as stop (stop.name)}<ListItem label={stop.name} />{/each}
	</ListGroup>
</div>

<!-- Across as well as down: a row's runs along its foot. -->
<div style="display: flex; overflow-x: auto" {@attach scrollbar({ orientation: 'horizontal' })}>
	{#each stops as stop (stop.name)}<Tag>{stop.name}</Tag>{/each}
</div>
```

<!--svelte-->
**In Svelte, put it on the scroller**, as an attachment, with `orientation` for one
that scrolls across. It draws along the element's trailing edge, or its foot, in place
of the browser's own bar, so there are never two. The browser still does the
scrolling.

**A page that scrolls as a whole** takes `<Scrollbar scroller="page" />`, once, in the
app's layout and inside its `OverlayHost`:

```svelte
<OverlayHost>
	<header>…</header>
	{@render children()}
	<Scrollbar scroller="page" contentPadding={{ top: '56px' }} />
</OverlayHost>
```

The page is still what scrolls. A phone's toolbars still fold away, and going back still
finds its place. Don't put the page in a scrolling `<div>` for the sake of the bar, since
that loses both. This one is over the page and takes no room, where the browser's can
take 15px, which come and go as a dialog opens and closes. Give it the height of a bar
that stays at the top as `contentPadding`. Before its JavaScript runs there is no bar,
and with JavaScript off the browser's own stays.

`<Scrollbar scroller={element} />` is the same bar as a component of its own, for one
that is not on the scroller's edge. Put it in a box with `position: relative`.

**The page's side margin goes inside the scroller, never round it.** The bar is drawn
over the scroller's own trailing edge, on top of whatever is there. So let the scroller
run to the edge of the screen, or of its pane, and give the rows their margin as its
`padding`. The bar then sits in the margin, clear of the rows:

```svelte
<!-- This: the list is as wide as the screen, and the margin is inside it. -->
<div style="overflow-y: auto; padding-inline: var(--k-spacing-md)" {@attach scrollbar()}>…</div>

<!-- Not this: the margin is outside the list, so the list's edge is the rows'
     edge, and the bar is drawn over the rows. -->
<div style="padding-inline: var(--k-spacing-md)">
	<div style="overflow-y: auto" {@attach scrollbar()}>…</div>
</div>
```
<!--/svelte-->

<!--compose-->
**Put it on the scroller.** `Modifier.scrollbar(state)` goes on the scrolling
container itself: a `Column` before its `verticalScroll`, a `LazyColumn`, a
`LazyVerticalGrid`, a `LazyRow` with `Orientation.Horizontal`. It draws along the
container's trailing edge, or its foot, with nothing to wrap or align.

Its place in the chain matters. Put it before the `verticalScroll` or
`horizontalScroll`, or it scrolls away with the content. Put it before
`fadingEdges`, or the fade takes it too.

`Scrollbar(state)` is the same bar as a component of its own, for a bar that is not
on the scroller's edge.

**The page's side margin goes inside the scroller, never round it.** The bar is
drawn over the scroller's own trailing edge, on top of whatever is there. So let
the scroller run to the edge of the screen, or of its pane, and give the rows their
margin inside it: a lazy list's `contentPadding`, or a `padding` after a `Column`'s
`verticalScroll`. The bar then sits in the margin, clear of the rows. A `padding`
before the `scrollbar`, or on a `Box` round the list, moves the scroller's edge in
to the rows' edge, and the bar is drawn over the rows:

```kotlin
val list = rememberScrollbarListState()

// This: the list is as wide as the screen, and the margin is inside it.
LazyColumn(
    Modifier.fillMaxSize().scrollbar(list),
    state = list,
    contentPadding = PaddingValues(horizontal = Theme.spacing.md),
) { items(stops) { StopRow(it) } }

// Not this: the margin is outside the list, so the list's edge is the rows'
// edge, and the bar is drawn over the rows.
LazyColumn(
    Modifier.fillMaxSize().padding(horizontal = Theme.spacing.md).scrollbar(list),
    state = list,
) { items(stops) { StopRow(it) } }

// A scrolled Column: the margin after the scroll, so it is inside the content.
val scroll = rememberScrollState()
Column(
    Modifier
        .fillMaxSize()
        .scrollbar(scroll)
        .verticalScroll(scroll)
        .padding(horizontal = Theme.spacing.md),
) { Screen() }
```
<!--/compose-->

The theme's `md` is room enough for a margin: the thumb sits `xxs` in from the edge
and is at most 10dp wide, under a mouse that is over it. A row that should run edge to
edge, such as a full-width banner, gives up the margin and has the bar over it.

<!--compose-->
A list whose padding comes from a scaffold adds the margin to it,
`contentPadding = PaddingValues(start = padding.calculateStartPadding(direction) + Theme.spacing.md, …)`,
and passes the scaffold's own padding to `scrollbar(contentPadding = …)`, as under
**Clear of bars over the list** below.

The same goes for `Scrollbar` beside its list. Placed with
`align(Alignment.CenterEnd)` in a `Box`, it is drawn over whatever is at the `Box`'s
end, so the list keeps its margin inside its own `contentPadding` there too.

It reads any scroller foundation ships, from the position it reports:
`ScrollState`, lazy lists, grids and staggered grids, and pagers.

**For a lazy list, make its state with `rememberScrollbarListState()`** and the
bar is exact:

```kotlin
val list = rememberScrollbarListState()
LazyColumn(Modifier.scrollbar(list), state = list) { … }
```

A lazy list knows only the height of the rows it has laid out, so a bar on a plain
`rememberLazyListState()` list has to estimate the rest. Made with
`rememberScrollbarListState()`, the list measures every row it has not shown yet. It
composes and measures them off screen with its own constraints, a few each frame in
a slice of the time between frames, and throws them away again. Within the first few
frames the thumb is the list's true length, and it reaches the end of its track
exactly as the list reaches its end.

The cost is every row composed once, up to 200 rows, with the rest estimated. Use it
for a page of cards of very different heights. A long list of even rows is estimated
closely enough without it.

**Otherwise a lazy list's length is estimated from every row it has measured**, not
only the rows on screen. The rows not yet seen are taken at the average of all those
that have been. The estimate improves as the list is scrolled, and once every row
has been seen it is the list's true length.
<!--/compose-->

<!--svelte-->
**In Svelte the bar is exact.** The browser knows how long the content is, so the
thumb is its true length and reaches each end of its track as the content reaches that
end. While a finger or the mouse holds the thumb, its length holds still, whatever is
added to the list.
<!--/svelte-->

<!--compose-->
**The thumb never jumps.** It moves only as the content moves, and by the share of
the way left that the content covered. So it reaches each end of its track exactly
as the content reaches that end, however wrong the estimate of the length was. When
the estimate changes, as rows not seen before come into view, the thumb's length
eases to the new one. While a finger or the mouse holds the thumb, it stays under
the pointer and its length holds still, and taking it to the end of its track takes
the content to its very end.

**Pulled past its end, the thumb gives way.** Where the content overscrolls, with
Android's stretch or iOS's bounce, the thumb on `Modifier.scrollbar` stays against
the end it has reached and gets shorter as the content is pulled past it. Once let
go, it has its length back on the theme's spring.

- With a bounce it gives what iOS's indicator does: the share of the scroller the
  content has visibly moved. A pull a third of the list's height takes about a sixth
  of the thumb, and the same pull takes more of a short list than of a long one.
- Under Android's stretch, which moves no content, it gives less than half that.
- It never gives more than half the thumb anywhere.
- Where nothing overscrolls, as with a desktop's mouse wheel turned against the end
  of a list, it stays as it is.

The thumb reads this from the scroller's own overscroll, which `KontourTheme` keeps
an account of. So it works only for the modifier, on the scroller, under the theme:
a `Scrollbar` beside its content does not see it. A pull that moves a sheet and not
its list leaves the thumb whole.
<!--/compose-->

A list with an [`IndexScroller`](index-scroller.md) down its edge has no scrollbar.
The index is its position control, and the bar draws nothing while the index is
there.

**How it shows follows the input, not the platform.**

| | Touch, stylus | Mouse, keyboard |
|---|---|---|
| At rest | not drawn | drawn, half-faded |
| While scrolling | drawn, fading out 600ms after it stops | drawn |
| Dragged | by its thumb, while it is drawn | anywhere along it |

Under touch it is an indicator, as every phone's is. It is thinner, it is up while
the content moves, and it goes once the content has settled. `alwaysVisible`
draws it at rest under touch too, for a scroller whose length is the point.

**While it is drawn, a finger on its thumb takes hold of it.** The thumb thickens
under the finger, and a list still moving stops, as it would for a finger on the
list. This covers only the thumb and a fingertip either side of it. The rest of the
strip at the edge still belongs to the list, for a tap on a row or a scroll, and so
does all of it while the bar is not drawn.

With a mouse or a keyboard it is there all the time, like the bar in every other
window on the machine, because a long list with none reads as broken.

Hovering it thickens the thumb and takes it to full opacity, so it is easier to aim
at.

**Dragging it scrolls the container**, at the rate the track's length says. The
content follows the thumb and does not jump. It does not fling: a scrollbar is a
position control, so letting go leaves the content where the thumb is.

**Clear of bars over the list.** A list drawn under a top bar, or over a floating
tab or nav bar, pads its content clear of them. Give the scrollbar the same padding,
and its track stops short of the bars.

<!--svelte-->
In Svelte `contentPadding` is a length for every side, or one for each side that needs
it:

```svelte
<div style="overflow-y: auto; padding-top: 56px" {@attach scrollbar({ contentPadding: { top: '56px' } })}>…</div>
```
<!--/svelte-->

```kotlin
val list = rememberScrollbarListState()
LazyColumn(
    Modifier.scrollbar(list, contentPadding = padding),
    state = list,
    contentPadding = padding,
) { items(stops) { StopRow(it) } }
```

**In a sheet, the track stops at the bottom of the screen.** At half height, a
sheet's content runs on below the screen. The bar stops its track at the bottom of the
screen, and the thumb's length is the share of the list you can
see. See [Sheets](sheets.md#nested-scrolling).

The full modality table is in
[`accessibility.md`](../accessibility.md#input-modality).

---

## Accessibility

The scrollbar is **hidden from a screen reader** entirely. The scrolling container
already reports its position, and a second thing announcing the same would be noise.

Scrolling itself is reachable through the container, and the scrollbar is a
shortcut. Under touch it takes only a finger on a thumb that is drawn, so it gets in
no touch user's way.

`alwaysVisible` makes it permanent. That is a visual decision and does not make
anything reachable that was not.

At high contrast an idle thumb is drawn at full strength and not half-faded, so it
is easy to find. Its width does not change with the tier.

Reduced motion changes nothing here. The thumb follows the scroll or the drag the
reader is making. Its widening under the pointer or the finger, and its fading in and
out under touch, are the same short tweens at every setting.
