<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';

	export interface HeroImagesProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** How many pictures there are. One shows no dots. */
		pageCount: number;
		/** Which is showing, from 0. */
		page?: number;
		/** Called with the picture now showing, from 0, as the reader swipes to it. */
		onPageChange?: (page: number) => void;
		/** The picture for each page. It is stretched over the bar: crop it with `object-fit: cover`. */
		children: Snippet<[page: number]>;
	}
</script>

<script lang="ts">
	import { untrack } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import { useTheme } from '../theme/context.svelte.ts';
	import { useMotion } from '../theme/theme-motion.ts';
	import HeroDots from './HeroDots.svelte';
	import { enclosingHeroImages, type HeroPages } from './hero-images.svelte.ts';

	let { pageCount, page = $bindable(0), onPageChange, children, ...rest }: HeroImagesProps = $props();

	const theme = useTheme();
	const motion = useMotion();
	const host = enclosingHeroImages();

	let strip = $state<HTMLElement>();
	let position = $state(untrack(() => page));
	/** The page the app has asked for, while it is on its way: those it passes aren't where it is. */
	let bound: number | undefined;

	/** How far along the strip a page is, which right to left counts down from 0. */
	const put = (to: number, behavior: ScrollBehavior) => {
		if (!strip) return;
		const way = getComputedStyle(strip).direction === 'rtl' ? -1 : 1;
		strip.scrollTo({ left: way * to * strip.clientWidth, behavior });
	};
	const pages: HeroPages = {
		get pageCount() {
			return pageCount;
		},
		get currentPage() {
			return page;
		},
		get pagePosition() {
			return position;
		},
		goTo: (to) => put(to, motion.reduceMotion ? 'instant' : 'smooth'),
	};

	// While it is being set up, so that the server draws the dots as well.
	if (host) host.pages = pages;
	$effect(() => () => {
		if (host?.pages === pages) host.pages = undefined;
	});

	function onscroll() {
		if (!strip?.clientWidth) return;
		position = Math.min(pageCount - 1, Math.max(0, Math.abs(strip.scrollLeft) / strip.clientWidth));
		const now = Math.round(position);
		if (bound !== undefined || now === page) return;
		page = now;
		onPageChange?.(now);
	}

	/** Arrived, or a finger has it now. */
	function settle() {
		bound = undefined;
		onscroll();
	}

	/** Turned to a page by the app, and not by the finger that is on it. */
	$effect(() => {
		const to = page;
		untrack(() => {
			if (!strip || Math.round(position) === to) return;
			bound = to;
			put(to, motion.reduceMotion ? 'instant' : 'smooth');
		});
	});

	/** A bar of another width has its pictures somewhere else. */
	const kept: Attachment<HTMLElement> = () => {
		const watching = new ResizeObserver(() => put(untrack(() => page), 'instant'));
		watching.observe(strip!);
		return () => watching.disconnect();
	};
</script>

<!--
@component
Several pictures behind a hero bar, swiped between.

```svelte
<TopBar barStyle="hero" label={stop.name} backHref="/stops">
	{#snippet image()}
		<HeroImages pageCount={stop.photos.length}>
			{#snippet children(page)}<img src={stop.photos[page]} alt="" />{/snippet}
		</HeroImages>
	{/snippet}
</TopBar>
```

Decoration, like any hero's picture, and hidden from screen readers with its
dots: say what matters in the title. Pictures someone needs to page through are
a `Carousel` in the page.
-->
<div {...rest} class={['images', rest.class]}>
	<!-- In a bar it is hidden, and nothing in it can be come to with the keyboard. Anywhere else the arrow keys scroll it. -->
	<!-- svelte-ignore a11y_no_noninteractive_tabindex -->
	<div
		class="strip"
		bind:this={strip}
		role={host ? undefined : 'group'}
		aria-label={host ? undefined : theme.strings.images}
		tabindex={host ? -1 : 0}
		{onscroll}
		onscrollend={settle}
		onpointerdown={settle}
		{@attach kept}
	>
		{#each { length: pageCount }, at (at)}<div class="page">{@render children(at)}</div>{/each}
	</div>
	{#if !host && pageCount > 1}<div class="foot"><HeroDots {pages} /></div>{/if}
</div>

<style>
	.images {
		position: relative;
		width: 100%;
		height: 100%;
	}
	.strip {
		display: flex;
		width: 100%;
		height: 100%;
		overflow: auto hidden;
		overscroll-behavior-x: contain;
		scroll-snap-type: x mandatory;
		scrollbar-width: none;
	}
	.strip:focus-visible {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: calc(-1 * var(--k-sizing-focus-ring-width));
	}
	.page {
		flex: none;
		width: 100%;
		height: 100%;
		scroll-snap-align: start;
		scroll-snap-stop: always;
	}
	.page > :global(*) {
		display: block;
		width: 100%;
		height: 100%;
		object-fit: cover;
	}
	.foot {
		position: absolute;
		inset: auto 0 var(--k-spacing-md);
		display: flex;
		justify-content: center;
		pointer-events: none;
	}
</style>
