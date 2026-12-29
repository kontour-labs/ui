<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Colour, Shape } from '../theme/css.ts';
	import type { NavMarkerDrag } from './marker-drag.svelte.ts';
	import type { NavBarItemWidth, NavBarMarker, NavBarStyle } from './nav-bar.ts';
	import type { NavColours } from './nav-surface.svelte.ts';
	import type { NavigationSuitePadding, NavigationSuiteState as State, NavigationSuiteType } from './navigation-suite.svelte.ts';

	export interface NavigationSuiteScaffoldProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** Where the app goes: `NavItem` and the rest, written once for every surface. */
		destinations: Snippet;
		/** The page. It is handed what the bar covers of it, and has `var(--k-navigation-suite-bottom)` for its style. */
		children: Snippet<[padding: NavigationSuitePadding]>;
		/** `new NavigationSuiteState()`, for an app that opens the modal rail or grows the rail itself. */
		state?: State;
		/** The one for the window's width where it is left out. */
		type?: NavigationSuiteType;
		/** Whether the bar floats clear of the window's edges or is flush with them. */
		barStyle?: NavBarStyle;
		/** The bar's corners. Its style's own where it is left out. */
		barShape?: Shape;
		/** Whether every destination in the bar is as wide as the next, or each as wide as its words. */
		barItemWidth?: NavBarItemWidth;
		/** What the mark behind the bar's current destination is round: the whole of it, or its glyph. */
		barMarker?: NavBarMarker;
		/** Whether the marker can be dragged, in the bar and in the rail. */
		markerDrag?: NavMarkerDrag;
		/** Whether a bar's destinations have their names under them. */
		showLabels?: boolean;
		/** Whether the rail has a button that grows it. */
		railExpandable?: boolean;
		/** In pixels. */
		railExpandedWidth?: number;
		/** Whether the page fades out as it goes under a floating bar. */
		barFadeUnder?: boolean;
		/** The ground behind the page and its navigation. */
		containerColour?: Colour;
		/** The colours of the bar and the rail alike. Any left out is the theme's. */
		colours?: Partial<NavColours>;
		/** After how many destinations the bar's search goes. At the end where it is left out. */
		searchIndex?: number;
		/** Above a rail's destinations. */
		header?: Snippet;
		/** Among a bar's destinations: a `NavSearch`. A rail's goes in its `header`. */
		search?: Snippet;
		/** Beside a floating bar, at the end of a docked one, and at the foot of a rail. */
		action?: Snippet;
	}
</script>

