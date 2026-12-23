# `NavBar`

*Also on this page: `NavBarScope`, `NavBarStyle`, `NavBarDefaults`.*

The primary navigation on a phone, **at the bottom of the screen**. The
destinations share the bar in equal cells, and one marker, round the whole of the
current one, travels between them.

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
else that belongs inside the bar — a search, a button. It is `slot` in Compose and
`NavSlot` in Svelte.
A slot with a `weight` of zero takes its content's width; above zero it takes that
share of what is left, which is what a search wants — up to 320dp. Without the cap a search on a wide window took all of the room the
destinations left, and a floating bar ran from one edge of the window to the other
around three circles; with it, the bar hugs what it holds on anything wider than a
phone.

### Two styles

| | |
|---|---|
| `Floating` | A capsule inset from every edge, over the page. The default. The page runs under it, and on a wide window it hugs its destinations in the middle. |
| `Docked` | One surface along the bottom edge, the window's width. A firmer footing when the page behind is a list rather than a map. |

A third, free-standing circles with nothing behind them, is gone: a circle
casting its own shadow over a photograph read as a sticker rather than as
navigation, and every other surface in the library has a ground.

### Where a floating bar sits, and what is under it

**Just clear of the system's handle.** A floating bar over iOS's home indicator,
or Android's gesture handle, keeps clear of the handle itself rather than of the
whole strip the system keeps for it: its capsule's foot is about 28dp up from
the window's foot, 14dp above where the handle ends. Padded by the whole strip
it stood 42dp up on an iPhone, over nothing but the indicator. Android's three
buttons take taps, and the bar stays clear of all of them, as a docked bar stays
clear of all of any of them.

**The page fades out under it.** A floating bar is `surface`, and so are the rows
of a list, so over a list the bar was a shadow apart from what it sat on. With
`fadeUnder`, on by default, the page's colour runs solid from the bar's middle to
the window's foot and thins out a little above the capsule, so what scrolls
under the bar fades away rather than running behind it, and its shadow,
a little deeper than the theme's `high`, is all that parts it from the page. The
colour is the one the bar sits on, which a `Surface` and a
`NavigationSuiteScaffold` set, so a page in anything but `background` should be one
of those rather than painted by hand.

<!--compose-->
The colour is `LocalContainerColour`, which `Modifier.background` does not set.
<!--/compose-->

Turning `fadeUnder` off leaves
the page as it is, and gives the capsule a rim instead: a hairline of its own
ink, to part it from rows running behind it. At high contrast nothing fades, and
the bar has its edge.

`showLabels` is off by default. A word under every icon is a row of words, and the
few destinations of a bar are ones its user already knows. A hidden label is still
announced.

**Labels barely change the bar's height.** With them on, each destination's icon
is 20dp rather than 24, two points above its label, and the pair is centred in
the touch target, so a labelled bar is the height of an unlabelled one at the
default type and grows only as the type does. It used to hang its label under a
40dp glyph box: 82dp of floating bar against 64, reported as *"too much space
between the icon and the text, and it's making the navbar huge"*.

**The label and the badge fit inside the marker.** The marker round the current
destination has rounded ends, so it is narrower at the bottom, where the label
sits, than across its middle. A label is measured to that narrower width and
ends in an ellipsis where the marker's shape does. A badge sits on its icon's
top-trailing corner and moves inward as far as it has to so that it stays inside the
marker. It used to poke out over the bar.

With circles rather than cells (see below), the default `arrangement` spreads
them across a phone's width and gathers them in the middle of anything
wider.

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

Two destinations either side of the thing people came to do. The search is a
[`NavSearch`](nav-search.md), a pill that opens a field over the screen rather than
raising the keyboard inside the bar. `NavigationSuiteScaffold` puts one there by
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
**beside** the capsule, a small gap after it, on the page and centred on the
capsule's height: a round button squeezed into a capsule of round destinations
reads as one more destination, and a 56dp button in a 64dp capsule has 4dp
round it where the circles have 12. On a phone the capsule narrows to make room; on anything wider the two
are centred together. It sits after the bar in reading order, so in a
right-to-left layout it is on the left.

Beside the capsule the action is on the page, with nothing behind it, so it has
to bring its own surface, which a floating action button does. A plain icon
button belongs in a slot.

A `Docked` bar has no beside: it puts the action inside, after everything else.

### Its shape, cells or circles

By default the bar is a tab bar: **cells that share it**, and **a marker round the
whole of the current destination**, glyph and label. The marker's shape follows
the bar's. In a floating bar it is a capsule inside the capsule, as far from the
bar's ends as from its top and bottom, so it is the bar's shape a size smaller,
with labels or without. It used to be the
theme's medium corner whatever the bar, a box inside a pill: *"our new defaults
look really terrible with labels enabled"*. A docked bar has no corners to follow,
and has the medium corner.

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

A destination marker wants cells to fill: on natural widths it only outlines each
word. With cells, the capsule's padding at the ends is the same as at its top and
bottom, so the highlight sits the same distance from every edge, and a slot or an
action beside the cells keeps the usual gap from them. A press washes the whole
cell rather than the glyph. A bar with a `shape` of its own gets the medium corner:
pass the marker's shape too to match it.

