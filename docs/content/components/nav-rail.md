# `NavRail`

*Also on this page: `NavRailDefaults`.*

The primary navigation on a window with room beside the content, down the leading
edge. Collapsed, it is a column of icons. Expanded, it is a sidebar with labels,
section titles and groups that open in place. Both are one component at two widths.

<!--sample:NavRailExpanding-->
```kotlin
var here by remember { mutableStateOf("plan") }
var railOpen by remember { mutableStateOf(false) }

// A column of icons that grows into a sidebar. The icons stay where they
// are; the labels are revealed beside them.
NavRail(expanded = railOpen, onExpandedChange = { railOpen = it }) {
    item(here == "plan", { here = "plan" }, key = "plan", icon = Tabler.Outline.Map) { +"Plan" }
    item(here == "saved", { here = "saved" }, key = "saved", icon = Tabler.Outline.Star) { +"Saved" }
}
```

<!--sample:NavRailExpanding-->
```svelte
<script lang="ts">
	import { NavItem, NavRail } from '@kontour-labs/ui';
	import { IconMap, IconStar } from '@tabler/icons-svelte-runes';

	let railOpen = $state(false);
</script>

<!-- A column of icons that grows into a sidebar. The icons stay where they
     are; the labels are revealed beside them. -->
<NavRail expanded={railOpen} onExpandedChange={(expanded) => (railOpen = expanded)}>
	<NavItem label="Plan" icon={IconMap} href="/plan" />
	<NavItem label="Saved" icon={IconStar} href="/saved" />
</NavRail>
```

Pass `onExpandedChange` to show the toggle. Leave it out for a rail fixed at
whatever `expanded` says: one that is always expanded is a permanent sidebar.

**The icons do not move as the rail grows.** A destination is an icon beside its
label at every width, in a glyph box that is always the same size. The growing rail
reveals the labels and rearranges nothing.

**The rail's width drives the whole expansion.** The labels, the chevrons and the
section titles fade in with the width over the second half, once a label can start
to fit. Each title fades in over the hairline that stood for it, which fades out. A
label is one line at every width. It ends in an ellipsis while the rail is too
narrow for it, and never breaks at a word.

An open group's destinations unfold, and slide into their indent, as the rail makes
room for them. When the rail collapses they fold up with it, and are gone at the
halfway point.

Two things happen at the halfway point instead of gradually: a group changes between
a disclosure and a menu, and the labels change between drawn text and names that a
screen reader reads.

<!--compose-->
The width is applied in layout, so a growing rail lays out and draws every frame but
composes only twice.
<!--/compose-->

**Expanded, it is as dense as a drawer.** A row is its icon with `sm` above and
below, which makes 48dp, the touch target. Rows are `xxs` apart, and a label sits
`md` from its icon. The glyph box is as wide as a collapsed rail needs, so the icons
stay put, but only as tall as an icon, so the rows are not widely spaced.

### Sections and groups

<!--sample:NavRailTree-->
```kotlin
var here by remember { mutableStateOf("home") }
var routesOpen by remember { mutableStateOf(true) }

// A sidebar — a rail fixed at its widest — with a section and a group. The
// group opens in place here; in a collapsed rail it opens a menu instead.
NavRail(expanded = true) {
    item(here == "home", { here = "home" }, key = "home", icon = Tabler.Outline.Home) { +"Home" }
    section("Saved") {
        item(here == "stops", { here = "stops" }, key = "stops", icon = Tabler.Outline.Star) { +"Stops" }
        group(
            expanded = routesOpen,
            onExpandedChange = { routesOpen = it },
            key = "routes",
            icon = Tabler.Outline.Route,
            header = { +"Routes" },
        ) {
            item(here == "950", { here = "950" }, key = "950", icon = null) { +"950" }
            item(here == "998", { here = "998" }, key = "998", icon = null) { +"998" }
        }
    }
    divider()
    item(here == "alerts", { here = "alerts" }, key = "alerts", icon = Tabler.Outline.Bell) { +"Alerts" }
}
```

