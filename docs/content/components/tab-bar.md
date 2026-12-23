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

**`TabBar` is not app navigation.** Tabs stay within one screen — the stop you
are looking at, seen three ways. A tab bar used for destinations leaves the user
with no back stack and no sense of where they are.

<!--svelte-->
In Svelte the views can be pages of their own. Give the bar `links` and each tab an
`href`, and the one for the page that is open is chosen by itself. The bar is then
a `<nav>` of links rather than a list of tabs.
<!--/svelte-->

Its indicator is one **pill** that *slides*, for the same reason
[`SegmentedControl`](segmented-control.md)'s thumb does: the row reads as a
single control with a moving part. It used to be a bar sliding along the bottom
edge with a full-width rule under it, which was the most Material thing in the
library and had no counterpart on any other platform. The mechanism is unchanged
— the same shared indicator box, the same anchor arithmetic — it just says the
same thing in the library's own vocabulary, which is already full of pills.
Press another tab and the pill leans a little toward it before the finger lifts,
as the [nav bar's marker](nav-bar.md#the-marker-reaches-for-a-press) does.

The hairline rule under the bar used to stay, on the grounds that a bar squeezed
narrow enough to clip its labels draws *nothing at all* without it. That was
true, and it is not any more — see below — so `showDivider` now defaults to
`false`, matching [`TopBar`](top-bar.md). A pill *and* a full-width rule is the
sliding-underline bar wearing a different hat, and it is the one thing this bar
had that no other navigation surface in the library does.

**Reach for `SegmentedControl` instead** when you are switching a *value* rather
than a view. Tabs are announced as tabs and segments as radio buttons, and a
screen reader user acts on that difference.

### The marker is sized to the bar, not to the label

`TabBar` is 48dp tall and each tab fills it, so the pill is that height less one
grid step of air above and below: 40dp, on every platform.

<!--compose-->
That last clause is the point. The pill used to be inset from the tab's *own*
box, and a tab is only as tall as its label plus padding unless
`minimumTouchTarget()` grows it — which it does to `Sizing.minTouchTarget`:
**24dp on desktop, 44 on iOS and web, 48 on Android**. So the same bar drew a
24dp marker on one platform, a 32dp one on another and a 36dp one on a third,
inside a bar that is 48dp on all of them. On desktop that is a 97 × 24dp lozenge
— four times as wide as it is tall — floating in the middle of a bar twice its
height. Every other marker in the library is either a constant (the nav bar's
`Fixed(56, 32)`) or exactly the row it marks (the rail's and drawer's
`Inset(vertical = 0.dp)`); this was the only one whose proportions were a
platform guideline.
<!--/compose-->

### A squeezed tab keeps its label

A tab's `md` of padding either side is what gives the marker room around the
label. Fixed, it is 32dp the label can never reclaim — so a bar squeezed to 48dp
gave the label 16dp, which is narrower than the ellipsis it truncates to, and
the tab drew *nothing at all*. The hairline rule was the only ink left, which is
what the argument for keeping it was really describing.

The padding now gives way, under one rule: **it never takes more than the label
keeps.** That needs no number of its own and stops applying at 64dp — twice the
padding — so every width an app actually draws is untouched, and a bar narrower
than any of them shows a truncated word instead of an empty strip.

### When the labels do not fit

A `TabBar` divides its width evenly between its tabs and lets each label
ellipsise. It does not hand the width out in composition order, which starved the
last tab: three tabs and an overflow button on a 360dp phone rendered "Alerts" as
a single "A" with its badge shaved to a red sliver. A badge always keeps its full
size — the label is what gives way.

Turn `scrollable` on where the labels matter more than seeing them all at
once: a scrollable bar's tabs are as wide as their own labels rather than a
share of the bar, so nothing is ellipsised. It is off by default because a
scrolling row hides options past the edge.

A scrollable bar draws a hairline under its tabs showing how much of the row you
are looking at — including on a touch screen, where a scrollbar is normally
hidden. That is the one place the usual rule is wrong: a bar over content you can
already see and drag is clutter, and a bar over tabs you *cannot* see is the only
thing saying they are there. It appears only when the tabs actually overflow.

<!--compose-->
`scrollState` is hoisted so an app can drive or read the position itself.
<!--/compose-->

<!--svelte-->
In Svelte `bind:scroller` gives you the element that scrolls, for the same.
<!--/svelte-->

### Dragging the marker

The pill can be dragged from tab to tab, as the
[nav bar's marker](nav-bar.md#dragging-the-marker) can: it follows the finger,
snaps from tab to tab with a tick at each, and by default the tab under the
finger when it lifts is chosen, once. `markerDrag` takes the same choices: to
choose each tab as the pill reaches it, for views cheap enough to scrub across, or
to turn it off.

**Only while the row has nothing to scroll.** A fixed bar never scrolls, so its
pill can always be dragged. A scrollable bar can be dragged while its tabs fit,
and scrolls, as it always did, once they run past the edge: a drag along a
scroller is the one gesture it cannot share. Which it is is asked as each drag
begins, so a window that narrows, or a tab added, changes it.

### Swiping between tabs

A tab swipe goes on the **content**, not on the bar — nobody swipes a tab
bar, they swipe the thing it is describing.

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

It commits every quarter of the pane's width *while the finger is down*, so the
indicator travels with the drag instead of appearing at the far end once it is
over, and a long drag steps through several tabs. Each of those steps chooses its
tab and is felt as a detent crossed, and the lift adds nothing. It used to spend a
selection's haptic on every step, which made a three-tab drag feel like three
decisions rather than one.

<!--compose-->
It also does not steal from what it wraps. Being an ancestor of the content is
the whole mechanism: a child gets the main pointer pass first, so a carousel or a
scrolling row inside the tab keeps its own drags and the swipe picks up only what
nothing inside wanted.
<!--/compose-->

<!--svelte-->
In Svelte it doesn't steal from what it wraps either: a carousel, a slider or a
scrolling row inside the tab keeps its own drags, and the page still scrolls up and
down. A mouse selects the words, as it does anywhere on a page.
<!--/svelte-->

---

## Accessibility

<!--compose-->
Tabs are `Role.Tab` inside a `selectableGroup()`, so a screen reader announces
"2 of 3" and which one is selected. The travelling pill is drawn by the bar and
carries no semantics — selection is reported by the tab.
<!--/compose-->

<!--compose-->
In a browser under Compose 1.12 this is announced as a button, with no state —
see [In the browser](../accessibility.md#in-the-browser).
<!--/compose-->

<!--svelte-->
In Svelte the bar is a `tablist` and each tab a `tab`, one stop for the Tab key with
the arrows, Home and End going between them. Name the bar with `aria-label`, and say
which panel each shows with `aria-controls`: the `id` of an element with
`role="tabpanel"` and a name of its own. With `links` it is a `<nav>`, and the
current link says so with `aria-current`.
<!--/svelte-->

The overflow menu button, in `actions`, sits **outside** the group deliberately: inside it, it
would be counted as a tab, and the bar would announce four tabs when it has
three.

A tab bar changes what is below it. Where that content is a separate scrolling
region, give it a heading so a user who has switched tabs can find where they
have arrived.

At high contrast the travelling pill takes an accent outline round its tint. A scrolling bar's scrollbar stays at full ink when idle rather
than half, and the focus ring and the rule `showDivider` draws are thicker.

Under reduced motion the pill does not slide between tabs: it fades out and
fades up on the tab chosen, and it does not lean toward a tab being pressed. A tab's press is a tonal wash at every setting.
