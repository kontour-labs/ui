<!-- NavBar, and the search that a NavigationSuiteScaffold puts among its destinations by counting. -->
<script lang="ts">
	import { untrack, type Snippet } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import { useWindowSizeClass } from '../adaptive/window-size.svelte.ts';
	import SelectionIndicatorBox from '../foundation/SelectionIndicatorBox.svelte';
	import Surface from '../foundation/Surface.svelte';
	import { SelectionIndicatorState, type IndicatorSizing } from '../foundation/selection-indicator.ts';
	import { toastClearance } from '../overlay/toast-clearance.ts';
	import { enclosingTheme, useTheme } from '../theme/context.svelte.ts';
	import { cornerValue, lengthValue, radiusValue, styles } from '../theme/css.ts';
	import { componentDefaults } from '../theme/generated/tokens.ts';
	import { keepsPresses } from '../interaction/keeps-presses.ts';
	import { MarkerDrag } from './marker-drag.svelte.ts';
	import { arranged, markerParts } from './nav-bar.ts';
	import { barExpansion, provideNavExpansion } from './nav-expansion.ts';
	import { BarOrder, navColourVariables, NavKeys, provideNavSurface } from './nav-surface.svelte.ts';
	import type { NavBarProps } from './NavBar.svelte';

	type Settled = 'barStyle' | 'showLabels' | 'itemWidth' | 'marker' | 'markerDrag' | 'fadeUnder';
	/** What has a default has been given one by whoever draws this. */
	interface Props extends Omit<NavBarProps, Settled>, Required<Pick<NavBarProps, Settled>> {
		search?: Snippet;
		/** After how many destinations it goes. At the end where it is left out, or is past them all. */
		searchIndex?: number;
	}
	const theme = useTheme();
	const defaults = { ...componentDefaults, ...enclosingTheme()?.choices.tokens.componentDefaults };
	let {
		children,
		barStyle,
		showLabels,
		colours,
		arrangement,
		shape,
		itemWidth,
		marker,
		markerDrag,
		fadeUnder,
		action,
		search,
		searchIndex,
		class: className,
		style,
		...rest
	}: Props = $props();

	const size = useWindowSizeClass();
	const clearance = toastClearance();
	const marked = new SelectionIndicatorState();
	const drag = new MarkerDrag({ mode: () => markerDrag, indicator: marked });
	const order = new BarOrder();

	const floating = $derived(barStyle === 'floating');
	const parts = $derived(markerParts(marker));
	const circle = $derived({ width: parts.width ?? defaults.navCircleSize, height: parts.height ?? defaults.navCircleSize });
	const round = $derived(parts.shape ?? (parts.covers ? (floating && shape === undefined ? 'pill' : 'medium') : circle.width === circle.height ? 'pill' : 'capsule'));
	const sizing = $derived<IndicatorSizing>(
		parts.covers ? { inset: parts.inset } : { ...circle, verticalBias: showLabels ? 0 : 0.5 },
	);
	const along = $derived(arrangement === undefined ? undefined : arranged(arrangement));
	/** Whether the search is at the end, which is where it is unless a destination has it. */
	const searchLast = $derived(searchIndex === undefined || searchIndex > order.count || order.count === 0);

	provideNavSurface({
		kind: 'bar',
		keys: new NavKeys(),
		drag,
		order,
		get labels() {
			return showLabels;
		},
		get covers() {
			return parts.covers;
		},
		get search() {
			return search && searching;
		},
		get searchIndex() {
			return searchIndex;
		},
	});

	/** As wide as the widest of them, where they are the same and there is something else to share the room with. */
	let widest = $state<number>();
	const lays: Attachment<HTMLElement> = (row) => {
		const cells = () => [...row.querySelectorAll<HTMLElement>('[data-k-nav-cell]')];
		const sizes = new ResizeObserver(() => measure());
		const measure = () => {
			if (!untrack(() => showLabels && itemWidth === 'equal') || !row.querySelector('[data-k-nav-slot="shares"]')) {
				widest = undefined;
				return;
			}
			const all = cells().map((cell) => {
				const { minWidth, maxWidth, width } = cell.style;
				Object.assign(cell.style, { minWidth: '0', maxWidth: 'none', width: 'max-content' });
				const own = Math.ceil(cell.offsetWidth);
				Object.assign(cell.style, { minWidth, maxWidth, width });
				return own;
			});
			const most = Math.max(0, ...all);
			if (most !== widest) widest = most;
		};
		const look = () => {
			order.recount(row);
			sizes.disconnect();
			for (const cell of cells()) sizes.observe(cell);
			measure();
		};
		untrack(look);
		const watching = new MutationObserver(look);
		watching.observe(row, { childList: true });
		return () => {
			watching.disconnect();
			sizes.disconnect();
		};
	};
	provideNavExpansion(barExpansion);
