<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Slot } from '../foundation/slot.ts';
	import type { IconSource } from '../icons/icon-data.ts';
	import type { Colour, Length } from '../theme/css.ts';
	import type { TopBarCollapseState } from './top-bar-collapse.svelte.ts';

	/**
	 * How much room a top bar takes, and where its title is.
	 *
	 * - `small`: one line, with the title first.
	 * - `centred`: one line, with the title in the middle of the bar. A title too
	 *   long for that is as it is in `small`.
	 * - `large`: the controls, and under them a large title that shrinks onto their
	 *   line as the page scrolls.
	 * - `hero`: a `large` one with a picture behind it, up to the top of the screen.
	 */
	export type TopBarStyle = 'small' | 'centred' | 'large' | 'hero';

	export interface TopBarProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** The title. A heading. */
		label: Slot;
		/** A second line, under the title. */
		supporting?: Slot;
		/** How tall it is and where its title sits. */
		barStyle?: TopBarStyle;
		/** What level of heading the title is: 1 for a page's, and 2 in a sheet, whose page has one already. */
		headingLevel?: 1 | 2 | 3 | 4 | 5 | 6;
		/** Shows a back button first. */
		onBack?: () => void;
		/** Where back goes, which makes it a link. With an `onBack` as well, that runs when it is pressed. */
		backHref?: string;
		/** What a screen reader calls the back button. "Back" where it is left out. */
		backLabel?: string;
		/** The back button's glyph. The theme's, which points the way the reader reads, where it is left out. */
		backIcon?: IconSource;
		/** Something else to lead with, in the back button's place. */
		navigation?: Snippet;
		/** Controls at the end. */
		actions?: Snippet;
		/** What is behind a `hero` bar: an `<img alt="">`, or a `HeroImages`. Decoration, which a screen reader isn't told of. */
		image?: Snippet;
		/** What it is on, where it is left out. */
		containerColour?: Colour;
		/** The colour of its title and its buttons. That of what it is in, where it is left out. */
		contentColour?: Colour;
		/** A line along its foot. */
		showDivider?: boolean;
		/** Thins its ground out over what goes under it, instead of ending in an edge. Not in high contrast. */
		fadeUnder?: boolean;
		/** The least a `large` or a `hero` bar is tall open, with what the system keeps above it. */
		expandedHeight?: Length;
		/** How far it has collapsed, from 0 to 1, for a page that works it out itself. */
		collapseProgress?: number;
		/** Collapses a `large` or a `hero` bar as the page scrolls. */
		collapseState?: TopBarCollapseState;
	}
</script>

