<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Length } from '../../theme/css.ts';
	import type { CarouselState } from './carousel-state.svelte.ts';
	import type { CarouselStyle } from './carousel.ts';

	export interface CarouselProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children' | 'role'> {
		/** Which page it is on. Give a `PageIndicator` or a `ThumbnailStrip` the same one. */
		state: CarouselState;
		/** What the pages are of: "Stop photos". */
		'aria-label': string;
		/** Keeps it on the page it is on, for a finger and for a key. */
		disabled?: boolean;
		/** How the pages move as one gives way to the next. */
		carouselStyle?: CarouselStyle;
		/** Room round the pages. At the sides, the pages either side show in it. */
		contentPadding?: Length | { top?: Length; bottom?: Length; start?: Length; end?: Length };
		/** Between one page and the next. */
		pageSpacing?: Length;
		/** How much of the next page a `hero` shows beside the current one. A third of the carousel is as much as looks right. */
		peek?: Length;
		/**
		 * How much of its way a `hero`'s picture goes with the strip, from 0, where it
		 * holds still and is wiped over, to 1. None under reduced motion.
		 */
		parallax?: number;
		/** What a screen reader's button back a page is called. */
		previousLabel?: string;
		/** And the one on. */
		nextLabel?: string;
		/** Draws a page, from 0. */
		children: Snippet<[page: number]>;
	}
</script>

<script lang="ts">
	import { clamp } from '../../interaction/clamp.ts';
	import { DetentTicker } from '../../interaction/detents.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { lengthValue, styles } from '../../theme/css.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import { CarouselMotion } from './carousel-motion.ts';
	import { innerCarousel } from './carousel-state.svelte.ts';
	import { pageForKey } from './page-indicator.ts';

	let {
		state: pages,
		disabled = false,
		carouselStyle = 'slide',
		contentPadding = 0,
		pageSpacing,
		peek,
		parallax = 0,
		previousLabel,
		nextLabel,
		children,
		class: className,
		style,
		...rest
	}: CarouselProps = $props();

	const theme = useTheme();
	const motion = new CarouselMotion(
		{
			get state() {
				return innerCarousel(pages);
			},
			get count() {
				return pages.pageCount;
			},
			get disabled() {
				return disabled;
			},
		},
		useMotion(),
		new DetentTicker({ intent: 'snap' }),
	);

	const count = $derived(pages.pageCount);
	const current = $derived(pages.currentPage);
	const hero = $derived(carouselStyle === 'hero');
	const position = $derived(count > 0 ? theme.strings.itemOfCount(theme.formats.quantity(current + 1), theme.formats.quantity(count)) : undefined);
	const padding = $derived(
		typeof contentPadding === 'object' ? contentPadding : { top: contentPadding, bottom: contentPadding, start: contentPadding, end: contentPadding },
	);

	/** Whether the page was last turned by a key or a button of its own, which are to be told where that went. A finger can see. */
	let asked = $state(false);
	function go(page: number) {
		asked = true;
		void pages.animateScrollToPage(page);
	}

	function onkeydown(event: KeyboardEvent) {
		// In a page they are whatever is there's.
		if (event.target !== event.currentTarget || event.altKey || event.ctrlKey || event.metaKey || event.shiftKey) return;
		const rtl = getComputedStyle(event.currentTarget as Element).direction === 'rtl';
		const page = pageForKey(event.key, innerCarousel(pages).heading, count, false, rtl);
		if (page === undefined) return;
		event.preventDefault();
		go(page);
	}

	/** Tab into a page that isn't showing turns to it. A browser only brings the edge of it in, and snaps back. */
	function onfocusin({ target, currentTarget }: FocusEvent) {
		if (!(target instanceof Element) || target === currentTarget || !target.matches(':focus-visible')) return;
		const strip = (currentTarget as Element).firstElementChild!;
		const all = [...strip.querySelectorAll(':scope > [data-page]')];
		const page = all.findIndex((it) => it.contains(target));
		if (page < 0) return;
		// After the browser has had its own go at it, unless the focus is somewhere else by then.
		requestAnimationFrame(() => {
			if (target.matches(':focus') && pages.pagePosition !== page) void pages.animateScrollToPage(page);
		});
	}
</script>

<!--
@component
Pages shown one at a time, that snap.

```svelte
<script lang="ts">
	const carousel = new CarouselState({ pageCount: () => photos.length });
</script>

<Carousel state={carousel} aria-label="Stop photos">
	{#snippet children(page)}<img src={photos[page].url} alt={photos[page].alt} />{/snippet}
</Carousel>
<PageIndicator state={carousel} onPageClick={(page) => carousel.animateScrollToPage(page)} />
```

