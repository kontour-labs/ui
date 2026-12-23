# `NavigationSuiteScaffold`

*Also on this page: `NavigationSuiteType`, `NavigationSuiteState`, `navigationSuiteTypeFor`.*

Picks the navigation surface from the window size and places it. A screen writes its
destinations once, as a [`NavScope`](nav-scope.md), and never arranges them.

<!--sample:NavigationSuiteScaffoldBasics-->
```kotlin
var here by remember { mutableStateOf("home") }
val suite = rememberNavigationSuiteState()

// A bar on a phone, a rail on a tablet, a sidebar on a desktop — chosen from
// the window size class, so the screen below says nothing about which.
NavigationSuiteScaffold(
    destinations = {
        item(here == "home", { here = "home" }, key = "home", icon = Tabler.Outline.Home) { +"Home" }
        item(here == "saved", { here = "saved" }, key = "saved", icon = Tabler.Outline.Star) { +"Saved" }
        item(
            selected = here == "alerts",
            onClick = { here = "alerts" },
            key = "alerts",
            icon = Tabler.Outline.Bell,
            badge = { Badge(count = 3) },
        ) {
            +"Alerts"
        }
    },
    state = suite,
    railExpandable = true,
) { contentPadding ->
    Screen()
}
```

<!--sample:NavigationSuiteScaffoldBasics-->
```svelte
<script lang="ts">
	import { Badge, NavigationSuiteScaffold, NavItem } from '@kontour-labs/ui';
	import { IconBell, IconHome, IconStar } from '@tabler/icons-svelte-runes';
	import type { Snippet } from 'svelte';

	let { children }: { children: Snippet } = $props();
</script>

<!-- A bar on a phone, a rail on a tablet, a sidebar on a desktop, chosen from
     the window's width, so the page in it says nothing about which. -->
<NavigationSuiteScaffold railExpandable>
	{#snippet destinations()}
		<NavItem label="Home" icon={IconHome} href="/" />
		<NavItem label="Saved" icon={IconStar} href="/saved" />
		<NavItem label="Alerts" icon={IconBell} href="/alerts">
			{#snippet badge()}<Badge count={3} />{/snippet}
		</NavItem>
	{/snippet}

	<main data-k-page style="padding-bottom: var(--k-navigation-suite-bottom)">
		{@render children()}
	</main>
</NavigationSuiteScaffold>
```

| Window | Surface | Placement |
|---|---|---|
| Compact (< 600dp) | `NavBar` | **Bottom of the screen**, over the content |
| Medium (< 840dp) | `NavRail`, collapsed | **Leading edge**, beside the content; `railExpandable` gives it a toggle |
| Expanded and up | `NavRail`, expanded | **Leading edge**, labels always shown |

**Where the destinations go.** On a phone they are at the bottom, where a thumb
reaches. On a wide window they move to the leading edge, because height is what a
wide window has least of and a bar would use it up. A [`TopBar`](top-bar.md) is for
a title and its actions, never for destinations.

**The bar overlays the content.** The scaffold gives your content the padding to
inset by. A rail sits beside the content and gives it no padding.

<!--compose-->
Anything inside the content, such as a page that a navigation host shows, gets the
padding from `navigationSuitePadding()`. With Navigation 3,
[`rememberNavigationSuiteSceneStrategy`](../navigation3.md#pages-inside-the-nav-bar-and-pages-over-it)
puts the scaffold round one back stack, and can show pages over it as well.

The bar is measured before the content is laid out. The padding is therefore the
bar's real height from the first frame, with its margins, labels, type size and the
inset under it, and the content does not jump.
<!--/compose-->

<!--svelte-->
In Svelte the padding is `var(--k-navigation-suite-bottom)`, which is right from the
first paint, before any script has run. `navigationSuitePadding()` has it in pixels,
once the bar is measured. Put the scaffold in a `+layout.svelte`, so that the
destinations stay where they are as the page changes.
<!--/svelte-->

**The content is kept when the surface changes.** Turning a phone on its side,
opening a foldable or dragging a window past 600dp swaps the bar for a rail. The
screen inside keeps its scroll position and what was typed in it. Only the
navigation is rebuilt.

### The modal rail

<!--sample:NavigationSuiteModalRail-->
```kotlin
var here by remember { mutableStateOf("home") }
val suite = rememberNavigationSuiteState()

// No navigation on screen until the app asks for it: a top bar's menu
// button calls `suite.showModal()`.
NavigationSuiteScaffold(
    destinations = {
        item(here == "home", { here = "home" }, key = "home", icon = Tabler.Outline.Home) { +"Home" }
        item(here == "saved", { here = "saved" }, key = "saved", icon = Tabler.Outline.Star) { +"Saved" }
    },
    state = suite,
    type = NavigationSuiteType.ModalRail,
) {
    IconButton(icon = Tabler.Outline.Home, contentDescription = "Destinations", onClick = suite::showModal)
}
```

<!--sample:NavigationSuiteModalRail-->
```svelte
<script lang="ts">
	import { IconButton, NavigationSuiteScaffold, NavigationSuiteState, NavItem } from '@kontour-labs/ui';
	import { IconHome, IconMenu2, IconStar } from '@tabler/icons-svelte-runes';

	const suite = new NavigationSuiteState();
</script>

<!-- No navigation on screen until the app asks for it: a top bar's menu
     button calls `suite.showModal()`. -->
<NavigationSuiteScaffold state={suite} type="modalRail">
	{#snippet destinations()}
		<NavItem label="Home" icon={IconHome} href="/" />
		<NavItem label="Saved" icon={IconStar} href="/saved" />
	{/snippet}

	<IconButton icon={IconMenu2} aria-label="Destinations" onclick={() => suite.showModal()} />
</NavigationSuiteScaffold>
```

The modal rail is never chosen automatically. Use it for a phone whose destinations
are too many or too nested for a bar. No navigation is on screen until a menu button
calls the state's `showModal()`. `NavigationSuiteState` also holds whether the rail
is expanded, so that persists while the window stays a rail.

These parameters are passed on to the surfaces:

- `markerDrag` sets how the marker is dragged in both the bar and the rail: see
  [dragging the marker](nav-bar.md#dragging-the-marker). There is one setting because
  choosing while dragging depends on how cheap the app's pages are to show, and the
  pages are the same on either surface.
- `barStyle` goes to the bar.
- `search` goes in the bar, after `searchIndex` destinations. With no number, or a
  number at or past the count, it goes at the end.
- `action` goes beside a floating bar, after everything in a docked one, and at the
  foot of a rail: see [`NavBar`](nav-bar.md#a-floating-action-beside-it).
- `header` goes above a rail's destinations.

---

## Accessibility

The surface changes with the window but the destinations do not, so a phone, a
tablet and a desktop announce the same thing.

<!--compose-->
Each surface groups its destinations, so a screen reader announces "2 of 4". A
search and an action are outside that count.
<!--/compose-->

<!--svelte-->
In Svelte the destinations are links in a `<nav>`, and the current one says so with
`aria-current`, as a browser's screen reader expects of a site's navigation.
<!--/svelte-->

At [high contrast](../accessibility.md#what-high-actually-changes) the bar, the rail
and the modal rail each take an edge in the scheme's `outline`. The current
destination's indicator takes an accent outline round its tint, as on
[`NavBar`](nav-bar.md) and [`NavRail`](nav-rail.md).

Under [reduced motion](../tokens.md#motion) the indicator fades up on the chosen
destination instead of travelling to it. A rail growing into a sidebar takes its
width at once, and the modal rail fades in where it rests instead of sliding in from
the edge.
