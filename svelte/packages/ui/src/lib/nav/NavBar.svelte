<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Shape } from '../theme/css.ts';
	import type { NavMarkerDrag } from './marker-drag.svelte.ts';
	import type { NavBarArrangement, NavBarItemWidth, NavBarMarker, NavBarStyle } from './nav-bar.ts';
	import type { NavColours } from './nav-surface.svelte.ts';

	export interface NavBarProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** The destinations: `NavItem`, `NavGroup` and `NavMore`, and a `NavSlot` for anything else. */
		children: Snippet;
		/** Whether it floats clear of the window's edges or is flush with them. */
		barStyle?: NavBarStyle;
		/** Whether each has its name under it. */
		showLabels?: boolean;
		/** The bar's colours. Any left out is the theme's. */
		colours?: Partial<NavColours>;
		/** How the destinations share the width. Spread out on a phone and gathered in the middle of anything wider, where it is left out. */
		arrangement?: NavBarArrangement;
		/** The bar's own. A pill where it floats and square where it is docked, unless you say. */
		shape?: Shape;
		/** Whether every destination is as wide as the next, or each as wide as its words. */
		itemWidth?: NavBarItemWidth;
		/** What the mark behind the current destination is round: the whole of it, or its glyph. */
		marker?: NavBarMarker;
		/** Whether the marker can be dragged from one destination to another. */
		markerDrag?: NavMarkerDrag;
		/** Whether the page fades out under a floating bar. Not over a map or a picture, which would lose its foot. */
		fadeUnder?: boolean;
		/** Beside a floating bar, or at the end of a docked one: a `FloatingActionButton`. */
		action?: Snippet;
	}
</script>

<script lang="ts">
	import NavBarLayout from './NavBarLayout.svelte';

	let {
		barStyle = 'floating',
		showLabels = false,
		itemWidth = 'equal',
		marker = 'destination',
		markerDrag = 'selectOnRelease',
		fadeUnder = true,
		...rest
	}: NavBarProps = $props();
</script>

<!--
@component
Where an app's destinations are on a phone: along the bottom, under a thumb.

```svelte
<NavBar>
	<NavItem label="Home" icon={IconHome} href="/" />
	<NavItem label="Map" icon={IconMap} href="/map" />
	<NavItem label="Saved" icon={IconStar} href="/saved" />
</NavBar>
```

It takes its place in the page, so pin it to the foot of the window yourself, or
let `NavigationSuiteScaffold` do it, which also gives a wide window a rail in
its place. It is a `<nav>`, and is called "Navigation" unless it has an
`aria-label`.
-->
<NavBarLayout {...rest} {barStyle} {showLabels} {itemWidth} {marker} {markerDrag} {fadeUnder} />
