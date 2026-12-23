# `NavBar`

*Also on this page: `NavBarScope`, `NavBarStyle`, `NavBarDefaults`.*

The primary navigation on a phone, at the bottom of the screen. The destinations
share the bar in equal cells. One marker, round the whole of the current
destination, travels between them.

<!--sample:NavBarBasics-->
```kotlin
var here by remember { mutableStateOf("map") }

// Docked to the bottom edge rather than floating over the page, with a word
// under each icon for an app whose icons are not obvious.
NavBar(style = NavBarStyle.Docked, showLabels = true) {
    item(here == "map", { here = "map" }, key = "map", icon = Tabler.Outline.Map) { +"Map" }
    item(here == "plan", { here = "plan" }, key = "plan", icon = Tabler.Outline.Calendar) { +"Plan" }
    item(here == "me", { here = "me" }, key = "me", icon = Tabler.Outline.User) { +"Me" }
}
```

<!--sample:NavBarBasics-->
```svelte
<script lang="ts">
	import { NavBar, NavItem } from '@kontour-labs/ui';
	import { IconCalendar, IconMap, IconUser } from '@tabler/icons-svelte-runes';
</script>

<!-- Docked to the bottom edge rather than floating over the page, with a word
     under each icon for an app whose icons are not obvious. -->
<NavBar barStyle="docked" showLabels>
	<NavItem label="Map" icon={IconMap} href="/map" />
	<NavItem label="Plan" icon={IconCalendar} href="/plan" />
	<NavItem label="Me" icon={IconUser} href="/me" />
</NavBar>
```

<!--svelte-->
In Svelte the bar takes its place in the page like anything else. Pin it to the foot
of the window yourself, or let a
[`NavigationSuiteScaffold`](navigation-suite-scaffold.md) do it.
<!--/svelte-->

The content is a [`NavScope`](nav-scope.md) with one addition: a slot, for anything
else that belongs inside the bar, such as a search or a button. It is `slot` in
Compose and `NavSlot` in Svelte.

A slot with a `weight` of zero takes its content's width. Above zero it takes that
share of what is left, up to 320dp, which is what a search wants. The cap keeps the
bar hugging what it holds on anything wider than a phone. Without it, a search would
stretch a floating bar from one edge of a wide window to the other.

### Two styles

| | |
|---|---|
| `Floating` | A capsule inset from every edge, over the page. The default. The page runs under it, and on a wide window it hugs its destinations in the middle. |
| `Docked` | One surface along the bottom edge, the window's width. A firmer footing when the page behind is a list rather than a map. |

There is no style of free-standing circles with nothing behind them. Over a
photograph, a circle casting its own shadow looks like a sticker and not like
navigation.

### Where a floating bar sits, and what is under it

**Just clear of the system's handle.** Over iOS's home indicator or Android's
gesture handle, a floating bar keeps clear of the handle itself, not of the whole
strip the system keeps for it. The capsule's foot is about 28dp up from the window's
foot, 14dp above where the handle ends. Android's three buttons take taps, so the
bar stays clear of all of them. A docked bar stays clear of the whole strip in every
case.

**The page fades out under it.** A floating bar is `surface`, and so are the rows of
a list, so over a list only a shadow would separate them. With `fadeUnder`, on by
default, what scrolls under the bar fades away. The page's colour is solid from the
bar's middle to the window's foot, and thins out a little above the capsule. The
bar's shadow is a little deeper than the theme's `high`, and is all that parts the
bar from the page.

The colour is the one the bar sits on, which a `Surface` and a
`NavigationSuiteScaffold` set. If a page is in anything but `background`, make it
one of those instead of painting it by hand.

<!--compose-->
The colour is `LocalContainerColour`, which `Modifier.background` does not set.
<!--/compose-->

Turning `fadeUnder` off leaves the page as it is and gives the capsule a rim
instead, a hairline of its own ink, to part it from rows running behind it. At high
contrast nothing fades, and the bar has its edge.

`showLabels` is off by default, because a bar has few destinations and its users
already know them. A hidden label is still announced.

**Labels barely change the bar's height.** With them on, each destination's icon is
20dp instead of 24, two points above its label, and the pair is centred in the touch
target. So a labelled bar is the height of an unlabelled one at the default type,
and grows only as the type does.

**The label and the badge fit inside the marker.** The marker round the current
destination has rounded ends, so it is narrower at the bottom, where the label sits,
than across its middle. A label is measured to that narrower width and ends in an
ellipsis where the marker's shape does. A badge sits on its icon's top-trailing
corner, and moves inward as far as it has to so that it stays inside the marker.

With circles instead of cells (see below), the default `arrangement` spreads them
across a phone's width and gathers them in the middle of anything wider.

### A search in the middle of it