<script lang="ts">
	import { getContext } from 'svelte';
	import CentredBar from '../foundation/CentredBar.svelte';
	import HorizontalDivider from '../foundation/HorizontalDivider.svelte';
	import SlotContent from '../foundation/SlotContent.svelte';
	import { enclosingScroller, holdStyle } from '../foundation/scroller.ts';
	import { sheetSurroundings } from '../sheet/sheet-state.svelte.ts';
	import { useTheme } from '../theme/context.svelte.ts';
	import { colourValue, lengthValue, styles } from '../theme/css.ts';
	import { keepsPresses } from '../interaction/keeps-presses.ts';
	import { easedFade } from './bar-fade.ts';
	import BarNavigation from './BarNavigation.svelte';
	import { barsKey, type PinnedBars } from './pinned-bars.ts';
	import { HeroImageHost } from './hero-images.svelte.ts';
	import HeroDots from './HeroDots.svelte';
	import HeroPicture from './HeroPicture.svelte';
	import { innerCollapse } from './top-bar-collapse.svelte.ts';

	const theme = useTheme();
	const usualLevel = sheetSurroundings() ? 2 : 1;

	let {
		label,
		supporting,
		barStyle = 'small',
		headingLevel = usualLevel,
		onBack,
		backHref,
		backLabel = theme.strings.back,
		backIcon,
		navigation,
		actions,
		image,
		containerColour,
		contentColour,
		showDivider = false,
		fadeUnder = false,
		expandedHeight,
		collapseProgress = 0,
		collapseState,
		class: className,
		style,
		...rest
	}: TopBarProps = $props();

	const tall = $derived(barStyle === 'large' || barStyle === 'hero');
	const hero = $derived(barStyle === 'hero');
	const pictured = $derived(hero && image !== undefined);
	const leads = $derived(navigation !== undefined || onBack !== undefined || backHref !== undefined);
	const controls = $derived(leads || actions !== undefined);
	const thins = $derived(fadeUnder && !pictured);

	const host = new HeroImageHost();
	const pages = $derived(pictured && (host.pages?.pageCount ?? 0) > 1 ? host.pages : undefined);

	let bar = $state<HTMLElement>();
	let inner = $state<HTMLElement>();
	let line = $state<HTMLElement>();
	let block = $state<HTMLElement>();
	let large = $state<HTMLElement>();
	let under = $state<HTMLElement>();
	let small = $state<HTMLElement>();
	/** Whether it is known how it collapses. Until then a bar that would is left to scroll off with the page. */
	let measured = $state(false);

	/** How far the page scrolls while it collapses. Under this it would snap shut. */
	const leastTravel = 56;
	let travel = leastTravel;

	/** As it is laid out, whatever it is scaled by. */
	const sizeOf = (element: HTMLElement) => {
		const { width, height } = getComputedStyle(element);
		return { width: parseFloat(width), height: parseFloat(height) };
	};
	/** Down to where its first line stands, which an empty box in that line does too. */
	const baselineOf = (title: HTMLElement) => {
		const foot = title.querySelector<HTMLElement>(':scope > .foot');
		return foot ? foot.offsetTop + foot.offsetHeight : title.offsetHeight;
	};
	const fontSize = (element: HTMLElement) => parseFloat(getComputedStyle(element).fontSize);

	/**
	 * Works out where everything is collapsed from where it is open. Only when
	 * something changes size: what the scroll changes is one variable, and CSS does
	 * the rest from that.
	 */
	function measure() {
		if (!bar || !inner || !line || !block || !large || !small || !bar.offsetWidth) return;
		const little = small.firstElementChild as HTMLElement;
		const open = sizeOf(inner).height;
		const collapsed = small.offsetHeight;
		const top = open - sizeOf(block).height;
		const whole = sizeOf(large).height;
		const ratio = fontSize(little) / fontSize(large);
		const [from, to] = [baselineOf(large), baselineOf(little)];
		const landing = little.offsetTop + sizeOf(little).height;
		const lineHeight = parseFloat(getComputedStyle(large).lineHeight);
		const cut = whole > lineHeight * 1.5 ? from + fontSize(large) / 3 : whole;
		// What the title goes up by, all told, by its baseline and by its top edge.
		const rise = little.offsetTop + to - top - from;
		const edge = rise + from * (1 - ratio);
		const shrink = Math.max(0, open - collapsed);
		// Under the title as it collapses, and landing where the small one's second line is.
		const underneath = little.offsetTop + to - from * ratio + cut * ratio;

		const start = line.querySelector<HTMLElement>(':scope > .lead');
		const end = line.querySelector<HTMLElement>(':scope > .trail');
		const set = (name: string, value: number, unit = 'px') => bar!.style.setProperty(name, `${value}${unit}`);
		set('--_shrink', shrink);
		set('--_centre', (collapsed - line.offsetHeight) / 2);
		set('--_ratio', ratio, '');
		set('--_top', top);
		set('--_landed', little.offsetTop - top);
		set('--_rise', edge);
		set('--_small-rise', rise + (to * (1 - ratio)) / ratio);
		set('--_under-rise', edge + landing - underneath);
		set('--_under-small', top + whole - landing);
		set('--_whole', whole);
		set('--_cut', cut);
		set('--_lead', start ? start.offsetWidth : 0);
		set('--_trail', end ? end.offsetWidth : 0);
		bar.toggleAttribute('data-two-lines', cut < whole);

		const [first, second] = [under, small.querySelector<HTMLElement>('.under')];
		if (first && second) {
			const [a, b] = [sizeOf(first), sizeOf(second)];
			bar.toggleAttribute('data-same', Math.abs(a.width - b.width) < 0.5 && Math.abs(a.height - b.height) < 0.5);
		}
		travel = Math.max(shrink, leastTravel);
		measured = true;
		return { shrink, open: bar.offsetHeight };
	}

	const pinned = getContext<PinnedBars | undefined>(barsKey);

	$effect(() => {
		if (!tall || !bar) return;
		// A control that comes or goes changes where the title ends up, and the size of nothing that is watched.
		void [leads, actions, navigation, supporting];
		const state = collapseState && innerCollapse(collapseState);
		const box = state ? (state.scroller ?? enclosingScroller(bar)) : undefined;
		const scroller = box ?? document.documentElement;
		let held: (() => void) | undefined;
		let room = NaN;

		const follow = () => {
			if (!state || !bar) return;
			const progress = Math.min(1, Math.max(0, (box ? box.scrollTop : window.scrollY) / travel));
			if (progress === state.progress && bar.style.getPropertyValue('--_p')) return;
			state.progress = progress;
			bar.style.setProperty('--_p', `${progress}`);
		};
		const again = () => {
			const now = measure();
			if (!now || !state) return;
			state.openHeight = now.open;
			follow();
			// What is come to with the keyboard stops under the bar as it is then, and not behind it.
			if (now.open - now.shrink === room) return;
			room = now.open - now.shrink;
			held?.();
			if (pinned) pinned.top = room;
			else {
				held = holdStyle(scroller, { scrollPaddingTop: `${room}px` });
				bar!.style.setProperty('--k-bar-clear', `${room}px`);
			}
		};
		const watching = new ResizeObserver(again);
		for (const each of [bar, inner, line, ...(line?.children ?? []), large, under, small, ...(small?.children ?? [])]) if (each) watching.observe(each);
		again();
		if (state) (box ?? window).addEventListener('scroll', follow, { passive: true });
		return () => {
			watching.disconnect();
			(box ?? window).removeEventListener('scroll', follow);
			held?.();
			if (pinned) pinned.top = undefined;
		};
	});
	$effect(() => {
		if (!collapseState) bar?.style.setProperty('--_p', `${Math.min(1, Math.max(0, collapseProgress))}`);
	});

	const ground = $derived(colourValue(containerColour));
	const thinned = easedFade({ solidAt: 'calc(100% - 16 * var(--_faded))' });
