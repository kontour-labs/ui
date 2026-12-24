<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { CarouselState } from './carousel-state.svelte.ts';

	export interface ThumbnailStripProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children' | 'role'> {
		/** The carousel's own: the strip shows its pages and moves it. */
		state: CarouselState;
		/** Shows it without letting it be pressed, dragged or stepped. */
		disabled?: boolean;
		/** What a thumbnail is called. "Page 2 of 40" where it is left out. The first page is 0. */
		pageDescription?: (page: number, count: number) => string;
		/**
		 * A page's picture's width over its height, for the current one to widen to
		 * its picture's own shape. The usual width where it is left out, or answers
		 * nothing.
		 */
		thumbnailAspectRatio?: (page: number) => number | null | undefined;
		/** Draws the thumbnail of a page, from 0, filling the box it is given. */
		thumbnail: Snippet<[page: number]>;
	}
</script>

<script lang="ts">
	import type { Attachment } from 'svelte/attachments';
	import { clamp } from '../../interaction/clamp.ts';
	import { boundaryHysteresis, DetentTicker, stickyStretch } from '../../interaction/detents.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { drags, dragSlop } from '../selection/drag.ts';
	import { Velocity } from '../selection/velocity.ts';
	import { innerCarousel } from './carousel-state.svelte.ts';
	import { pageWithin } from './carousel.ts';
	import { pageForKey } from './page-indicator.ts';
	import { currentWidth, stripSizes, thumbStarts, thumbWidth } from './thumbnail-strip.ts';

	const uid = $props.id();

	let {
		state: pages,
		disabled = false,
		pageDescription,
		thumbnailAspectRatio,
		thumbnail,
		class: className,
		style,
		...rest
	}: ThumbnailStripProps = $props();

	const theme = useTheme();
	const ticker = new DetentTicker({ intent: 'snap' });

	/** How far apart two thumbnails are, which is what a page is to a finger. */
	const pitch = stripSizes.narrow + stripSizes.gap;
	/** How much further than where it was let go it carries, by the speed of that, in seconds. */
	const carry = 0.12;

	const count = $derived(pages.pageCount);
	const current = $derived(pages.currentPage);
	const position = $derived(pages.pagePosition);
	const describe = $derived(
		pageDescription ??
			((page: number, all: number) => theme.strings.pageOfCount(theme.formats.quantity(page + 1), theme.formats.quantity(all))),
	);
	const ratioOf = (page: number) => (page >= 0 && page < count ? thumbnailAspectRatio?.(page) : undefined);
	const wideOf = (page: number) => currentWidth(ratioOf(page));

	/** Until it is measured, enough of them for a wide window. */
	let width = $state(1600);
	/** The pages near enough the middle to be seen, so that thousands cost what a screenful does. */
	const first = $derived(Math.max(0, current - Math.ceil(width / pitch / 2) - 2));
	const shown = $derived(Math.max(0, Math.min(count, current + Math.ceil(width / pitch / 2) + 3) - first));
	const starts = $derived(thumbStarts(first, shown, position, wideOf));

	function go(page: number) {
		if (!disabled && count > 0) void pages.animateScrollToPage(page);
	}

	function onkeydown(event: KeyboardEvent) {
		if (disabled || count === 0 || event.altKey || event.ctrlKey || event.metaKey || event.shiftKey) return;
		const rtl = getComputedStyle(event.currentTarget as Element).direction === 'rtl';
		const page = pageForKey(event.key, innerCarousel(pages).heading, count, false, rtl);
		if (page === undefined) return;
		event.preventDefault();
		go(page);
	}

	const scrubs: Attachment<HTMLElement> = (strip) => {
		const velocity = new Velocity();
		let at = 0;
		let ticked = -1;
		let way = 1;
		const stop = drags(strip, {
			accepts: () => !disabled && count > 0,
			claims: (dx, dy) => (Math.max(Math.abs(dx), Math.abs(dy)) < dragSlop ? undefined : Math.abs(dx) > Math.abs(dy)),
			start: () => {
				at = pages.pagePosition;
				ticked = -1;
				// To the left is forward, as a page goes.
				way = getComputedStyle(strip).direction === 'rtl' ? 1 : -1;
				velocity.reset();
				innerCarousel(pages).hold(at);
			},
			move: (dx, _, event) => {
				at = clamp(at + (way * dx) / pitch, 0, Math.max(0, count - 1));
				velocity.add(at, event.timeStamp);
				// With some give halfway between two, where a finger that is still isn't.
				ticked = stickyStretch(at + 0.5, ticked, count, boundaryHysteresis / pitch);
				ticker.at(ticked);
				innerCarousel(pages).hold(at);
			},
			end: (_, event) => {
				ticker.reset();
				go(pageWithin(Math.round(at + velocity.at(event.timeStamp) * carry), count));
			},
		});
		const sizes = new ResizeObserver(() => {
			if (strip.clientWidth) width = strip.clientWidth;
		});
		sizes.observe(strip);
		// It is the strip that is dragged, and not a picture out of it.
		const refuse = (event: Event) => event.preventDefault();
		strip.addEventListener('dragstart', refuse);
		return () => {
			stop();
			sizes.disconnect();
			strip.removeEventListener('dragstart', refuse);
		};
	};
