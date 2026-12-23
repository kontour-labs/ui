# `TabBar` / `Tab`

<!--sample:TabBarBasics-->
```kotlin
var selected by remember { mutableStateOf("departures") }

TabBar {
    Tab(
        selected = selected == "departures",
        onClick = { selected = "departures" },
        key = "departures",
    ) {
        +"Departures"
    }
    Tab(
        selected = selected == "arrivals",
        onClick = { selected = "arrivals" },
        key = "arrivals",
    ) {
        +"Arrivals"
    }
}
```

<!--sample:TabBarBasics-->
```svelte
<script lang="ts">
	import { Tab, TabBar } from '@kontour-labs/ui';

	let view = $state('departures');
</script>

<TabBar aria-label="Perth Underground">
	<Tab key="departures" selected={view === 'departures'} onclick={() => (view = 'departures')} aria-controls="view">Departures</Tab>
	<Tab key="arrivals" selected={view === 'arrivals'} onclick={() => (view = 'arrivals')} aria-controls="view">Arrivals</Tab>
</TabBar>
<div id="view" role="tabpanel" aria-label={view} tabindex="0">…</div>
```

**`TabBar` is not app navigation.** Tabs switch between views of one screen, such as
a stop's departures and arrivals. Used for destinations, a tab bar leaves the user
with no back stack and no sense of where they are.

<!--svelte-->
In Svelte the views can be pages of their own. Give the bar `links` and each tab an
`href`, and the tab for the open page is chosen by itself. The bar is then a `<nav>`
of links instead of a list of tabs.
<!--/svelte-->

