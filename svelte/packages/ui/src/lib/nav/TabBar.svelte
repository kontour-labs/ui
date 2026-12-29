<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Colour } from '../theme/css.ts';
	import type { NavMarkerDrag } from './marker-drag.svelte.ts';

	export interface TabBarProps extends Omit<HTMLAttributes<HTMLElement>, 'children' | 'role'> {
		/** The `<Tab>`s. */
		children: Snippet;
		/**
		 * Whether the tabs are pages of their own, with an `href` each. The bar is
		 * then a `<nav>`, and each tab a link in it. Otherwise it is a list of tabs,
		 * with the arrow keys to go between them, for panels in this page.
		 */
		links?: boolean;
		/** For more tabs than fit. Off, they share the width; a row that scrolls hides some past its edge. */
		scrollable?: boolean;
		/** The element a `scrollable` bar scrolls in, to bind: read or set its `scrollLeft`. */
		scroller?: HTMLElement;
		/** What is behind the tabs. Nothing where it is left out. */
		containerColour?: Colour;
		/** The colour of the pill behind the chosen tab. */
		indicatorColour?: Colour;
		/** A rule under the bar. */
		showDivider?: boolean;
		/** Whether the pill can be dragged from tab to tab, and when that chooses one. A finger scrolls instead while there is anything to scroll. */
		markerDrag?: NavMarkerDrag;
		/** Controls at the end of the bar: a menu, a filter. They aren't counted as tabs. */
		actions?: Snippet;
	}
</script>

<script lang="ts">
	import HorizontalDivider from '../foundation/HorizontalDivider.svelte';
	import SelectionIndicatorBox from '../foundation/SelectionIndicatorBox.svelte';
	import { SelectionIndicatorState } from '../foundation/selection-indicator.ts';
	import Surface from '../foundation/Surface.svelte';
	import { colourValue } from '../theme/css.ts';
	import { keepsPresses } from '../interaction/keeps-presses.ts';
	import { MarkerDrag } from './marker-drag.svelte.ts';
	import { rovingTabs } from './roving-tabs.ts';
	import StripScrollbar from './StripScrollbar.svelte';
	import { provideTabBar } from './tab-bar.ts';

	let {
		children,
		links = false,
		scrollable = false,
		scroller = $bindable(),
		containerColour = 'transparent',
		indicatorColour = 'accent.container',
		showDivider = false,
		markerDrag = 'selectOnRelease',
		actions,
		class: className,
		style,
		...rest
	}: TabBarProps = $props();

	const marker = new SelectionIndicatorState();
	const drag = new MarkerDrag({
		mode: () => markerDrag,
		indicator: marker,
		scroller: () => (scrollable ? scroller : undefined),
	});
	provideTabBar({
		get fixed() {
			return !scrollable;
		},
		get links() {
			return links;
		},
		drag,
	});
</script>

<!--
@component
Switches between views of the same thing.

```svelte
<TabBar aria-label="Perth Station">
	<Tab key="departures" selected={view === 'departures'} onclick={() => (view = 'departures')} aria-controls="view">Departures</Tab>
	<Tab key="map" selected={view === 'map'} onclick={() => (view = 'map')} aria-controls="view">Route map</Tab>
</TabBar>
<div id="view" role="tabpanel" aria-label={view} tabindex="0">…</div>
```

A tab says which panel it shows with `aria-controls`, the `id` of an element with
`role="tabpanel"`. The panel is named by its own `aria-label`, or by the tab's
`id` in `aria-labelledby`.

Where each tab is a page of its own, give the bar `links` and each tab an
`href`. Which one is chosen is then worked out from the page that is open:

```svelte
<TabBar links aria-label="Route 950">
	<Tab href="/routes/950">Timetable</Tab>
	<Tab href="/routes/950/map">Map</Tab>
</TabBar>
```

It is for one screen, and not for the app's own destinations. To choose a value
and not a view, use a `SegmentedControl`.
-->
<Surface class={['tab-bar', className]} {style} {containerColour} data-scrollable={scrollable ? '' : undefined} {@attach keepsPresses}>
	<div class="line">
		<div class="room">
			<div class="scroller" bind:this={scroller}>
				<SelectionIndicatorBox state={marker} sizing={{ inset: 4 }}>
					{#snippet indicator()}<div class="pill" style:background-color={colourValue(indicatorColour)}></div>{/snippet}
					{#if links}
						<nav {...rest} class="row" {@attach drag.row}>{@render children()}</nav>
					{:else}
						<div {...rest} class="row" role="tablist" {@attach drag.row} {@attach rovingTabs}>{@render children()}</div>
					{/if}
				</SelectionIndicatorBox>
			</div>
			{#if scrollable}<StripScrollbar {scroller} edge="bottom" />{/if}
		</div>
		{#if actions}<div class="actions">{@render actions()}</div>{/if}
	</div>
	{#if showDivider}<HorizontalDivider />{/if}
</Surface>

<style>
	:global(:where(.tab-bar)) {
		width: 100%;
	}
	:global(:where(.tab-bar[data-scrollable])) {
		width: fit-content;
		max-width: 100%;
	}

	.line {
		display: flex;
		align-items: center;
	}
	.room {
		position: relative;
		flex: 1;
		min-width: 0;
	}
	:global(.tab-bar[data-scrollable]) .room {
		flex: 0 1 auto;
	}
	:global(.tab-bar[data-scrollable]) .scroller {
		overflow: auto hidden;
		overscroll-behavior-x: contain;
		scrollbar-width: none;
	}

	.row {
		display: flex;
		align-items: stretch;
		min-height: var(--k-tab-bar-height);
	}
	:global(.tab-bar[data-scrollable]) .row {
		width: max-content;
		min-width: 100%;
	}

	/* The tab's own corner less the ring between the two, so that the curves are parallel. */
	.pill {
		box-sizing: border-box;
		border: calc(var(--k-high-contrast) * var(--k-sizing-border-width)) solid var(--k-colour-accent-solid);
		border-radius: max(0px, var(--k-shape-control) - var(--k-spacing-xxs));
		corner-shape: var(--k-corner-shape-capsule);
	}

	.actions {
		display: flex;
		flex: none;
		align-items: center;
		gap: var(--k-spacing-xxs);
		min-height: var(--k-tab-bar-height);
		padding-inline-end: var(--k-spacing-xs);
		/* The bar is as tall as a finger, and keeps the room for one itself. */
		--k-target-room: 0;
	}
</style>