</script>

<!--
@component
A row of thumbnails under a `Carousel`, one a page, as a photo app has: drag it to
scrub through the pages, or press one to go to it.

```svelte
<Carousel state={pages} aria-label="Trip photos">
	{#snippet children(page)}<Photo photo={photos[page]} />{/snippet}
</Carousel>
<ThumbnailStrip state={pages}>
	{#snippet thumbnail(page)}<Photo photo={photos[page]} />{/snippet}
</ThumbnailStrip>
```

It is one Tab stop. The arrows step a page, and Home and End go to the first and
last. Only the thumbnails that can be seen are in the page.
-->
<div
	{...rest}
	class={['strip', className]}
	{style}
	role="radiogroup"
	tabindex={disabled ? undefined : 0}
	aria-disabled={disabled || undefined}
	aria-activedescendant={!disabled && count > 0 ? `${uid}-${current}` : undefined}
	{onkeydown}
	{@attach scrubs}
>
	<!-- Cut off square, where the strip itself has a corner for its focus ring to follow. -->
	<div class="track" role="presentation">
		{#each { length: shown } as _, index (first + index)}
			{const page = $derived(first + index)}
			{const ratio = $derived(ratioOf(page))}
			<!-- The strip has the keys, since the thumbnail that had the focus may be gone by the time one is pressed. -->
			<!-- svelte-ignore a11y_click_events_have_key_events, a11y_interactive_supports_focus -->
			<div
				id="{uid}-{page}"
				class="thumbnail"
				role="radio"
				aria-checked={page === current}
				aria-disabled={disabled || undefined}
				aria-label={describe(page, count)}
				style:inset-inline-start="calc(50% + {starts[index]}px)"
				style:width="{thumbWidth(page, position, stripSizes.narrow, wideOf(page))}px"
				onclick={() => go(page)}
			>
				{#if ratio && ratio > 0 && ratio * stripSizes.height < stripSizes.narrow}
					<!-- Narrower than a thumbnail, so it is shown whole, between black bars. -->
					<div class="sliver"><div style:width="{ratio * stripSizes.height}px">{@render thumbnail(page)}</div></div>
				{:else}
					{@render thumbnail(page)}
				{/if}
			</div>
		{/each}
	</div>
</div>

<style>
	.strip {
		position: relative;
		box-sizing: border-box;
		width: 100%;
		height: 48px;
		border-radius: var(--k-shape-extra-small);
		corner-shape: var(--k-corner-shape);
		outline: 0;
		/* Along it is a drag, and up and down is still the page's. */
		touch-action: pan-y pinch-zoom;
		user-select: none;
		-webkit-user-select: none;
		-webkit-tap-highlight-color: transparent;
	}
	.strip:not([aria-disabled]) {
		cursor: pointer;
	}
	.strip:global([data-k-dragging]) {
		cursor: grabbing;
	}
	.strip[aria-disabled] {
		touch-action: auto;
	}
	.strip:focus-visible {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}

	.track {
		position: absolute;
		inset: 0;
		overflow: clip;
	}

	.thumbnail {
		position: absolute;
		inset-block: 0;
		overflow: clip;
		border-radius: var(--k-shape-extra-small);
		corner-shape: var(--k-corner-shape);
	}

	.sliver {
		display: flex;
		justify-content: center;
		height: 100%;
		background: black;
	}
	.sliver > div {
		height: 100%;
	}
</style>