<!--sample:NavBarCentreSearch-->
```kotlin
var here by remember { mutableStateOf("home") }
val search = rememberNavSearchState()

// The search in the middle, two destinations either side: the thing people
// came to do between the places they might go.
NavBar {
    item(here == "home", { here = "home" }, key = "home", icon = Tabler.Outline.Home) { +"Home" }
    item(here == "map", { here = "map" }, key = "map", icon = Tabler.Outline.Map) { +"Map" }
    slot(weight = 1f) { NavSearch(state = search, searchIcon = Tabler.Outline.Search) }
    item(here == "plan", { here = "plan" }, key = "plan", icon = Tabler.Outline.Calendar) { +"Plan" }
    item(here == "me", { here = "me" }, key = "me", icon = Tabler.Outline.User) { +"Me" }
}
```

<!--sample:NavBarCentreSearch-->
```svelte
<script lang="ts">
	import { NavBar, NavItem, NavSearch, NavSearchState, NavSlot } from '@kontour-labs/ui';
	import { IconCalendar, IconHome, IconMap, IconUser } from '@tabler/icons-svelte-runes';

	const search = new NavSearchState();
</script>

<!-- The search in the middle, two destinations either side: the thing people
     came to do between the places they might go. -->
<NavBar>
	<NavItem label="Home" icon={IconHome} href="/" />
	<NavItem label="Map" icon={IconMap} href="/map" />
	<NavSlot weight={1}><NavSearch state={search} /></NavSlot>
	<NavItem label="Plan" icon={IconCalendar} href="/plan" />
	<NavItem label="Me" icon={IconUser} href="/me" />
</NavBar>
```

This puts two destinations either side of the search. The search is a
[`NavSearch`](nav-search.md), a pill that opens a field over the screen, so the
keyboard is not raised inside the bar. `NavigationSuiteScaffold` puts one there by
counting destinations: a `searchIndex` of 2.

### A floating action beside it

<!--sample:NavBarAction-->
```kotlin
var here by remember { mutableStateOf("map") }

// Beside the capsule, not in it: a floating action button has a surface of
// its own, and on a phone the capsule narrows to make room for it.
NavBar(
    action = {
        FloatingActionButton(onClick = { newTrip() }, icon = Tabler.Outline.Plus, contentDescription = "New trip")
    },
) {
    item(here == "map", { here = "map" }, key = "map", icon = Tabler.Outline.Map) { +"Map" }
    item(here == "plan", { here = "plan" }, key = "plan", icon = Tabler.Outline.Calendar) { +"Plan" }
    item(here == "me", { here = "me" }, key = "me", icon = Tabler.Outline.User) { +"Me" }
}
```

<!--sample:NavBarAction-->
```svelte
<script lang="ts">
	import { FloatingActionButton, NavBar, NavItem } from '@kontour-labs/ui';
	import { IconCalendar, IconMap, IconPlus, IconUser } from '@tabler/icons-svelte-runes';
</script>

<!-- Beside the capsule, not in it: a floating action button has a surface of
     its own, and on a phone the capsule narrows to make room for it. -->
<NavBar>
	<NavItem label="Map" icon={IconMap} href="/map" />
	<NavItem label="Plan" icon={IconCalendar} href="/plan" />
	<NavItem label="Me" icon={IconUser} href="/me" />
	{#snippet action()}
		<FloatingActionButton icon={IconPlus} aria-label="New trip" href="/trips/new" />
	{/snippet}
</NavBar>
```

A floating action button goes in `action`, not in a slot. A floating bar puts it
beside the capsule, a small gap after it, on the page and centred on the capsule's
height. Inside a capsule of round destinations a round button looks like one more
destination, and a 56dp button in a 64dp capsule has only 4dp round it where the
circles have 12.

On a phone the capsule narrows to make room. On anything wider the two are centred
together. The action comes after the bar in reading order, so in a right-to-left
layout it is on the left.

Beside the capsule the action has nothing behind it but the page, so it has to bring
its own surface, as a floating action button does. A plain icon button belongs in a
slot.

A `Docked` bar has no room beside it, so it puts the action inside, after everything
else.

### Its shape, cells or circles

By default the bar is a row of cells that share its width, with a marker round the
whole of the current destination, glyph and label. The marker's shape follows the
bar's. In a floating bar it is a smaller capsule inside the capsule, as far from the
bar's ends as from its top and bottom, with labels or without. A docked bar has no
corners to follow, so its marker has the theme's medium corner.

The other look is circles:

<!--sample:NavBarCircles-->
```kotlin
var here by remember { mutableStateOf("drive") }

// Circles rather than cells: each destination as wide as it needs, spread
// across a phone and gathered in the middle of anything wider, and the
// marker a circle behind the glyph.
NavBar(
    itemWidth = NavBarItemWidth.Natural,
    marker = NavBarDefaults.glyphMarker(),
) {
    item(here == "drive", { here = "drive" }, key = "drive", icon = Tabler.Outline.Car) { +"Drive" }
    item(here == "shop", { here = "shop" }, key = "shop", icon = Tabler.Outline.Basket) { +"Shop" }
    item(here == "you", { here = "you" }, key = "you", icon = Tabler.Outline.User) { +"You" }
}
```

