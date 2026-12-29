<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { SheetSide } from '../sheet/side-sheet.ts';
	import type { NavMarkerDrag } from './marker-drag.svelte.ts';
	import type { NavColours } from './nav-surface.svelte.ts';

	export interface ModalNavRailProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** The destinations, as a `NavRail`'s. */
		children: Snippet;
		/** Bind it, or close it from `onDismissRequest`. */
		visible?: boolean;
		/** The reader wants it gone, or has chosen. Given, it is what sets `visible`. Left out, a bound `visible` is set for you. */
		onDismissRequest?: () => void;
		/** Which edge it comes in from. */
		side?: SheetSide;
		/** In pixels, and never wider than what it is in. */
		width?: number;
		/** The rail's colours. Any left out is the theme's. */
		colours?: Partial<NavColours>;
		/** Whether it opens scrolled to the current destination. */
		revealSelected?: boolean;
		/** Whether choosing a destination closes it. Not for one to be worked from. */
		dismissOnItemClick?: boolean;
		/** Whether the marker can be dragged from one destination to another, and when that chooses. */
		markerDrag?: NavMarkerDrag;
		/** What a screen reader calls the press outside. */
		dismissLabel?: string;
		/** What a screen reader calls the rail. */
		paneTitle?: string;
		/** What is above the destinations, such as the app's name. */
		header?: Snippet;
		/** What is below them, such as an account. */
		footer?: Snippet;
	}
</script>

<script lang="ts">
	import { onDestroy } from 'svelte';
	import { contentColour } from '../foundation/surface-colours.ts';
	import ModalSideSheet from '../sheet/ModalSideSheet.svelte';
	import { enclosingTheme, useTheme } from '../theme/context.svelte.ts';
	import { styles } from '../theme/css.ts';
	import { componentDefaults } from '../theme/generated/tokens.ts';
	import { drawerExpansion, provideNavExpansion } from './nav-expansion.ts';
	import { navColourVariables } from './nav-surface.svelte.ts';
	import RailItems from './RailItems.svelte';
	import RailSlot from './RailSlot.svelte';

	const theme = useTheme();
	const defaults = { ...componentDefaults, ...enclosingTheme()?.choices.tokens.componentDefaults };
	let {
		children,
		visible = $bindable(false),
		onDismissRequest,
		side = 'start',
		width = defaults.navRailExpandedWidth,
		colours,
		revealSelected = true,
		dismissOnItemClick = true,
		markerDrag = 'selectOnRelease',
		dismissLabel = theme.strings.closeNavigation,
		paneTitle = theme.strings.navigation,
		header,
		footer,
		...rest
	}: ModalNavRailProps = $props();
	provideNavExpansion(drawerExpansion);

	const container = $derived(colours?.container ?? 'surfaceRaised');
	const dismiss = () => {
		if (onDismissRequest) onDismissRequest();
		else visible = false;
	};
	let closing: number | undefined;
	// A frame after the choice, which is when the page behind it has changed, and the slow part of that is over before anything moves.
	const chosen = () => {
		closing ??= requestAnimationFrame(() => {
			closing = undefined;
			dismiss();
		});
	};
	onDestroy(() => {
		if (closing !== undefined) cancelAnimationFrame(closing);
	});
</script>

<!--
@component
A `NavRail` over the page rather than beside it: the sidebar on a phone, behind a
menu button.

```svelte
<IconButton icon={IconMenu2} aria-label="Destinations" onclick={() => (open = true)} />

<ModalNavRail bind:visible={open}>
	<NavItem label="Home" icon={IconHome} href="/" />
	<NavItem label="Saved" icon={IconStar} href="/saved" />
</ModalNavRail>
```

Choosing a destination closes it. So do a press outside, Escape, and a drag back
to its edge.
-->
<ModalSideSheet
	{...rest}
	{visible}
	onDismissRequest={dismiss}
	{side}
	{width}
	containerColour={container}
	contentColour={contentColour(container)}
	{dismissLabel}
	{paneTitle}
>
	<nav class="rail" aria-label={paneTitle} style={styles(navColourVariables(colours))}>
		{#if header}<RailSlot children={header} />{/if}
		<RailItems {children} {markerDrag} {revealSelected} afterClick={dismissOnItemClick ? chosen : undefined} />
		{#if footer}<RailSlot children={footer} />{/if}
	</nav>
</ModalSideSheet>

<style>
	.rail {
		--k-nav-radius: var(--k-shape-capsule);
		--k-nav-corner: var(--k-corner-shape-capsule);
		--k-nav-glyph-height: var(--k-sizing-icon-large);
		--_edge: max(0px, calc((var(--k-nav-rail-collapsed-width) - var(--k-nav-inline-glyph)) / 2 - var(--k-spacing-sm)));
		display: flex;
		flex-direction: column;
		gap: var(--k-spacing-xs);
		box-sizing: border-box;
		height: 100%;
		min-height: 0;
		padding: var(--k-spacing-md) var(--_edge);
	}
</style>