</script>

{#snippet searching()}
	<div class="search" data-k-nav-slot="shares">{@render search?.()}</div>
{/snippet}

{#snippet destinations()}
	<SelectionIndicatorBox state={marked} {sizing} class="k-nav-marked">
		{#snippet indicator()}<div class="marker"></div>{/snippet}
		<div class="row" {@attach drag.row} {@attach lays}>
			{@render children()}
			{#if search && searchLast}{@render searching()}{/if}
			{#if action && !floating}<div class="inline" data-k-nav-slot="fixed">{@render action()}</div>{/if}
		</div>
	</SelectionIndicatorBox>
{/snippet}

<nav
	aria-label={theme.strings.navigation}
	{...rest}
	class={['bar', className]}
	data-style={barStyle}
	data-spans={size.known ? size.current.width === 'compact' : undefined}
	data-region={size.isRegion ? '' : undefined}
	data-equal={itemWidth === 'equal' ? '' : undefined}
	data-arranged={along ? '' : undefined}
	data-labels={showLabels ? '' : undefined}
	data-fades={floating && fadeUnder ? '' : undefined}
	style={styles(
		{
			...navColourVariables(colours),
			'--k-nav-glyph-width': `${circle.width}px`,
			'--k-nav-glyph-height': `${circle.height}px`,
			'--k-nav-radius': radiusValue(round),
			'--k-nav-corner': cornerValue(round),
			'--k-nav-marker-inset': `${parts.inset}px`,
			'--_given-justify': along?.justify,
			'--_given-gap': lengthValue(along?.gap),
			'--_cell': widest === undefined ? undefined : `${widest}px`,
		},
		style,
	)}
	{@attach keepsPresses}
>
	<div class="capsule" {@attach clearance}>
		<Surface shape={shape ?? (floating ? 'pill' : 0)} containerColour={colours?.container ?? 'surface'} shadow={floating ? 'high' : 'low'} style="height: 100%">
			<div class="ends">{@render destinations()}</div>
			<div class="edge"></div>
		</Surface>
	</div>
	{#if action && floating}<div class="action">{@render action()}</div>{/if}
</nav>

<style>
	:where(.bar) {
		position: relative;
		/* What fades the page is under the bar, and over nothing but the page. */
		isolation: isolate;
		box-sizing: border-box;
		width: 100%;
	}

	/*
	 * On a phone it fills the width, and on anything wider it is only as wide as
	 * what is in it. A window that hasn't been measured is asked about by CSS.
	 */
	.bar {
		--_grow: 1;
		--_justify: space-evenly;
		--_gap: 0px;
		--_ends: max(0px, calc((var(--k-sizing-min-touch-target) - var(--k-nav-glyph-width)) / 2));
		--_shares: 1 1 0px;
		--_share-width: auto;
	}
	.bar[data-spans='false'] {
		--_grow: 0;
		--_justify: center;
		--_gap: var(--k-nav-bar-item-gap);
		--_ends: calc(var(--k-nav-bar-item-gap) + max(0px, calc((var(--k-sizing-min-touch-target) - var(--k-nav-glyph-width)) / 2)));
		--_shares: 0 1 320px;
		/* The width as well, because it is that and not the basis that a bar as wide as its contents goes by. */
		--_share-width: 320px;
	}
	@media (width >= 600px) {
		.bar:not([data-spans], [data-region]) {
			--_grow: 0;
			--_justify: center;
			--_gap: var(--k-nav-bar-item-gap);
			--_ends: calc(var(--k-nav-bar-item-gap) + max(0px, calc((var(--k-sizing-min-touch-target) - var(--k-nav-glyph-width)) / 2)));
			--_shares: 0 1 320px;
			/* The width as well, because it is that and not the basis that a bar as wide as its contents goes by. */
			--_share-width: 320px;
		}
	}
	@container k-window (width >= 600px) {
		.bar[data-region]:not([data-spans]) {
			--_grow: 0;
			--_justify: center;
			--_gap: var(--k-nav-bar-item-gap);
			--_ends: calc(var(--k-nav-bar-item-gap) + max(0px, calc((var(--k-sizing-min-touch-target) - var(--k-nav-glyph-width)) / 2)));
			--_shares: 0 1 320px;
			/* The width as well, because it is that and not the basis that a bar as wide as its contents goes by. */
			--_share-width: 320px;
		}
	}
	.bar[data-arranged] {
		--_justify: var(--_given-justify);
		--_gap: var(--_given-gap);
		--_ends: var(--k-spacing-sm);
	}
	/* Cells as wide as each other touch, and the first is as far from the bar's end as from its top. */
	.bar[data-equal] {
		--_justify: center;
		--_gap: 0px;
		--_ends: var(--k-spacing-xs);
	}

	.bar[data-style='floating'] {
		/* Clear of a home indicator, which is at the foot of the strip the phone keeps for it, and not of all of the strip. */
		--_foot: min(env(safe-area-inset-bottom, 0px), 20px);
		display: flex;
		align-items: center;
		justify-content: center;
		gap: var(--k-spacing-sm);
		padding: var(--k-spacing-xs) calc(var(--k-spacing-md) + env(safe-area-inset-right, 0px)) calc(var(--k-spacing-xs) + var(--_foot)) calc(var(--k-spacing-md) + env(safe-area-inset-left, 0px));
		/* Beside the bar the page is still there to be pressed. */
		pointer-events: none;
	}
	.capsule {
		position: relative;
		isolation: isolate;
		min-width: 0;
		pointer-events: auto;
	}
	.bar[data-style='floating'] > .capsule {
		flex: var(--_grow) 1 auto;
	}
	.action {
		flex: none;
		pointer-events: auto;
	}

	/* The page, going out under it: all gone from the bar's middle down, and none of it by a little way above. */
	.bar[data-fades]::before,
	.bar[data-fades]::after {
		--_ground: var(--k-ground, var(--k-colour-background));
		content: '';
		position: absolute;
		z-index: -1;
		inset-inline: 0;
		opacity: calc(1 - var(--k-high-contrast));
	}
	.bar[data-fades]::before {
		top: -16px;
		bottom: calc(50% + var(--_foot) / 2);
		background: linear-gradient(
			to top,
			var(--_ground),
			color-mix(in srgb, var(--_ground) 84%, transparent) 25%,
			color-mix(in srgb, var(--_ground) 50%, transparent) 50%,
			color-mix(in srgb, var(--_ground) 16%, transparent) 75%,
			transparent
		);
	}
	.bar[data-fades]::after {
		/* A hair over the other, or a line of the page shows between them. */
		top: calc(50% - var(--_foot) / 2 - 0.5px);
		bottom: 0;
		background: var(--_ground);
	}

	/* A line round it at high contrast, and round one that doesn't fade the page a fainter one, to tell it from what goes under it. */
	.edge {
		--_rim: transparent;
		position: absolute;
		inset: 0;
		border: var(--k-sizing-border-width) solid color-mix(in srgb, var(--k-colour-outline) calc(var(--k-high-contrast) * 100%), var(--_rim));
		border-radius: inherit;
		corner-shape: inherit;
		pointer-events: none;
	}
	.bar[data-style='floating']:not([data-fades]) .edge {
		--_rim: color-mix(in srgb, currentColor 22%, transparent);
	}
	/* Without the line its shadow is half as deep again. */
	.bar[data-fades] .edge::before {
		content: '';
		position: absolute;
		z-index: -1;
		inset: calc(var(--k-sizing-border-width) * -1);
		border-radius: inherit;
		corner-shape: inherit;
		box-shadow: var(--k-elevation-high);
		opacity: calc(0.5 * (1 - var(--k-high-contrast)));
	}

	.ends {
		box-sizing: border-box;
		padding: var(--k-spacing-xs) var(--_ends);
	}
	.bar[data-style='docked'] .ends {
		padding: var(--k-spacing-xs) calc(var(--k-spacing-md) + env(safe-area-inset-right, 0px)) calc(var(--k-spacing-xs) + env(safe-area-inset-bottom, 0px)) calc(var(--k-spacing-md) + env(safe-area-inset-left, 0px));
	}

	.marker {
		box-sizing: border-box;
		border-radius: var(--k-nav-radius);
		corner-shape: var(--k-nav-corner);
		background-color: var(--k-nav-indicator);
		border: calc(var(--k-high-contrast) * var(--k-sizing-border-width)) solid var(--k-colour-accent-solid);
	}
	.row {
		display: flex;
		align-items: center;
		justify-content: var(--_justify);
		gap: var(--_gap);
	}
	/* The destinations are whoever wrote them's, so they are found by what they say they are. */
	.row > :global([data-k-nav-cell]) {
		flex: none;
	}
	.bar[data-equal] .row > :global([data-k-nav-cell]) {
		flex: 0 1 168px;
		width: 168px;
		min-width: 0;
	}
	/* With something else to share the room with, they are as wide as the widest needs, or each a little narrower where that doesn't fit. */
	.bar[data-equal] .row:has(> :global([data-k-nav-slot='shares'])) > :global([data-k-nav-cell]) {
		flex: 0 1 auto;
		width: var(--_cell, max-content);
	}
	/* And stand off it, which between themselves they don't. */
	.bar[data-equal] .row > :global([data-k-nav-slot]):not(:global(:first-child)) {
		margin-inline-start: var(--k-nav-bar-item-gap);
	}
	.bar[data-equal] .row > :global([data-k-nav-slot]) + :global([data-k-nav-cell]),
	.bar[data-equal] .row > :global([data-k-nav-slot]) + :global([data-k-nav-probe]) + :global([data-k-nav-cell]) {
		margin-inline-start: var(--k-nav-bar-item-gap);
	}
	.row > :global([data-k-nav-slot]) {
		display: flex;
		align-items: center;
		flex: none;
	}
	.row > :global([data-k-nav-slot='fixed']) {
		height: var(--k-nav-glyph-height);
	}
	.row > .inline {
		height: auto !important;
		min-height: var(--k-nav-glyph-height);
	}
	/* With names under them the glyphs are above the middle, and what is beside them is level with the glyphs. */
	.bar[data-labels] .row > :global([data-k-nav-slot='fixed']) {
		align-self: flex-start;
	}
	.row > :global([data-k-nav-slot='shares']) {
		flex: var(--_shares);
		width: var(--_share-width);
		flex-grow: calc(var(--_grow) * var(--k-nav-weight, 1));
		min-width: 0;
		max-width: 320px;
	}
	.row > :global([data-k-nav-slot='shares'] > *) {
		flex: 1;
		min-width: 0;
	}
</style>