<!--sample:NavBarCircles-->
```svelte
<script lang="ts">
	import { NavBar, NavItem } from '@kontour-labs/ui';
	import { IconBasket, IconCar, IconUser } from '@tabler/icons-svelte-runes';
</script>

<!-- Circles rather than cells: each destination as wide as it needs, spread
     across a phone and gathered in the middle of anything wider, and the
     marker a circle behind the glyph. -->
<NavBar itemWidth="natural" marker="glyph">
	<NavItem label="Drive" icon={IconCar} href="/drive" />
	<NavItem label="Shop" icon={IconBasket} href="/shop" />
	<NavItem label="You" icon={IconUser} href="/you" />
</NavBar>
```

Three parameters change how the bar is drawn without changing what it holds:

| | |
|---|---|
| `shape` | The bar's own outline. Left out, it is a capsule when floating and square when docked; a 20dp corner is a floating rounded rectangle. |
| `itemWidth` | `Equal`, the default: cells that share the bar, touching, up to 168dp each. Beside a search they are only as wide as the widest destination needs, and the search has the rest. Or `Natural`: each destination as wide as it needs, spread across a phone and gathered on anything wider. |
| `marker` | A destination marker, the default: a highlight round the whole destination, in the bar's shape unless given one. Or a glyph marker: the circle behind the glyph, in any size or shape. |

<!--compose-->
The markers are `NavBarDefaults.destinationMarker(shape, inset)` and
`NavBarDefaults.glyphMarker(size, shape)`. The caps are
`NavBarDefaults.EqualItemMaxWidth` and `SlotMaxWidth`, and
`NavBarDefaults.arrangementFor(spans)` is the arrangement of circles.
<!--/compose-->

<!--svelte-->
In Svelte `marker` is `'destination'` or `'glyph'`, or one with a shape or a size of
its own: `{ around: 'destination', shape, inset }` and
`{ around: 'glyph', width, height, shape }`.
<!--/svelte-->

Use a destination marker with cells: on natural widths it only outlines each word.
With cells, the capsule's padding at the ends is the same as at its top and bottom,
so the highlight sits the same distance from every edge. A slot or an action beside
the cells keeps the usual gap from them. A press washes the whole cell, not only the
glyph.

In a bar with a `shape` of its own the marker gets the medium corner. Pass the
marker's shape too to match the bar's.

`NavigationSuiteScaffold` passes all three on as `barShape`, `barItemWidth` and
`barMarker`. A rail's marker stays its own.

### The marker reaches for a press

The marker of a bar, a rail or a tab bar waits for the tap. A press on another
destination does not move it, and it travels when the destination is chosen. Slide
off the destination before lifting and the press is cancelled, so nothing is chosen.
People switch destinations all day, and a twitch toward each one before the marker
went would be distracting.

A drag does move the marker toward the finger, as below. A segmented control's thumb
is different: it leans a little toward a segment as it is pressed.

### Dragging the marker

The marker can be dragged, as a segmented control's thumb can. Put a finger on a
destination and slide it sideways. The marker leans and stretches toward the finger
and snaps from destination to destination, with a tick at each, and the colours
follow. If the drag starts on a destination other than the chosen one, the marker
jumps to it with a tick too. Let go on a destination and it is chosen, once, as a
press on it would be.

**By default the choice waits for the finger to lift.** A segmented control changes
its value at every boundary it crosses, because a value is cheap to change back. A
destination is a page, and choosing each one the finger passed over would build and
throw away every screen on the way. A drag that comes back to where it started, or
that something else takes away, chooses nothing. A tap is still a tap.

**Choosing while dragging chooses each destination as the marker reaches it**, once,
as a segmented control does, and the lift chooses nothing more. Use it for pages
cheap enough to scrub across, where seeing each one as the finger passes is useful.