</script>

<!--
@component
The bar along the top of a page: where the reader is, the way back, and what can
be done from there.

```svelte
<TopBar label="Perth Underground" supporting="Platform 2 · Joondalup line" backHref="/stops">
	{#snippet actions()}<IconButton icon={IconStar} aria-label="Favourite" onclick={favourite} />{/snippet}
</TopBar>
```

It stays at the top of whatever scrolls it, and goes in a `Scaffold`'s `topBar`
or first in the page. A `large` or a `hero` one is as tall as it was open to
everything that is laid out round it, however far it has collapsed, so nothing
jumps as it does.
-->
{#snippet nav()}<BarNavigation {onBack} {backHref} {backLabel} {backIcon} {navigation} />{/snippet}
{#snippet end()}<div class="actions">{@render actions?.()}</div>{/snippet}
{#snippet row()}
	<svelte:element this={`h${headingLevel}`} class="title k-type-title-medium"><SlotContent content={label} /></svelte:element>
	{#if supporting}<div class="under k-type-body-small"><SlotContent content={supporting} /></div>{/if}
{/snippet}

<header
	{...rest}
	class={['top-bar', className]}
	style={styles({ '--k-ground': ground, color: colourValue(contentColour), '--_open': tall && (lengthValue(expandedHeight) ?? (hero && 'var(--k-top-bar-hero-height)')) }, style)}
	data-k-top-bar={barStyle}
	data-unpinned={tall && collapseState && !measured ? '' : undefined}
	{@attach keepsPresses}
>
	{#if tall}
		<div
			class="bar"
			bind:this={bar}
			data-hero={pictured ? '' : undefined}
			data-controls={controls ? '' : undefined}
			data-leads={leads ? '' : undefined}
			data-trails={actions ? '' : undefined}
		>
			<div class="ground" style:mask-image={thins ? thinned : undefined} data-thins={thins ? '' : undefined}>
				{#if pictured}<div class="picture" aria-hidden="true"><HeroPicture {host} image={image!} /></div>{/if}
			</div>
			<div class="inner" bind:this={inner}>
				<div class="line" bind:this={line}>
					{#if leads}<div class="lead">{@render nav()}</div>{/if}
					{#if actions}<div class="trail">{@render end()}</div>{/if}
				</div>
				<!-- Not asked any earlier: on the server it is the picture, above, that says it is several. -->
				<div class="block" bind:this={block} data-pages={pages ? '' : undefined}>
					{#if pictured}<div class="fade"></div>{/if}
					<div class="last">
						<svelte:element this={`h${headingLevel}`} class="large k-type-display-small" bind:this={large}><span class="foot"></span><SlotContent content={label} /></svelte:element>
						{#if pages && !supporting}<div class="pages"><HeroDots {pages} /></div>{/if}
					</div>
					{#if supporting}
						<div class="last">
							<div class="under k-type-body-small" bind:this={under}><SlotContent content={supporting} /></div>
							{#if pages}<div class="pages"><HeroDots {pages} /></div>{/if}
						</div>
					{/if}
				</div>
				<!-- What it all becomes, in its own place, for the end of the way there. The title is said once. -->
				<div class="small" bind:this={small} aria-hidden="true" inert>
					<div class="title k-type-title-medium"><span class="foot"></span><SlotContent content={label} /></div>
					{#if supporting}<div class="under k-type-body-small"><SlotContent content={supporting} /></div>{/if}
				</div>
			</div>
			{#if showDivider}<div class="rule"><HorizontalDivider /></div>{/if}
		</div>
	{:else}
		<div class="slim">
			<div class="ground" style:mask-image={thins ? thinned : undefined} data-thins={thins ? '' : undefined}></div>
			<div class="row">
				<CentredBar
					centred={barStyle === 'centred'}
					startInset="var(--k-spacing-xs)"
					endInset="var(--k-spacing-xs)"
					gap="var(--_ring)"
					leading={leads ? nav : undefined}
					title={row}
					trailing={actions ? end : undefined}
				/>
			</div>
			{#if showDivider}<HorizontalDivider />{/if}
		</div>
	{/if}
</header>

<style>
	/*
	 * It lets presses through where it has shrunk from, and what is drawn of it
	 * takes them, so that none goes to what has scrolled under it.
	 */
	.top-bar {
		/* In a sheet with a floating handle, down to the handle's foot. Elsewhere, what the system keeps, unless what it is in has kept clear of that. */
		--_inset-top: var(--k-sheet-reach, var(--k-inset-top, env(safe-area-inset-top, 0px)));
		--_inset-left: var(--k-inset-left, env(safe-area-inset-left, 0px));
		--_inset-right: var(--k-inset-right, env(safe-area-inset-right, 0px));
		/* What a ringed button's edge is kept from the words by. */
		--_ring: calc(var(--k-high-contrast) * (var(--k-spacing-sm) - var(--k-spacing-xs)));
		--_faded: calc((1 - var(--k-high-contrast)) * 1px);
		position: sticky;
		z-index: 1;
		top: 0;
		flex: none;
		box-sizing: border-box;
		width: 100%;
		color: var(--k-colour-content);
		pointer-events: none;
	}
	.top-bar[data-unpinned] {
		position: relative;
	}
	.slim,
	.bar {
		position: relative;
		box-sizing: border-box;
		padding-top: var(--_inset-top);
		padding-left: var(--_inset-left);
		padding-right: var(--_inset-right);
	}
	.ground {
		position: absolute;
		inset: 0;
		overflow: hidden;
		background: var(--k-ground, var(--k-colour-background));
		pointer-events: auto;
	}
	.ground[data-thins] {
		bottom: calc(-4 * var(--_faded));
	}

	.row {
		position: relative;
		display: flex;
		align-items: center;
		min-height: var(--k-top-bar-height);
	}
	.row > :global(*) {
		pointer-events: auto;
	}
	.actions {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xs);
	}
	.title,
	.under {
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
		text-box: var(--k-text-box, trim-both text);
	}
	.title {
		margin: 0;
	}
	.under {
		color: var(--k-colour-content-muted);
	}
	.row .title,
	.row .under {
		padding-inline: var(--k-spacing-xs);
	}

	/*
	 * A large one. All of it is laid out open, and moved to where it is collapsed
	 * by `--_p`, which is all that a scroll changes: how far along it is.
	 */
	.bar {
		--_p: 0;
		--_over: clamp(0, (var(--_p) - 0.4) / 0.55, 1);
		--_gone: clamp(0, (var(--_p) - 0.15) / 0.45, 1);
		--_scale: calc(1 - (1 - var(--_ratio, 0.5)) * var(--_p));
		--_start: calc(50% - 50% * var(--k-direction, 1));
		--_small-start: var(--k-spacing-md);
		--_small-end: calc(2 * var(--k-spacing-xs));
		display: flex;
		flex-direction: column;
		min-height: var(--_open, 0);
		/* A long title is wider than the bar while it changes size, and the page is no wider for that. */
		overflow-x: clip;
	}
	/* What is in it is already in view, where the room it has the page keep clear would have it scrolled to. */
	.bar :global(*) {
		scroll-margin-top: calc(var(--k-bar-clear, 0px) * -1);
		scroll-margin-bottom: var(--k-bar-clear, 0px);
	}
	.bar[data-leads] {
		--_small-start: calc(2 * var(--k-spacing-xs) + var(--_lead, 0px) + var(--_ring));
	}
	.bar[data-trails] {
		--_small-end: calc(2 * var(--k-spacing-xs) + var(--_trail, 0px) + var(--_ring));
	}
	.bar > .ground {
		bottom: calc(var(--_shrink, 0px) * var(--_p));
	}
	.bar > .ground[data-thins] {
		bottom: calc(var(--_shrink, 0px) * var(--_p) - 4 * var(--_faded));
	}
	.inner {
		position: relative;
		display: flex;
		flex: 1;
		flex-direction: column;
	}
	.line {
		position: relative;
		z-index: 1;
		display: flex;
		align-items: center;
		box-sizing: border-box;
		height: max(0px, var(--k-spacing-md) - var(--_inset-top));
		padding-inline: var(--k-spacing-xs);
		translate: 0 calc(var(--_centre, 0px) * var(--_p));
	}
	[data-controls] > .inner > .line {
		height: var(--k-top-bar-height);
	}
	.lead,
	.trail {
		pointer-events: auto;
	}
	.trail {
		margin-inline-start: auto;
	}
	.block {
		position: relative;
		box-sizing: border-box;
		margin-top: auto;
		padding: 0 var(--k-spacing-md) var(--k-spacing-sm);
	}
	.last {
		display: flex;
		align-items: last baseline;
		justify-content: space-between;
		gap: 16px;
	}
	.large {
		position: relative;
		display: -webkit-box;
		overflow: hidden;
		box-sizing: border-box;
		min-width: 0;
		margin: 0;
		-webkit-box-orient: vertical;
		-webkit-line-clamp: 2;
		line-clamp: 2;
		overflow-wrap: break-word;
		text-box: var(--k-text-box, trim-both text);
		transform-origin: var(--_start) 0;
		translate: calc((var(--_small-start) - var(--k-spacing-md)) * var(--_p) * var(--k-direction, 1)) calc(var(--_rise, 0px) * var(--_p));
		scale: var(--_scale);
		opacity: calc(1 - var(--_over));
		pointer-events: auto;
	}
	[data-two-lines] .large {
		mask-image: linear-gradient(black var(--_cut), rgb(0 0 0 / calc(1 - var(--_gone))) var(--_cut));
	}
	.foot {
		display: inline-block;
		width: 0;
		height: 0;
	}
	.block .under {
		min-width: 0;
		translate: calc((var(--_small-start) - var(--k-spacing-md)) * var(--_p) * var(--k-direction, 1))
			calc(var(--_under-rise, 0px) * var(--_p) + (var(--_whole, 0px) - (var(--_whole, 0px) - var(--_cut, 0px)) * var(--_gone)) * var(--_scale) - var(--_whole, 0px));
		opacity: calc(1 - var(--_over));
		pointer-events: auto;
	}
	[data-same] .block .under {
		opacity: 1;
	}

	.small {
		position: absolute;
		top: 0;
		inset-inline: var(--_small-start) var(--_small-end);
		display: flex;
		flex-direction: column;
		align-items: flex-start;
		justify-content: center;
		min-height: var(--k-top-bar-height);
		opacity: var(--_over);
	}
	.small > * {
		max-width: 100%;
	}
	.small > .title {
		position: relative;
		transform-origin: var(--_start) 0;
		translate: calc((var(--k-spacing-md) - var(--_small-start)) * (1 - var(--_p)) * var(--k-direction, 1)) calc(var(--_small-rise, 0px) * (var(--_p) - 1));
		scale: calc(var(--_scale) / var(--_ratio, 0.5));
	}
	.small > .under {
		translate: calc((var(--k-spacing-md) - var(--_small-start)) * (1 - var(--_p)) * var(--k-direction, 1))
			calc(
				var(--_under-small, 0px) + var(--_under-rise, 0px) * var(--_p) + (var(--_whole, 0px) - (var(--_whole, 0px) - var(--_cut, 0px)) * var(--_gone)) *
					var(--_scale) - var(--_whole, 0px)
			);
	}
	[data-same] .small > .under {
		opacity: 0;
	}
	.rule {
		translate: 0 calc(var(--_shrink, 0px) * var(--_p) * -1);
	}

	/* A picture behind it, which rises at half the pace of the bar's foot and is gone before the title is on the first line. */
	.picture {
		--_faded-by: clamp(0, (var(--_p) - 0.5) / 0.4, 1);
		position: absolute;
		inset: 0 0 auto;
		height: calc(100% + var(--_shrink, 0px) * var(--_p));
		translate: 0 calc(var(--_shrink, 0px) * var(--_p) * -0.5 * var(--k-motion-amount));
		opacity: calc(1 - var(--_faded-by) * var(--_faded-by) * (3 - 2 * var(--_faded-by)));
	}
	.picture > :global(*) {
		display: block;
		width: 100%;
		height: 100%;
		object-fit: cover;
	}
	/*
	 * Into the bar's own colour behind the words: barely begun halfway down to the
	 * title, most of the way by its top, and whole before the foot, where the page
	 * begins. In high contrast nothing of the picture is behind the words at all.
	 */
	.fade {
		--_seen: clamp(0, (0.9 - var(--_p)) * 1000, 1);
		--_soft: calc((1 - var(--k-high-contrast)) * 1%);
		--_title: calc(var(--_landed, 0px) * var(--_p));
		--_above: min(96px, var(--_top, 96px) + var(--_inset-top) + var(--_title));
		position: absolute;
		top: calc(var(--_title) - var(--_above));
		bottom: calc(var(--_shrink, 0px) * var(--_p));
		left: calc(var(--_inset-left) * -1);
		right: calc(var(--_inset-right) * -1);
		background: linear-gradient(
			transparent,
			color-mix(in srgb, var(--_colour) calc(15 * var(--_soft)), transparent) calc(var(--_above) / 2),
			color-mix(in srgb, var(--_colour) calc(60 * var(--_soft)), transparent) var(--_above),
			color-mix(in srgb, var(--_colour) calc(60% + 40% * var(--k-high-contrast)), transparent) var(--_above),
			var(--_colour) calc((var(--_above) + 100%) / 2)
		);
		opacity: var(--_seen);
		pointer-events: none;
		--_colour: var(--k-ground, var(--k-colour-background));
	}
	.pages {
		--_away: clamp(0, var(--_p) / 0.35, 1);
		flex: none;
		translate: 0 calc(var(--_landed, 0px) * var(--_p));
		opacity: calc(1 - var(--_away) * var(--_away) * (3 - 2 * var(--_away)));
	}
	/* The pictures can be swiped from anywhere but a button, the words over them as well. */
	[data-pages] :is(.large, .under) {
		pointer-events: none;
	}
	[data-pages] :is(.large, .under) :global(:is(a, button)) {
		pointer-events: auto;
	}

	/* A disc of the bar's colour behind each control while the picture is: a glyph meant for the bar's ground, kept on it. */
	[data-hero] > .inner > .line :global([data-icon-only]:is([data-variant='ghost'], [data-variant='secondary'])) {
		background-color: color-mix(in srgb, var(--k-ground, var(--k-colour-background)) calc(100% * (1 - var(--_p))), transparent);
	}
</style>
