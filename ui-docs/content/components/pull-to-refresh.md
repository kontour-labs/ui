# `PullToRefresh`

Pull at the top of a list to reload. The indicator appears past a threshold, so
a list that is merely over-scrolled does not fire a request.

<!--sample:PullToRefreshBasics-->
```kotlin
val rows = rememberLazyListState()
PullToRefresh(refreshing = refreshing, onRefresh = { refresh() }, scrollState = rows) {
    LazyColumn(state = rows) {
        listSection(stops) { stop, position ->
            ListItem(position = position) { +stop.name }
        }
    }
}
```

**Hand it the list's state.** `scrollState` is the content's `LazyListState`,
`LazyGridState` or `ScrollState`, and it is how the refresh knows the list is at
its top. It is required, and `null` is an answer: for content that does not
scroll, or whose state cannot be had.

**A finger, not a mouse.** A finger or a pen pulls; since 0.5.7 a mouse does
not, unless `pullsWithMouse = true`. A desktop's lists do not drag, and a page
that came down under a mouse felt like a phone's gesture worn by a computer. A
laptop with a touchscreen pulls by touch. Turned on, a mouse pulls only where
`scrollState` says the list is at its top: without it the refresh judges from
the scrolls it sees going past, and a list moved any other way — a key,
`animateScrollToItem`, a position restored partway down — is not seen to move.

**A scrollbar's thumb is not a pull.** Dragged up past the top of its track,
the thumb pushes the list well past its end to be sure of reaching it; until
0.5.7 the refresh took all of that for a pull, pushed the list off the screen
and refreshed when the thumb was let go.

**A pull straight after a fling works.** A fling into the top of a list leaves
the platform's bounce settling, and on iOS the bounce took a finger's pull for
itself until it was back, so a refresh had to wait for it. Since 0.5.7 the
pull is heard at once.

**A wheel is not a pull.** Spinning a wheel at the top of a list is a request to
read what is above; there is nothing above, so nothing happens. The distinction
is a held pointer rather than the kind of scroll: a pull is a sustained gesture —
press, drag, decide, let go — and a notch is not.

**The ring stops at three quarters, and the spinner contracts out of it.** The
arc grows and turns with the finger to about 270° at the threshold, and the
spinner then opens *at that length and that angle* and shortens into its own over
a beat — so the moment the gesture commits is a change of meaning rather than a
change of picture. It used to close the circle and then empty; more recently it
matched the length but not the position, so an arc that had been dragged most of
the way round the dial jumped back to three o'clock in one frame.

The three quarters is what the ceiling used to cost. It was pinned to the
spinner's own opening length — a hair over half a circle — purely so the swap
would not be a step, which made a gesture taken all the way to its threshold look
like it had barely committed. Handing the length *to* the spinner keeps the swap
smooth without holding the arc back.

**The indicator reaches full size before the finger is done.** Its scale and its
opacity ramp over the first 40% of the pull rather than the whole of it. While
they tracked the whole pull they multiplied with the sweep — the arc's apparent
length grew as the *square* of the pull — and a half pull drew a short arc at
half size and half opacity, which measured as no ink at all. It still grows in
from nothing, so a stray one-pixel drag does not flash a control onto the screen;
it just finishes early and leaves the rest of the gesture to the arc.

**The circle never overlaps the list, and is never cut off by the top edge.** It
is centred in the gap the list has vacated, so a 40dp circle in a gap shorter than
that hangs over both ends at once — over the content below and above the container's
own edge, where a clipping ancestor shaves it flat. There is no position that fixes
it, because a 40dp circle does not fit in a 20dp gap, so the circle is *sized* to
the gap: its drawn diameter is the smaller of 40dp and the gap, and it grows out of
the top edge as the list comes away from it. Once the gap is 40dp or more the bound
does nothing at all and the indicator is the size it has always been.

**Letting it back slowly does not scroll the page.** Past the threshold the pull
resists, so the indicator moves less than the finger does; the way back closes at
full rate and consumes all of it, and the list underneath stays where it is until
the indicator is fully in.

## Under a top bar

What it holds is what a pull brings down, and the indicator comes in at its top
edge. So put it round the list alone, below the page's `TopBar`, not round the
page: round the page, the bar comes down with the pull and the indicator appears
above it. With a collapsing bar, put `Modifier.topBarCollapse(collapse)` on the
list, inside the refresh, so a pull at the top opens the bar before it starts a
refresh:

```kotlin
Column {
    TopBar(style = TopBarStyle.Large, collapseState = collapse) { +"Departures" }
    PullToRefresh(refreshing, onRefresh, rows, Modifier.weight(1f)) {
        LazyColumn(Modifier.topBarCollapse(collapse), state = rows) { … }
    }
}
```

**Under a bar drawn over the list** — a `Hero` following its list, with
`rememberTopBarCollapseState(list)` — the list starts below the bar, and so does
the gap a pull opens. Give `indicatorPadding` the top the list's content has,
and the indicator comes in there rather than under the bar:

```kotlin
Box {
    PullToRefresh(refreshing, onRefresh, list, indicatorPadding = PaddingValues(top = collapse.openHeight)) {
        LazyColumn(
            state = list,
            modifier = Modifier.topBarCollapse(collapse),
            contentPadding = PaddingValues(top = collapse.openHeight),
        ) { … }
    }
    TopBar(style = TopBarStyle.Hero, collapseState = collapse, image = { … }) { +"Departures" }
}
```

---

**In the theme's shapes.** The badge is the theme's `pill`, and the pull's arc runs round the badge's own shape, as the spinner that takes over from it does: a circle by default, a square in a square theme.

## Accessibility

The indicator is a **polite live region** whose description tracks the gesture —
pull, release, refreshing — so a state that is otherwise conveyed only by a
rotating arrow is spoken.

But it is still a gesture, and a gesture is not an affordance: **pull to refresh
must never be the only way to refresh.** Put the same action in a menu or a
toolbar. This is the single most common place a screen becomes unrefreshable
without a swipe.

`pullLabel`, `releaseLabel` and `refreshingLabel` are the three things that
region says, and they default from `Theme.strings`. Override them where "refresh"
is not the word — a timetable is *reloaded*, a trip is *replanned*.

At high contrast the disc takes an edge, since a raised disc over the list is
1.00:1 at that tier. The arc drawn while pulling is half a line heavier than a
strong border, so it thickens with the tier.

Under reduced motion the list still follows the finger, and the arc fills with
the pull without turning. Once refreshing, the spinner keeps turning with its
breathing stilled. The list's step to the refreshing position after you let go,
and its return to rest, happen at once: no finger is moving it then.
