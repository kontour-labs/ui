# `NavRail`

*Also on this page: `NavRailDefaults`.*

The primary navigation on a window with room beside the content, **down the
leading edge**. Collapsed it is a column of icons; expanded it is a sidebar, with
labels, section titles and groups that open in place. They are one component at
two widths.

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

Pass `onExpandedChange` for the toggle; leave it out for a rail fixed at whatever
`expanded` says. One that is always expanded is a permanent sidebar.

**The icons do not move as the rail grows.** A destination is an icon beside its
label at every width, in a glyph box that is always the same size, so the growing
rail reveals the labels rather than rearranging around them.

**Growing is one movement, and the width drives all of it.** Over the second
half of an expansion — once a label can start to fit — the labels, the chevrons
and the section titles fade in with the width, each title over the hairline that
stood for it, which fades out as it arrives. A label is one line at every width,
ending in an ellipsis while the rail is still too narrow for it, never broken at a
word. An open group's destinations unfold, and slide into their indent, as the
rail makes room for them; collapsing, they fold up with it and are gone at the
halfway point, where the group becomes a menu. Only two things happen at a point
rather than across the width — the group becoming a disclosure, and labels
becoming the names a screen reader reads — and both at halfway. It was all at
halfway, in one frame, which is the step that was reported as the section names
"not fluid".

<!--compose-->
The width is applied in layout, so a rail growing lays out and draws every frame
and composes twice.
<!--/compose-->

**Expanded, it reads at a drawer's density.** A row is its icon and `sm` above
and below — 48dp, the touch target — rows are `xxs` apart, and a label sits `md`
from its icon. The glyph box is as wide as a collapsed rail needs, so the icons
stay put, but only an icon tall, so a sidebar is not a column of widely spaced
buttons.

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

Wide, a section is a title over its destinations and a group is a row that opens
and closes its destinations below it, indented. Narrow, a section is a hairline of the same height,
so nothing below it moves, and a group is an icon that opens a menu of its
destinations beside the rail.

**The rail opens showing the page you are on.** `revealSelected` scrolls the
selected destination into view as the rail first appears, snapped rather than
animated, for a list longer than the rail is tall — which then scrolls rather than
squashing its rows.

`header` and `footer` are columns at the rows' leading edge, and what is in them
can [ask how wide the rail currently is](nav-search.md#slot-content-that-knows-how-much-room-it-has).

### Dragging the marker

**While the rail has nothing to scroll, its marker can be dragged** up and down
it, as the [bar's](nav-bar.md#dragging-the-marker) is along the bar: it follows
the finger, snaps from destination to destination with a tick at each, and by
default the destination under the finger when it lifts is chosen, once.
`markerDrag` takes the same choices as the bar's: to choose each as the marker
reaches it, or to turn it off. Narrow, a group's
icon is somewhere to drag it, and its menu opens on the lift; wide, a group is a
disclosure, and its open destinations are each somewhere of their own.

**A rail whose destinations run past its foot scrolls instead**, as it always
did. A drag along a scroller is the one gesture it cannot share, and the rail
never takes it from one that can move. Which of the two it is is asked as each
drag begins, of the rail as it is then: a window made taller, or a destination
taken away, so that everything fits, turns the drag on, and the reverse turns it
off.

The rail's dragged marker was asked for as *"any use where the underlying
composable can't be scrolled in the given container. that includes things like
lazy lists which can normally be scrolled, but might not overflow their
container"*. `ModalNavRail` has it too, and closes once a drag has chosen rather
than as it passes each destination; a drag across it is still the panel's, and
puts it away.

---

## Accessibility

<!--compose-->
Destinations are `Role.Tab` inside a `selectableGroup()`. The toggle is a
`Role.Button` with its own label and a `stateDescription` of expanded or
collapsed. A group is a disclosure — a `Role.Button` that says whether it is open —
or, narrow, a button that opens a menu. A section title is a heading.
<!--/compose-->

<!--svelte-->
In Svelte the destinations are links in a `<nav>`, and the current one says so with
`aria-current`: that is what a browser's screen reader expects of a site's
navigation. The rail's toggle is a button with a label
of its own that says whether the rail is expanded. A group is a button that says
whether it is open or, narrow, one that opens a menu, and a section is a group
named by its title.
<!--/svelte-->

At [high contrast](../accessibility.md#what-high-actually-changes) the rail takes
an edge against the page beside it, and the marker on the current destination is
outlined in the accent as well as tinted. The hairlines that stand in for section
titles thicken with the tier.

Under reduced motion the rail takes its new width at once and its labels, chevrons
and section titles fade in on their own, and the marker fades up on the new
destination rather than travelling to it, and does not lean toward one being
pressed. A group's children take their room at
once and fade in, and its chevron turns without overshooting.
