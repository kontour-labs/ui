# `Scrollbar`

*Also on this page: `Modifier.scrollbar`.*

A position indicator you can also drag, and hidden from the accessibility tree
since it conveys nothing the list does not already.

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

**Put it on the scroller.** `Modifier.scrollbar(state)` goes on the scrolling
container itself — a `Column` before its `verticalScroll`, a `LazyColumn`, a
`LazyVerticalGrid`, a `LazyRow` with `Orientation.Horizontal` — and draws along
its trailing edge, or its foot, with nothing to wrap it in and nothing to align.
Before the `verticalScroll` or `horizontalScroll` in the chain, not after, or it
scrolls away with the content; and before `fadingEdges`, or the fade takes it
too. `Scrollbar(state)` is the same bar as a component of its own, for a bar that
is not on the scroller's edge.

**The page's side margin goes inside the scroller, never round it.** The bar is
drawn over the scroller's own trailing edge, on top of whatever is there. So
let the scroller run to the edge of the screen, or of its pane, and give the rows
their margin inside it: a lazy list's `contentPadding`, or a `padding` after a
`Column`'s `verticalScroll`. The bar then sits in the margin, clear of the rows.
A `padding` before the `scrollbar`, or on a `Box` round the list, moves the
scroller's edge in to the rows' edge, and the bar is drawn over the rows:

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

A margin of `Theme.spacing.md` is room enough: the thumb sits `xxs` in from the
edge and is at most 10dp wide, under a mouse that is over it. A list whose
padding comes from a scaffold adds the margin to it rather than replacing it,
`contentPadding = PaddingValues(start = padding.calculateStartPadding(direction) + Theme.spacing.md, …)`,
and passes the scaffold's own padding to `scrollbar(contentPadding = …)`, as
under **Clear of bars over the list** below. A row that should run edge to edge,
a full-width banner, gives up the margin and has the bar over it, as it would
in any app.

`Scrollbar` beside its list is the same: placed with `align(Alignment.CenterEnd)`
in a `Box`, it is drawn over whatever is at the `Box`'s end, so the list in it
keeps its margin inside its own `contentPadding` too.

It reads any scroller foundation ships — `ScrollState`, lazy lists, grids and
staggered grids, pagers — from the position they report; a grid's used to draw
nothing at all.

**For a lazy list, make its state with `rememberScrollbarListState()`** and the
bar is exact:

```kotlin
val list = rememberScrollbarListState()
LazyColumn(Modifier.scrollbar(list), state = list) { … }
```

A lazy list knows the height of the rows it has laid out and nothing else, so a
bar on a plain `rememberLazyListState()` list can only estimate the rest. Made
with this, the list measures every row it has not shown yet — composed and
measured off screen with its own constraints, a few each frame in a slice of
the time between frames, and thrown away again — and the thumb is the list's
true length within the first few frames, reaching the end of its track exactly
as the list reaches its end. It costs every row composed once, up to
200 rows, the rest estimated. A page of cards of very different heights is what it is
for; a long list of even rows is estimated closely enough without it.

**Otherwise a lazy list's length is from every row it has measured**, not only the rows on
screen. A lazy list knows the size of what it has laid out and nothing else, so
the rows not yet seen are taken at the average of all those that have been. The
estimate improves as the list is scrolled, and once every row has been seen it
is the list's true length. Over a list of short headers and tall cards the thumb
keeps its length, where it used to grow over the headers and shrink over the
cards.

**The thumb never jumps.** It moves only as the content moves, and by the share
of the way left that the content covered, so it reaches the end of its track
exactly as the content reaches its end, and the top as the content reaches its
top, however wrong the estimate of the length in between was. When the estimate
changes, as rows not seen before come into view, its length eases to the new
one over a moment rather than stepping to it. While a finger or the mouse holds
the thumb, it stays under the pointer, its length holds still, and taking it to
the end of its track takes the content to its very end.