`NavigationSuiteScaffold` passes all three on as `barShape`, `barItemWidth` and
`barMarker`; a rail's marker stays its own.

### The marker reaches for a press

Press a destination other than the current one and, before the finger lifts, the
marker leans a little toward it and stretches from the edge it is leaving: a
promise of where it is going, not the trip. Let go and it goes. Slide off the
destination instead and the press is cancelled, and the marker settles back.
However far away the destination is, the lean is the same small nudge. A rail's,
a tab bar's and a segmented control's markers do the same.

### Dragging the marker

The marker can be dragged, as a segmented control's thumb can. Put a finger on
a destination and slide it sideways: the marker comes with the finger, leaning
and stretching toward it, and snaps from destination to destination with a tick at each, the
colours following. A drag that starts on another destination than the chosen one
ticks as the marker jumps to it, too. Let go on one and it is chosen, once, as a
press on it would be.

**By default the choice waits for the finger to lift.** A segmented control
changes its value at every boundary it crosses, because a value is cheap to
change back. A destination is a page: choosing each one the finger passed over
would build and throw away every screen on the way. A drag that comes back to
where it started, or that something else takes away, chooses nothing, and a tap
is still a tap.

**Choosing while dragging chooses each destination as the marker reaches it**, once, the way a segmented control does, and the lift
chooses nothing more. It is for pages cheap enough to scrub across, where
seeing each one as the finger passes is the point. Asked for as an option:
*"when you drag the navbar selection indicator, it can switch tabs as you're
dragging"*.

**A group is somewhere to drag it, too.** Let go of the marker over a
[group](#a-group-in-a-bar) and its menu opens, inviting a pick, and the group
keeps the marker for as long as the menu is open. Pick from it and the marker
stays, the group now carrying where you are; close it without a pick and the
marker goes back to where it was. Asked for: *"when you drag the selection
indicator onto an option that's a dropdown, the dropdown expands, inviting the
user to pick an option"*. Only on the lift, under either rule: a menu that
opened under a finger on its way past would be a menu in the way of the next
destination, so a drag across a group to the one beyond opens nothing and, while
choosing as it goes, skips the group.

Only sideways, and only from a destination or a group: a slot — a search — keeps
its own gestures.

<!--compose-->
`markerDrag` is a `NavMarkerDrag`: `SelectOnRelease`, `SelectWhileDragging`, or
`Off`, which turns dragging off.
<!--/compose-->

<!--svelte-->
In Svelte `markerDrag` is `'selectOnRelease'`, `'selectWhileDragging'`, or `'off'`,
which turns dragging off.
<!--/svelte-->

The same setting drags a [rail's marker](nav-rail.md#dragging-the-marker) and a
[tab bar's](tab-bar.md#dragging-the-marker), whenever the row they are in has
nothing to scroll. A bar never scrolls, so a bar's always can.

### A group in a bar

A group is a circle that opens a menu of its destinations above the bar. While
the selected destination is inside it, the group's circle carries the marker,
and the marker can be dragged to it to open it.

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

**More is the end of a bar with too many destinations**: a circle of the library's
three dots, named "More" in the theme's words, that opens a menu of what is
written inside it. A group with nothing left to decide — no icon, no name and no
key to choose — asked for as *"an easy api to add a '…' menu to the end with one
of those dropdown options. this is useful for lots of nav items"*. A bar has
room for about five destinations; an app with eight puts the first four in the
bar and the rest in it.

It belongs to every [surface](nav-scope.md) rather than to a bar, so the same
destinations read right in a `NavigationSuiteScaffold`: in a rail, which has room, the
destinations inside it are drawn in line with the rest, as if it were not there. Like any group it carries the marker while the current destination is
inside it. One per surface.

---

## Accessibility

<!--compose-->
Destinations are `Role.Tab` inside a `selectableGroup()`. A slot is outside the
count, so a search is not announced as "3 of 5" among four destinations. A group
is a `Role.Button` that opens a menu, and `more` is one named "More" — the
theme's word, so a translation reaches it.
<!--/compose-->

<!--svelte-->
In Svelte the destinations are links in a `<nav>`, and the current one says so with
`aria-current`: that is what a browser's screen reader expects of a site's
navigation. The bar is called "Navigation" unless it has
an `aria-label`. A group is a button that opens a menu, and so is `NavMore`, which
is named "More" in the theme's words, so a translation reaches it.
<!--/svelte-->

Dragging the marker is a shortcut for a finger and adds nothing to the tree:
each destination is still its own, chosen by a screen reader's activation, a
switch or a key exactly as before, and a group still opens by its own
activation.

At high contrast the bar takes an edge, in place of its rim or its deeper
shadow, and the page does not fade out under it: a fade is a gradient of
nearly-the-same colour, which is what that tier exists to remove. The travelling
marker takes an accent outline, because a tint alone is too
faint at that tier, and the focus ring is drawn thicker.

The fade under a floating bar is drawn, not laid out: nothing under it becomes
unreachable, and a screen reader still finds the rows it covers.

Under reduced motion the marker does not travel: it fades out and fades up on
the new destination, and it does not lean toward a finger dragging it or a
destination being pressed. The selected icon's slight growth is a short tween with no
overshoot, a press is a tonal wash at every setting, and a group's menu fades in
rather than growing out of the bar.