**The marker can be dragged to a group, too.** Let go of it over a
[group](#a-group-in-a-bar) and the group's menu opens. The group keeps the marker
for as long as the menu is open. Pick from the menu and the marker stays, since the
group now holds the current destination. Close it without a pick and the marker goes
back to where it was.

The menu opens only on the lift, under either rule, so that it is never in the way
of the next destination. A drag across a group to the one beyond opens nothing and,
while choosing as it goes, skips the group.

The drag works only sideways, and only from a destination or a group. A slot, such
as a search, keeps its own gestures.

<!--compose-->
`markerDrag` is a `NavMarkerDrag`: `SelectOnRelease`, `SelectWhileDragging`, or
`Off`, which turns dragging off.
<!--/compose-->

<!--svelte-->
In Svelte `markerDrag` is `'selectOnRelease'`, `'selectWhileDragging'`, or `'off'`,
which turns dragging off.
<!--/svelte-->

The same setting drags a [rail's marker](nav-rail.md#dragging-the-marker) and a [tab
bar's](tab-bar.md#dragging-the-marker). A finger can drag those only while the row
they are in has nothing to scroll. A mouse always can, since it scrolls with its
wheel. A bar never scrolls, so its marker can always be dragged.

### A group in a bar

A group is a destination that opens a menu of its own destinations above the bar. While
the selected one is inside it, the group carries the marker. The marker
can also be dragged to the group to open it.

### More than a bar has room for

<!--sample:NavBarMore-->
```kotlin
var here by remember { mutableStateOf("home") }

// The destinations with no room of their own go in `more`, at the end: a
// circle of three dots that opens a menu of them. In a rail there is room,
// and they are drawn in line with the rest.
NavBar {
    item(here == "home", { here = "home" }, key = "home", icon = Tabler.Outline.Home) { +"Home" }
    item(here == "map", { here = "map" }, key = "map", icon = Tabler.Outline.Map) { +"Map" }
    item(here == "plan", { here = "plan" }, key = "plan", icon = Tabler.Outline.Calendar) { +"Plan" }
    more {
        item(here == "alerts", { here = "alerts" }, key = "alerts", icon = Tabler.Outline.Bell) { +"Alerts" }
        item(here == "saved", { here = "saved" }, key = "saved", icon = Tabler.Outline.Star) { +"Saved" }
        item(here == "me", { here = "me" }, key = "me", icon = Tabler.Outline.User) { +"Me" }
    }
}
```

<!--sample:NavBarMore-->
```svelte
<script lang="ts">
	import { NavBar, NavItem, NavMore } from '@kontour-labs/ui';
	import { IconBell, IconCalendar, IconHome, IconMap, IconStar, IconUser } from '@tabler/icons-svelte-runes';
</script>

<!-- The destinations with no room of their own go in `NavMore`, at the end: a
     circle of three dots that opens a menu of them. In a rail there is room,
     and they are drawn in line with the rest. -->
<NavBar>
	<NavItem label="Home" icon={IconHome} href="/" />
	<NavItem label="Map" icon={IconMap} href="/map" />
	<NavItem label="Plan" icon={IconCalendar} href="/plan" />
	<NavMore>
		<NavItem label="Alerts" icon={IconBell} href="/alerts" />
		<NavItem label="Saved" icon={IconStar} href="/saved" />
		<NavItem label="Me" icon={IconUser} href="/me" />
	</NavMore>
</NavBar>
```

**More goes at the end of a bar with too many destinations.** It is a circle of the
library's three dots, named "More" in the theme's words, that opens a menu of what
is written inside it. It is a group with no icon, name or key to choose. A bar has
room for about five destinations, so an app with eight puts the first four in the
bar and the rest in More.

Every [surface](nav-scope.md) takes it, so the same destinations work in a
`NavigationSuiteScaffold`. A rail has room, so it draws the destinations inside More
in line with the rest, as if it were not there. Like any group it carries the marker
while the current destination is inside it. Use one per surface.

---

## Accessibility

<!--compose-->
Destinations are `Role.Tab` inside a `selectableGroup()`. A slot is outside the
count, so a search is not announced as "3 of 5" among four destinations. A group is
a `Role.Button` that opens a menu. `more` is one named "More", which is the theme's
word, so a translation reaches it.
<!--/compose-->

<!--svelte-->
In Svelte the destinations are links in a `<nav>`, and the current one says so with
`aria-current`, as a browser's screen reader expects of a site's navigation. The bar
is called "Navigation" unless it has an `aria-label`. A group is a button that opens
a menu, and so is `NavMore`, which is named "More" in the theme's words, so a
translation reaches it.
<!--/svelte-->

Dragging the marker is a shortcut for a finger and adds nothing to the accessibility
tree. Each destination is still its own, chosen by a screen reader's activation, a
switch or a key, and a group still opens by its own activation.

At high contrast the bar takes an edge, in place of its rim or its deeper shadow.
The page does not fade out under it, because a fade is a gradient of nearly the same
colour, which that tier removes. The travelling marker takes an accent outline,
because a tint alone is too faint at that tier, and the focus ring is drawn thicker.

The fade under a floating bar is only drawn and takes no part in layout. Nothing
under it becomes unreachable, and a screen reader still finds the rows it covers.

Under reduced motion the marker does not travel: it fades out and fades up on the
new destination, and it does not lean toward a finger dragging it. The selected
icon's slight growth is a short tween with no overshoot. A press is a tonal wash at
every setting, and a group's menu fades in instead of growing out of the bar.
