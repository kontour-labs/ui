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

<!--sample:PullToRefreshBasics-->
```svelte
<script lang="ts">
	import { ListGroup, ListItem, PullToRefresh } from '@kontour-labs/ui';

	let refreshing = $state(false);
</script>

<PullToRefresh {refreshing} onRefresh={refresh}>
	<ListGroup>
		{#each stops as stop (stop.name)}
			<ListItem label={stop.name} />
		{/each}
	</ListGroup>
</PullToRefresh>
```

<!--compose-->
**Hand it the list's state.** `scrollState` is the content's `LazyListState`,
`LazyGridState` or `ScrollState`, and it tells the refresh when the list is at its
top. It is required. Pass `null` for content that does not scroll, or whose state
you cannot get.
<!--/compose-->

<!--svelte-->
**In Svelte it goes round the list, and finds what scrolls it**: the page, or a box
inside or outside it. So there is no state to hand it. While it can be pulled, it
keeps the browser's own pull to refresh from answering the same finger.
<!--/svelte-->

**A finger pulls, and a mouse does not.** A mouse pulls only with `pullsWithMouse`
on, because a desktop's lists do not drag. It then pulls by dragging, and by its wheel
or a trackpad scrolled up. A laptop with a touchscreen pulls by touch.

<!--compose-->
A pen pulls as a finger does. With `pullsWithMouse` on, a mouse pulls only where `scrollState` says the list is at its top.
Without a `scrollState` the refresh judges from the scrolls it sees going past, so it
misses a list moved any other way: by a key, by `animateScrollToItem`, or by a
position restored partway down.
<!--/compose-->

<!--svelte-->
In Svelte a mouse that pulls can no longer select the list's words, which is the other
thing a mouse does by dragging.
<!--/svelte-->

**A scrollbar's thumb is not a pull.** Dragging the thumb up past the top of its
track does not start a refresh.

<!--compose-->
**A pull straight after a fling works.** A fling into the top of a list leaves the
platform's bounce settling. A pull is heard at once, without waiting for iOS's bounce
to finish.
<!--/compose-->

**A scroll pulls only from the top.** With `pullsWithMouse` on, a scroll up that begins
with the list at its top pulls, and is let go of when the fingers lift or the wheel
stops. One that began further down stops at the top, so reading your way back up never
refreshes by accident.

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
appear above it.

<!--compose-->
With a collapsing bar, put `Modifier.topBarCollapse(collapse)` on the list, inside the
refresh, so a pull at the top opens the bar before it starts a refresh:
<!--/compose-->

<!--svelte-->
In Svelte a collapsing bar needs nothing more. It opens as the page scrolls back to
its top, and only there does a pull begin:

```svelte
<TopBar barStyle="large" label="Departures" collapseState={collapse} />
<PullToRefresh {refreshing} onRefresh={refresh}>
	<StopRows />
</PullToRefresh>
```
<!--/svelte-->

```kotlin
Column {
    TopBar(style = TopBarStyle.Large, collapseState = collapse) { +"Departures" }
    PullToRefresh(refreshing, onRefresh, rows, Modifier.weight(1f)) {
        LazyColumn(Modifier.topBarCollapse(collapse), state = rows) { … }
    }
}
```

**Under a bar drawn over the list**, the list starts below the bar, and so does the
gap a pull opens. Set `indicatorPadding` to the top padding of the list's content, and
the indicator comes in there and not under the bar.

<!--svelte-->
In Svelte that is a bar of your own, fixed over a box that scrolls. A `TopBar` keeps
its room in the page, in every style, so what follows it needs no padding.

```svelte
<PullToRefresh {refreshing} onRefresh={refresh} indicatorPadding="56px 0 0">
	<div class="list" style="padding-top: 56px">…</div>
</PullToRefresh>
```
<!--/svelte-->

<!--compose-->
A `Hero` following its list with `rememberTopBarCollapseState(list)` is one:
<!--/compose-->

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

<!--svelte-->
In Svelte there is also a "Refresh" button ahead of the list. The Tab key stops at it
and a screen reader finds it, and it is drawn only while the keyboard is on it. It
keeps the focus while it refreshes and says that it is busy. A mouse is shown nothing,
so the menu or the toolbar is still yours to add. `refreshLabel` is its name.
<!--/svelte-->

`pullLabel`, `releaseLabel` and `refreshingLabel` are the three things that region
says, and they default from the theme's strings. Override them where "refresh" is not
the word: a timetable is *reloaded*, a trip is *replanned*.

At high contrast the disc takes an edge, since a raised disc over the list is
1.00:1 at that tier. The arc drawn while pulling is half a line heavier than a
strong border, so it thickens with the tier.

Under reduced motion the list still follows the finger, and the arc fills with the
pull without turning. Once refreshing, the spinner keeps turning but stops
breathing. After you let go, the list's step to the refreshing position and its
return to rest happen at once, because no finger is moving it then.