<script lang="ts">
	import { untrack } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import { useWindowSizeClass } from '../adaptive/window-size.svelte.ts';
	import Surface from '../foundation/Surface.svelte';
	import { enclosingTheme } from '../theme/context.svelte.ts';
	import { styles } from '../theme/css.ts';
	import { componentDefaults } from '../theme/generated/tokens.ts';
	import ModalNavRail from './ModalNavRail.svelte';
	import NavBarLayout from './NavBarLayout.svelte';
	import NavRail from './NavRail.svelte';
	import { markerParts } from './nav-bar.ts';
	import { NavigationSuiteState, navigationSuiteTypeFor, provideNavigationSuitePadding } from './navigation-suite.svelte.ts';

	const defaults = { ...componentDefaults, ...enclosingTheme()?.choices.tokens.componentDefaults };
	let {
		destinations,
		children,
		state: given,
		type: asked,
		barStyle = 'floating',
		barShape,
		barItemWidth = 'equal',
		barMarker = 'destination',
		markerDrag = 'selectOnRelease',
		showLabels = false,
		railExpandable = false,
		railExpandedWidth = defaults.navRailExpandedWidth,
		barFadeUnder = true,
		containerColour = 'background',
		colours,
		searchIndex,
		header,
		search,
		action,
		class: className,
		style,
		...rest
	}: NavigationSuiteScaffoldProps = $props();

	const size = useWindowSizeClass();
	const own = new NavigationSuiteState();
	const suite = $derived(given ?? own);

	const known = $derived(asked !== undefined || size.known);
	const type = $derived(asked ?? navigationSuiteTypeFor(size.current.width));
	const beside = $derived(type === 'rail' || type === 'expandedRail');

	/**
	 * Which of the two rails in the first page stays: the one that was showing,
	 * so that nothing about it changes as the window is measured. It is the rail
	 * from then on, at either width, and grows from one to the other.
	 */
	let kept = $state<'narrow' | 'wide'>();
	$effect.pre(() => {
		if (known && kept === undefined) kept = untrack(() => type) === 'expandedRail' ? 'wide' : 'narrow';
	});
	const stays = (rail: 'narrow' | 'wide') => !known || (beside && (kept ?? (type === 'expandedRail' ? 'wide' : 'narrow')) === rail);

	const grown = $derived(railExpandable && suite.railExpanded);
	const expandedIn = (rail: 'narrow' | 'wide') => (known ? type === 'expandedRail' || grown : rail === 'wide' || grown);
	const expandable = (rail: 'narrow' | 'wide') => railExpandable && (known ? type === 'rail' : rail === 'narrow');

	let bar = $state(0);
	const measured: Attachment<HTMLElement> = (element) => {
		bar = element.getBoundingClientRect().height;
		const watching = new ResizeObserver(([entry]) => (bar = entry?.borderBoxSize[0]?.blockSize ?? bar));
		watching.observe(element);
		return () => {
			watching.disconnect();
			bar = 0;
		};
	};
	const padding: NavigationSuitePadding = {
		top: 0,
		start: 0,
		end: 0,
		get bottom() {
			return known && type === 'bar' ? bar : 0;
		},
	};
	provideNavigationSuitePadding(padding);

	/**
	 * How tall the bar will be, for before it is measured: its destinations, its
	 * padding and what it keeps clear of. A bar with something taller in it says so then.
	 */
	const guess = $derived.by(() => {
		const parts = markerParts(barMarker);
		const glyph = `${parts.height ?? defaults.navCircleSize}px`;
		const name = 'var(--k-type-label-small-size) * var(--k-type-label-small-line-height)';
		const named = parts.covers ? `var(--k-sizing-icon-medium) + 14px + ${name}` : `${glyph} + var(--k-spacing-xxs) * 2 + ${name}`;
		const row = `max(var(--k-sizing-min-touch-target), ${glyph}${showLabels ? `, ${named}` : ''}${search ? ', var(--k-sizing-control-height-medium)' : ''})`;
		return barStyle === 'floating'
			? `calc(${row} + var(--k-spacing-xs) * 4 + min(env(safe-area-inset-bottom, 0px), 20px))`
			: `calc(${row} + var(--k-spacing-xs) * 2 + env(safe-area-inset-bottom, 0px))`;
	});
	/** Nothing, once it is known that there is no bar. */
	const bottom = $derived(!known ? guess : type !== 'bar' ? '0px' : bar ? `${bar}px` : guess);
</script>