Its indicator is one pill that slides between tabs, as
[`SegmentedControl`](segmented-control.md)'s thumb does, so the row reads as a
single control with a moving part. Pressing another tab does not move the pill: like
the [nav bar's marker](nav-bar.md#the-marker-reaches-for-a-press), it waits for the
tap.

There is no rule under the bar by default: `showDivider` is `false`, matching
[`TopBar`](top-bar.md). The pill already shows the selection, and no other
navigation surface in the library has a rule as well.

**Use `SegmentedControl` instead** when you are switching a value and not a view.
Tabs are announced as tabs and segments as radio buttons, and a screen reader user
acts on that difference.

### The marker is sized to the bar, not to the label

`TabBar` is 48dp tall and each tab fills it. The pill is that height less one grid
step of air above and below: 40dp, on every platform.

<!--compose-->
The pill's height does not follow the platform's touch target.
`minimumTouchTarget()` grows a tab to `Sizing.minTouchTarget`, which is 24dp on
desktop, 44 on iOS and web, and 48 on Android, so a pill sized from the tab would be
a different height on each.
<!--/compose-->

### A squeezed tab keeps its label

A tab has `md` of padding either side of its label, which gives the marker room.
That is 32dp, so if the padding were fixed, a tab squeezed to 48dp would leave its
label 16dp. That is narrower than an ellipsis, and the tab would draw nothing at
all.

So the padding gives way: it never takes more than the label keeps. The rule stops
applying at 64dp, twice the padding, so tabs at ordinary widths are unchanged. A
narrower tab shows a truncated word instead of nothing.

### When the labels do not fit

A `TabBar` divides its width evenly between its tabs and lets each label end in an
ellipsis. An even share keeps the last tab from being starved by the ones before it.
A badge always keeps its full size, and the label gives way.

Turn `scrollable` on where the labels matter more than seeing them all at once. A
scrollable bar's tabs are as wide as their own labels, so nothing is cut. It is off
by default because a scrolling row hides options past the edge.

A scrollable bar draws a hairline under its tabs showing how much of the row you are
looking at. It shows on a touch screen too, where a scrollbar is normally hidden,
because nothing else says that there are tabs past the edge. It appears only when
the tabs overflow.

<!--compose-->
`scrollState` is hoisted, so an app can drive or read the position itself.
<!--/compose-->

<!--svelte-->
In Svelte `bind:scroller` gives you the element that scrolls, for the same purpose.
<!--/svelte-->

### Dragging the marker

The pill can be dragged from tab to tab, as the [nav bar's
marker](nav-bar.md#dragging-the-marker) can. It follows the finger and snaps from
tab to tab with a tick at each. By default the tab under the finger when it lifts is
chosen, once. `markerDrag` takes the same choices: to choose each tab as the pill
reaches it, for views cheap enough to scrub across, or to turn dragging off.

**A finger drags the pill only while the row has nothing to scroll.** A fixed bar
never scrolls, so its pill can always be dragged. A scrollable bar's pill can be
dragged while its tabs fit. Once they run past the edge, a finger's drag scrolls the
row. The bar checks this as each drag begins, so a window that narrows, or a tab
added, changes it. A mouse scrolls with its wheel, so it can drag the pill whether
the row scrolls or not.

### Swiping between tabs

A tab swipe goes on the content, not on the bar, because the content is what people
swipe.

```kotlin
TabBar {
    Tab(selected = tab == 0, onClick = { tab = 0 }, key = 0) { +"Departures" }
    Tab(selected = tab == 1, onClick = { tab = 1 }, key = 1) { +"Route map" }
}
Box(Modifier.tabSwipe(selectedIndex = tab, count = 2, onSelectedIndexChange = { tab = it })) {
    when (tab) { 0 -> Departures(); else -> RouteMap() }
}
```

<!--sample:TabSwipeBasics-->
```svelte
<script lang="ts">
	import { Tab, TabBar, tabSwipe, Text } from '@kontour-labs/ui';

	let tab = $state(0);
</script>

<TabBar aria-label="Perth Underground">
	<Tab key="departures" selected={tab === 0} onclick={() => (tab = 0)} aria-controls="pane">Departures</Tab>
	<Tab key="map" selected={tab === 1} onclick={() => (tab = 1)} aria-controls="pane">Route map</Tab>
</TabBar>
<div
	id="pane"
	role="tabpanel"
	aria-label={tab === 0 ? 'Departures' : 'Route map'}
	tabindex="0"
	{@attach tabSwipe({ selectedIndex: tab, count: 2, onSelectedIndexChange: (index) => (tab = index) })}
>
	{#if tab === 0}<Text>Departures</Text>{:else}<Text>Route map</Text>{/if}
</div>
```

It moves to the next tab at every quarter of the pane's width while the finger is
down, so the indicator travels with the drag and a long drag steps through several
tabs. Each step chooses its tab and is felt as a detent crossed. The lift adds
nothing.

<!--compose-->
It does not take drags from what it wraps. A child gets the main pointer pass before
its ancestor does, so a carousel or a scrolling row inside the tab keeps its own
drags. The swipe gets only what nothing inside wanted.
<!--/compose-->

<!--svelte-->
In Svelte it doesn't take drags from what it wraps either. A carousel, a slider or a
scrolling row inside the tab keeps its own drags, and the page still scrolls up and
down. A mouse selects the words, as it does anywhere on a page.
<!--/svelte-->

---

## Accessibility

<!--compose-->
Tabs are `Role.Tab` inside a `selectableGroup()`, so a screen reader announces "2 of
3" and which one is selected. The bar draws the travelling pill, which carries no
semantics: the tab reports the selection.
<!--/compose-->

<!--compose-->
In a browser under Compose 1.12 this is announced as a button, with no state: see
[In the browser](../accessibility.md#in-the-browser).
<!--/compose-->

<!--svelte-->
In Svelte the bar is a `tablist` and each tab a `tab`. It is one stop for the Tab
key, with the arrows, Home and End going between the tabs. Name the bar with
`aria-label`, and say which panel each tab shows with `aria-controls`: the `id` of
an element with `role="tabpanel"` and a name of its own. With `links` it is a
`<nav>`, and the current link says so with `aria-current`.
<!--/svelte-->

The overflow menu button, in `actions`, sits outside the group. Inside it, the
button would be counted as a tab, and a bar with three tabs would announce four.

A tab bar changes what is below it. Where that content is a separate scrolling
region, give it a heading, so a user who has switched tabs can find it.

At high contrast the travelling pill takes an accent outline round its tint. A
scrolling bar's scrollbar stays at full ink when idle instead of half. The focus
ring and the rule that `showDivider` draws are thicker.

Under reduced motion the pill does not slide between tabs: it fades out and fades up
on the tab chosen, and it does not lean toward a finger dragging it. A tab's press
is a tonal wash at every setting.
