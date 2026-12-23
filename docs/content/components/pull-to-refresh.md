# `PullToRefresh`

Pull at the top of a list to reload. The indicator grows in with the pull, and only
a pull past the threshold refreshes, so a list that is merely over-scrolled does not fire
a request.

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
`LazyGridState` or `ScrollState`, and it tells the refresh when the list is at its
top. It is required. Pass `null` for content that does not scroll, or whose state
you cannot get.

**A finger or a pen pulls, and a mouse does not.** Since 0.5.7 a mouse pulls only
with `pullsWithMouse = true`, because a desktop's lists do not drag. A laptop with
a touchscreen pulls by touch. With it on, a mouse pulls only where `scrollState`
says the list is at its top. Without a `scrollState` the refresh judges from the
scrolls it sees going past, so it misses a list moved any other way: by a key, by
`animateScrollToItem`, or by a position restored partway down.

**A scrollbar's thumb is not a pull.** Dragging the thumb up past the top of its
track does not start a refresh. Before 0.5.7 it did.

**A pull straight after a fling works.** A fling into the top of a list leaves the
platform's bounce settling. Since 0.5.7 a pull is heard at once, without waiting
for iOS's bounce to finish.

**A wheel is not a pull.** Spinning a wheel at the top of a list asks for what is
above, and there is nothing there, so nothing happens. A pull needs a held
pointer: press, drag, decide, let go.

**The ring stops at three quarters, and the spinner contracts out of it.** The arc
grows and turns with the finger to about 270° at the threshold. The spinner then
opens at that length and that angle, and shortens into its own over a beat, so
nothing jumps when the gesture commits.

**The indicator reaches full size before the finger is done.** Its scale and its
opacity ramp over the first 40% of the pull, so the arc can be seen from early on.
It still grows in from nothing, so a stray one-pixel drag does not flash a control
onto the screen.

**The circle never overlaps the list, and is never cut off by the top edge.** It is
centred in the gap the list has vacated, and its drawn diameter is the smaller of
40dp and that gap less a little room at each end. So it grows out of the top edge as the list comes away from it,
and stays at 40dp once the gap is that tall.

**Letting it back slowly does not scroll the page.** Past the threshold the pull
resists, so the indicator moves less than the finger does. The way back closes at
full rate and consumes all of it, and the list underneath stays where it is until
the indicator is fully in.

## Under a top bar

A pull brings down whatever is inside `PullToRefresh`, and the indicator comes in
at its top edge. So put it round the list alone, below the page's `TopBar`. Round
the whole page, the bar would come down with the pull and the indicator would
appear above it. With a collapsing bar, put `Modifier.topBarCollapse(collapse)` on
the list, inside the refresh, so a pull at the top opens the bar before it starts
a refresh:

```kotlin
Column {
    TopBar(style = TopBarStyle.Large, collapseState = collapse) { +"Departures" }
    PullToRefresh(refreshing, onRefresh, rows, Modifier.weight(1f)) {
        LazyColumn(Modifier.topBarCollapse(collapse), state = rows) { … }
    }
}
```

**Under a bar drawn over the list**, such as a `Hero` following its list with
`rememberTopBarCollapseState(list)`, the list starts below the bar, and so does
the gap a pull opens. Set `indicatorPadding` to the top padding of the list's
content, and the indicator comes in there and not under the bar:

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

**In the theme's shapes.** The badge is the theme's `pill`. The pull's arc runs round the badge's own shape, and so does the spinner that takes over from it: a circle by default, a square in a square theme.

## Accessibility

The indicator is a **polite live region** whose description follows the gesture:
pull, release, refreshing. Otherwise only a rotating arrow would show that state.

**Pull to refresh must never be the only way to refresh.** Nothing on the screen shows
that the gesture is there. Put the same action in a menu or a toolbar.

`pullLabel`, `releaseLabel` and `refreshingLabel` are the three things that region
says, and they default from `Theme.strings`. Override them where "refresh" is not
the word: a timetable is *reloaded*, a trip is *replanned*.

At high contrast the disc takes an edge, since a raised disc over the list is
1.00:1 at that tier. The arc drawn while pulling is half a line heavier than a
strong border, so it thickens with the tier.

Under reduced motion the list still follows the finger, and the arc fills with the
pull without turning. Once refreshing, the spinner keeps turning but stops
breathing. After you let go, the list's step to the refreshing position and its
return to rest happen at once, because no finger is moving it then.
