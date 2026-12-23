# `ModalNavRail`

A [`NavRail`](nav-rail.md) over the content instead of beside it: the sidebar on a
phone, behind a menu button. It is always at its widest, so its groups open in
place.

<!--sample:ModalNavRailBasics-->
```kotlin
var open by remember { mutableStateOf(false) }
var here by remember { mutableStateOf("home") }

IconButton(icon = Tabler.Outline.Home, contentDescription = "Destinations", onClick = { open = true })

// Over the screen rather than beside it. Choosing a destination closes it, a
// frame after the page has changed behind it.
ModalNavRail(visible = open, onDismissRequest = { open = false }) {
    item(here == "home", { here = "home" }, key = "home", icon = Tabler.Outline.Home) { +"Home" }
    item(here == "saved", { here = "saved" }, key = "saved", icon = Tabler.Outline.Star) { +"Saved" }
    item(here == "alerts", { here = "alerts" }, key = "alerts", icon = Tabler.Outline.Bell) { +"Alerts" }
}
```

<!--sample:ModalNavRailBasics-->
```svelte
<script lang="ts">
	import { IconButton, ModalNavRail, NavItem } from '@kontour-labs/ui';
	import { IconBell, IconHome, IconMenu2, IconStar } from '@tabler/icons-svelte-runes';

	let open = $state(false);
</script>

<IconButton icon={IconMenu2} aria-label="Destinations" onclick={() => (open = true)} />

<!-- Over the page rather than beside it. Choosing a destination closes it. -->
<ModalNavRail bind:visible={open}>
	<NavItem label="Home" icon={IconHome} href="/" />
	<NavItem label="Saved" icon={IconStar} href="/saved" />
	<NavItem label="Alerts" icon={IconBell} href="/alerts" />
</ModalNavRail>
```

It renders through [`ModalSideSheet`](modal-side-sheet.md), from the leading edge by
default. So it stacks with dialogs, dims the page, closes on back or Escape, and can
be dragged closed towards its edge.

**Choosing a destination closes it, a frame later.** `dismissOnItemClick` lets the
destination act first, while the rail is open and still, and closes the rail on the
next frame. A destination's first frame is its most expensive (64ms, measured on
Compose's catalog), and this order puts it where nothing is moving. If that frame
came during the rail's exit, the rail would seem to snap shut. If the choice waited
until the rail had gone, the page would seem to change late.

Turn `dismissOnItemClick` off for a rail that should stay open while the reader
works.

---

## Accessibility

It has a `paneTitle` (the theme's "Navigation" by default), so a screen reader says
what just appeared. The scrim carries a labelled dismiss action.

<!--compose-->
Destinations are `Role.Tab` in a `selectableGroup()`. A group is a disclosure that
says whether it is open.
<!--/compose-->

<!--svelte-->
In Svelte the destinations are links in a `<nav>`, and a group is a button that says
whether it is open.
<!--/svelte-->

At high contrast the panel gains the edge that both sheets take at this tier. The
marker behind the current destination keeps an accent edge round its tint, and
dividers and the focus ring are drawn thicker.

Under reduced motion the rail fades in where it rests instead of sliding from its
edge, and the page behind it dims without receding. The marker goes to a new
destination at once and fades up there. A group's chevron turns without its
overshoot, and its destinations take their room at once and fade in. A drag towards
the rail's edge still moves the panel with the finger, and the panel slides the rest
of the way closed, or back.