<!--sample:NavRailTree-->
```svelte
<script lang="ts">
	import { NavDivider, NavGroup, NavItem, NavRail, NavSection } from '@kontour-labs/ui';
	import { IconBell, IconHome, IconRoute, IconStar } from '@tabler/icons-svelte-runes';

	let routesOpen = $state(true);
</script>

<!-- A sidebar, which is a rail fixed at its widest, with a section and a group.
     The group opens in place here; in a collapsed rail it opens a menu instead. -->
<NavRail expanded>
	<NavItem label="Home" icon={IconHome} href="/" />
	<NavSection title="Saved">
		<NavItem label="Stops" icon={IconStar} href="/stops" />
		<NavGroup label="Routes" icon={IconRoute} bind:expanded={routesOpen}>
			<NavItem label="950" href="/routes/950" />
			<NavItem label="998" href="/routes/998" />
		</NavGroup>
	</NavSection>
	<NavDivider />
	<NavItem label="Alerts" icon={IconBell} href="/alerts" />
</NavRail>
```

In a wide rail, a section is a title over its destinations, and a group is a row
that opens and closes its destinations below it, indented. In a narrow rail, a
section is a hairline of the same height, so nothing below it moves, and a group is
an icon that opens a menu of its destinations beside the rail.

**The rail opens showing the page you are on.** If the list is longer than the rail
is tall, it scrolls and its rows keep their height. `revealSelected` scrolls the
selected destination into view as the rail first appears, without animating.

`header` and `footer` are columns at the rows' leading edge. Their content can [ask
how wide the rail currently
is](nav-search.md#slot-content-that-knows-how-much-room-it-has).

### Dragging the marker

**The marker can be dragged** up and down the rail, as the
[bar's](nav-bar.md#dragging-the-marker) can along the bar. It follows the finger and
snaps from destination to destination with a tick at each. By default the
destination under the finger when it lifts is chosen, once. `markerDrag` takes the
same choices as the bar's: to choose each destination as the marker reaches it, or
to turn dragging off.

In a narrow rail the marker can be dragged to a group's icon, and the group's menu
opens on the lift. In a wide rail a group is a disclosure, and the marker can be
dragged to each of its open destinations.

**A finger drags the marker only while the rail has nothing to scroll.** If the
destinations run past the rail's foot, a finger's drag scrolls them instead. The
rail checks this as each drag begins, so making the window taller or removing a
destination, so that everything fits, turns the drag on, and the reverse turns it
off. A mouse scrolls with its wheel, so it can drag the marker whether the rail
scrolls or not.

`ModalNavRail` has the drag too, and closes once a drag has chosen, not as it passes
each destination. A drag across it still moves the panel, and puts it away.

---

## Accessibility

<!--compose-->
Destinations are `Role.Tab` inside a `selectableGroup()`. The toggle is a
`Role.Button` with its own label and a `stateDescription` of expanded or collapsed.
A group in a wide rail is a disclosure, a `Role.Button` that says whether it is
open. In a narrow rail it is a button that opens a menu. A section title is a
heading.
<!--/compose-->

<!--svelte-->
In Svelte the destinations are links in a `<nav>`, and the current one says so with
`aria-current`, as a browser's screen reader expects of a site's navigation. The
rail's toggle is a button with a label of its own that says whether the rail is
expanded. A group in a wide rail is a button that says whether it is open, and in a
narrow rail one that opens a menu. A section is a group named by its title.
<!--/svelte-->

At [high contrast](../accessibility.md#what-high-actually-changes) the rail takes an
edge against the page beside it. The marker on the current destination is outlined
in the accent as well as tinted, and the hairlines that stand in for section titles
are thicker.

Under reduced motion the rail takes its new width at once, and its labels, chevrons
and section titles fade in on their own. The marker fades up on the new destination
instead of travelling to it, and does not lean toward a finger dragging it. A
group's children take their room at once and fade in, and its chevron turns without
overshooting.