A swipe can't be seen and not everyone can make one, so give it a `PageIndicator`
with `onPageClick`, or a `ThumbnailStrip`.
-->
<div {...rest} class={['carousel', className]} {style} role="group" aria-disabled={disabled || undefined}>
	<!-- A screen reader's own way along, as the actions on it are in Compose. The arrow keys are everyone else's. -->
	<div class="said">
		<button type="button" tabindex="-1" disabled={disabled || current <= 0} onclick={() => go(current - 1)}>{previousLabel ?? theme.strings.previous}</button>
		<button type="button" tabindex="-1" disabled={disabled || current >= count - 1} onclick={() => go(current + 1)}>{nextLabel ?? theme.strings.next}</button>
		<span aria-live={asked ? 'polite' : 'off'}>{asked ? position : ''}</span>
	</div>
	<!-- svelte-ignore a11y_no_noninteractive_tabindex, a11y_no_noninteractive_element_interactions -->
	<div
		class="scroller"
		role="group"
		aria-label={position}
		tabindex={disabled || count < 2 ? -1 : 0}
		data-disabled={disabled ? '' : undefined}
		style={styles({
			'--_top': lengthValue(padding.top) ?? '0px',
			'--_bottom': lengthValue(padding.bottom) ?? '0px',
			'--_start': lengthValue(padding.start) ?? '0px',
			'--_end': lengthValue(padding.end) ?? '0px',
			'--_gap': pageSpacing === 0 ? '0px' : lengthValue(pageSpacing),
			'--_peek': peek === 0 ? '0px' : lengthValue(peek),
			'--_parallax': clamp(parallax),
			'--_steps': Math.max(0, count - 1),
		})}
		{onkeydown}
		{onfocusin}
		ontouchstart={() => (asked = false)}
		{@attach motion.attach}
	>
		<div class={['strip', hero && 'hero']} style:--k-carousel-at={hero ? pages.pagePosition : undefined}>
			{#each { length: count }, page}
				{#if hero}
					<!-- What the browser snaps to, since the page itself is held in the window. -->
					<span class="stop" data-stop style:--_page={page}></span>
					<div class="page" data-page style:--_page={page}>
						<div class="box"><div class="picture">{@render children(page)}</div></div>
					</div>
				{:else}
					<div class="page" data-page data-stop>{@render children(page)}</div>
				{/if}
			{/each}
		</div>
	</div>
</div>

<style>
	/* A number, so that it can be animated by how far the strip has been scrolled. */
	@property --k-carousel-at {
		syntax: '<number>';
		inherits: true;
		initial-value: 0;
	}
	@property --k-carousel-through {
		syntax: '<number>';
		inherits: true;
		initial-value: 0;
	}

	.carousel {
		--_room: 30px;
		position: relative;
		display: grid;
		/* The room the scroller has above and below is not for the page to scroll to. */
		contain: layout;
		grid-template: minmax(0, 1fr) / minmax(0, 1fr);
		box-sizing: border-box;
		width: 100%;
	}

	.said {
		position: absolute;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}

	.scroller {
		--_gap: var(--k-spacing-xs);
		--_peek: var(--k-carousel-hero-peek);
		/* What a page's width is a share of: all of this but its padding. */
		container-type: inline-size;
		position: relative;
		box-sizing: border-box;
		min-width: 0;
		/*
		 * What scrolls sideways cuts off above and below too, where a card's shadow and
		 * its focus ring go. The same room as Compose's rows give them, over what is
		 * there, whose presses it leaves alone.
		 */
		margin-block: calc(-1 * var(--_room));
		padding-block: calc(var(--_top) + var(--_room)) calc(var(--_bottom) + var(--_room));
		pointer-events: none;
		padding-inline: var(--_start) var(--_end);
		scroll-padding-inline: var(--_start) var(--_end);
		overflow: auto hidden;
		/* At its end a swipe would be the browser's own way back. */
		overscroll-behavior-x: contain;
		scroll-snap-type: x mandatory;
		scrollbar-width: none;
		outline: 0;
		/* A mouse drags the page aside, where it would have selected its words. */
		user-select: none;
		-webkit-user-select: none;
	}
	.scroller::-webkit-scrollbar {
		display: none;
	}
	.scroller:global([data-free]) {
		scroll-snap-type: none;
	}
	.scroller:global([data-stopped]) {
		overflow: hidden;
	}
	.scroller[data-disabled] {
		overflow: hidden;
		user-select: auto;
		-webkit-user-select: auto;
	}
	/* WebKit on Linux gives a wheel only to a scroller that takes presses itself. */
	.scroller:has(> .strip:hover) {
		pointer-events: auto;
	}
	.carousel:has(> .scroller:focus-visible) {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}

	.strip {
		--_pitch: calc(100cqi + var(--_gap));
		position: relative;
		isolation: isolate;
		display: flex;
		width: calc(100cqi + var(--_steps) * var(--_pitch));
		height: 100%;
		pointer-events: auto;
	}
	/*
	 * A finger on the padding turns the pages too, and on a page with nothing there.
	 * An iPhone passes a finger through to what is under a scroller like this one
	 * wherever nothing is painted, and a clear gradient counts as paint.
	 */
	.strip::before {
		content: '';
		position: absolute;
		z-index: -1;
		background: linear-gradient(transparent, transparent);
		inset-block: calc(-1 * var(--_top)) calc(-1 * var(--_bottom));
		inset-inline: calc(-1 * var(--_start)) calc(-1 * var(--_end));
	}

	.page {
		flex: none;
		box-sizing: border-box;
		width: 100cqi;
		min-width: 0;
		margin-inline-end: var(--_gap);
	}
	.page:last-child {
		margin-inline-end: 0;
	}

	.strip:not(.hero) > .page,
	.stop {
		scroll-snap-align: start;
		/* One flick is one page. */
		scroll-snap-stop: always;
	}
	/* Further than a flick may go: `carousel-motion.ts` says when. */
	.strip > :global([data-far][data-far]) {
		scroll-snap-align: none;
	}

	/*
	 * A hero's sums are `heroBoxOf`'s in Compose: `100cqi` is the frame, and with a
	 * peek the frame has room for it and the gap at its end. The gap is only kept
	 * where there is a peek for it to be beside.
	 *
	 * A page is `sticky` to both sides of the frame, so the browser holds its
	 * picture still however fast the strip goes. All that follows the scrolling is
	 * how much of it its box shows.
	 */
	.hero {
		--_beside: max(0px, var(--_peek));
		--_reserve: calc(var(--_beside) + min(var(--_gap), var(--_beside) * 1000));
		--_pitch: calc(100cqi - var(--_reserve) + var(--_gap));
		--_wide: max(100cqi - var(--_reserve), 100cqi / 3);
		/* In a page of another carousel's, it is still this one's own. */
		--k-carousel-at: 0;
		--_at: var(--k-carousel-at);
	}
	.hero > .page {
		/* How many pages on from the one in the frame. */
		--_ahead: calc(var(--_page) - var(--_at));
		--_from: clamp(0px, var(--_ahead) * var(--_pitch) - (100cqi - var(--_wide)), var(--_wide));
		--_to: clamp(0px, var(--_ahead) * -1 * var(--_pitch), var(--_wide));
		position: sticky;
		inset-inline: 0;
		width: var(--_wide);
		margin-inline-end: calc(var(--_pitch) - var(--_wide));
		/* Each is over the one before, and only its box is there to be pressed. */
		pointer-events: none;
	}
	/* Nothing comes after it, so it has the room for a peek as well. */
	.hero > .page:last-child {
		--_wide: 100cqi;
		margin-inline-end: 0;
	}
	.stop {
		position: absolute;
		inset-block: 0;
		inset-inline-start: calc(var(--_page) * var(--_pitch));
		width: 100cqi;
		pointer-events: none;
	}
	.box {
		height: 100%;
		pointer-events: auto;
		margin-inline: var(--_from) var(--_to);
		overflow: clip;
		border-radius: var(--k-shape-container);
		corner-shape: var(--k-corner-shape);
	}
	.picture {
		--_drift: calc(var(--_parallax) * var(--k-motion-amount));
		width: var(--_wide);
		height: 100%;
		margin-inline-start: calc((var(--_drift) - 1) * var(--_from) - var(--_drift) * var(--_to));
	}

	/*
	 * The browser's own word for how far it is, a frame sooner than script has it, and with
	 * no script at all. From 0 to 1, since Firefox jumps to a keyframe with a variable in it.
	 */
	@supports (animation-timeline: scroll()) {
		.hero {
			--_at: calc(var(--k-carousel-through) * var(--_steps));
			animation: through linear both;
			animation-timeline: scroll(nearest inline);
		}
	}
	@keyframes through {
		from {
			--k-carousel-through: 0;
		}
		to {
			--k-carousel-through: 1;
		}
	}
</style>