**Pulled past its end, the thumb gives way.** Where the content overscrolls —
Android's stretch, iOS's bounce — the thumb on `Modifier.scrollbar` stays
against the end it has reached and gives up some of its length as the content
is pulled past it, and has it back on the theme's spring once let go, as a
phone's own scroll indicator does. It gives what iOS's indicator does: the share
of the scroller the content has visibly moved under the bounce's rubber band, so
a pull a third of the list's height takes about a sixth of the thumb, and the
same pull takes more of a short list than of a long one. Under Android's
stretch, which moves no content, it gives less than half that, and never more
than half the thumb anywhere. Where
nothing overscrolls, a desktop's mouse wheel turned against the end of a list,
it stays as it is. It is read from the scroller's own overscroll, which
`KontourTheme` keeps an account of — how far the stretch or the bounce has taken
the content — so it is on the modifier, on the scroller, under the theme; a
`Scrollbar` beside its content does not see it. A pull that moves a sheet rather
than its list leaves the thumb whole. The account is the drag the scroll did not
take rather than what the effect says it took: Android's stretch reports the
pull as left over, and in 0.5.2 the thumb gave nothing there until the finger
lifted.

A list with an [`IndexScroller`](index-scroller.md) down its edge has no
scrollbar: the index is its position control, and the bar draws nothing while
the index is there.

**How it shows follows the input, not the platform.**

| | Touch, stylus | Mouse, keyboard |
|---|---|---|
| At rest | not drawn | drawn, half-faded |
| While scrolling | drawn, fading out 600ms after it stops | drawn |
| Dragged | by its thumb, while it is drawn | anywhere along it |

Under touch it is an indicator, as every phone's is: thinner, up while the
content moves to say where it is and how much there is, and gone once it has
settled. **While it is drawn, a finger on its thumb takes hold of it** — the
thumb thickens under the finger to say so, and a list still moving stops, as it
would for a finger on the list. Only the thumb and a fingertip either side of
it: the rest of the strip at the edge of a list is still the list's, for a tap
on a row or a scroll, and so is all of it while the bar is not drawn. It used to
take no touches at all, so a bar on a phone could be seen and not moved —
*"if the scrollbar is visible (even on mobile), then dragging it should do what
you expect"*. With a mouse or a keyboard it is the bar every other window on the
machine has, there all the time: a long list with none reads as broken.
`alwaysVisible = true` draws it at rest under touch too, for a scroller whose
length is the point.

Hovering it thickens the thumb and takes it to full opacity, so it is a target
before you have to aim at it.

**Dragging it scrolls the container**, at the rate the track's length says:
take hold of it and the content follows rather than jumping. It scrolls raw
rather than flinging — a scrollbar is a position control, and letting go of one
should leave the content where the thumb is.

**Clear of bars over the list.** A list drawn under a top bar, or over a
floating tab or nav bar, pads its content clear of them; give the scrollbar the
same padding and its track stops short of the bars rather than running under
them:

```kotlin
val list = rememberScrollbarListState()
LazyColumn(
    Modifier.scrollbar(list, contentPadding = padding),
    state = list,
    contentPadding = padding,
) { items(stops) { StopRow(it) } }
```

**In a sheet, the track stops at the bottom of the screen.** At half height, a
sheet's content runs on below the screen, so `Modifier.scrollbar` stops its
track where the sheet does, and the thumb's length is the share of the list you
can see. See
[Sheets](sheets.md#nested-scrolling).

The full modality table is in
[`accessibility.md`](../accessibility.md#input-modality).

---

## Accessibility

The scrollbar **clears its own semantics** entirely. It is a read-out of a
position that the scrolling container already reports, and a second node
announcing the same thing is noise.

Scrolling itself is reachable through the container. The scrollbar is a
shortcut for a hand: under touch it takes only a finger on a thumb that is
drawn, so it costs a touch user nothing they had.

`alwaysVisible` makes it permanent. That is a visual decision — it does not make
anything reachable that was not.

At high contrast an idle thumb is drawn at full strength instead of half-faded,
so the thumb a reader has to find is never the faint one. Its width is the
scrollbar's own and does not change with the tier.

Reduced motion changes nothing here: the thumb follows the scroll or the drag
the reader is making, which is never touched, and its widening under the pointer
or the finger and its fading in and out under touch are the same short tweens at every
setting — a change of opacity, not a movement.