{#snippet rail(which: 'narrow' | 'wide')}
	<div class="surface-of rails" data-k-still="rail" data-for={known ? undefined : which}>
		<NavRail
			expanded={expandedIn(which)}
			onExpandedChange={expandable(which) ? (expanded) => (expanded ? suite.expandRail() : suite.collapseRail()) : undefined}
			{markerDrag}
			expandedWidth={railExpandedWidth}
			{colours}
			{header}
			footer={action}
			children={destinations}
		/>
	</div>
{/snippet}

<!--
@component
An app's destinations, where its window has room for them: a bar along the bottom
of a phone, a rail beside the page on a tablet, and a sidebar on a desktop.

```svelte
<NavigationSuiteScaffold>
	{#snippet destinations()}
		<NavItem label="Home" icon={IconHome} href="/" />
		<NavItem label="Map" icon={IconMap} href="/map" />
		<NavItem label="Saved" icon={IconStar} href="/saved" />
	{/snippet}
	<main style="padding-bottom: var(--k-navigation-suite-bottom)">{@render children()}</main>
</NavigationSuiteScaffold>
```

It is right in the first paint, before any script has run. The page in it stays
as it is when the window changes and the bar becomes a rail: what was typed in
it, and where it was scrolled to.

It is as tall as its page, and at least as tall as the window, and the bar and
the rail stay in view as the window scrolls. For a page that scrolls inside
itself give it `style="height: 100dvh"`.
-->
<Surface
	{...rest as Record<string, unknown>}
	{containerColour}
	class={['k-navigation-suite', className]}
	data-region={size.isRegion ? '' : undefined}
	style={styles({ '--_bar': bottom }, style)}
>
	<div class="suite" data-region={size.isRegion ? '' : undefined} data-asks={known ? undefined : ''}>
		{#if stays('narrow')}{@render rail('narrow')}{/if}
		{#if stays('wide')}{@render rail('wide')}{/if}
		<!-- Always this one, whichever surface is beside it. -->
		<div class="page">{@render children(padding)}</div>
		{#if !known || type === 'bar'}
			<div class="surface-of foot" data-for={known ? undefined : 'bar'}>
				<div class="over" data-k-still="foot" {@attach measured}>
					<NavBarLayout
						{barStyle}
						{showLabels}
						{colours}
						shape={barShape}
						itemWidth={barItemWidth}
						marker={barMarker}
						{markerDrag}
						fadeUnder={barFadeUnder}
						{action}
						{search}
						{searchIndex}
						children={destinations}
					/>
				</div>
			</div>
		{/if}
		{#if type === 'modalRail'}
			<ModalNavRail
				visible={suite.modalVisible}
				onDismissRequest={() => suite.hideModal()}
				width={railExpandedWidth}
				{markerDrag}
				colours={colours?.container === 'surface' ? { ...colours, container: 'surfaceRaised' } : colours}
				{header}
				footer={action}
				children={destinations}
			/>
		{/if}
	</div>
</Surface>

<style>
	:global(:where(.k-navigation-suite)) {
		display: flex;
		width: 100%;
		min-height: 100dvh;
	}
	:global(:where(.k-navigation-suite[data-region])) {
		height: 100%;
		min-height: 0;
	}
	.suite {
		--k-navigation-suite-bottom: var(--_bar);
		position: relative;
		display: flex;
		flex: 1;
		min-width: 0;
	}
	.page {
		position: relative;
		/* Whatever is in it is under the bar and beside the rail, whatever its own z-index. */
		isolation: isolate;
		flex: 1;
		min-width: 0;
	}
	/* As tall as the window at the most, so that it stays in it as a long page scrolls. */
	.rails {
		position: sticky;
		z-index: 1;
		inset-block-start: 0;
		flex: none;
		max-height: 100dvh;
	}
	/* No height of its own, so that the page is under it. */
	.foot {
		position: absolute;
		z-index: 1;
		inset: 0;
		display: flex;
		flex-direction: column;
		justify-content: flex-end;
		pointer-events: none;
	}
	.over {
		position: sticky;
		inset-block-end: 0;
	}

	/* The window hasn't been measured, so they are all here, and CSS knows which. */
	.surface-of[data-for='narrow'],
	.surface-of[data-for='wide'] {
		display: none;
	}
	@media (600px <= width < 840px) {
		.suite:not([data-region]) > .surface-of[data-for='narrow'] {
			display: block;
		}
	}
	@media (width >= 840px) {
		.suite:not([data-region]) > .surface-of[data-for='wide'] {
			display: block;
		}
	}
	@media (width >= 600px) {
		.suite[data-asks]:not([data-region]) {
			--k-navigation-suite-bottom: 0px;
		}
		.suite:not([data-region]) > .surface-of[data-for='bar'] {
			display: none;
		}
	}
	@container k-window (600px <= width < 840px) {
		.suite[data-region] > .surface-of[data-for='narrow'] {
			display: block;
		}
	}
	@container k-window (width >= 840px) {
		.suite[data-region] > .surface-of[data-for='wide'] {
			display: block;
		}
	}
	@container k-window (width >= 600px) {
		.suite[data-asks][data-region] {
			--k-navigation-suite-bottom: 0px;
		}
		.suite[data-region] > .surface-of[data-for='bar'] {
			display: none;
		}
	}
</style>
