<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';

	export interface ScrollArrowsProps extends HTMLAttributes<HTMLDivElement> {
		/** The row, which is one element that scrolls across, and nothing else. */
		children: Snippet;
	}
</script>

<script lang="ts">
	import type { Attachment } from 'svelte/attachments';
	import Icon from '../../foundation/Icon.svelte';
	import '../../interaction/press.css';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { styles } from '../../theme/css.ts';
	import { dragsRow, placesArrows, type ScrollArrowsPlace } from './scroll-arrows.ts';

	let { children, class: className, style, ...rest }: ScrollArrowsProps = $props();

	const theme = useTheme();
	let row: HTMLElement | undefined;
	let at = $state.raw<ScrollArrowsPlace>();
	/** The arrow the pointer is on. It stays though there is no more that way, or the next click would be on what it covered. */
	let over = $state<-1 | 1>();

	const arrows: Attachment<HTMLElement> = (box) => {
		row = (box.firstElementChild as HTMLElement | null) ?? undefined;
		if (!row) return;
		const stops = [placesArrows(box, row, (place) => (at = place)), dragsRow(row)];
		return () => stops.forEach((stop) => stop());
	};
	const go = (way: -1 | 1) => {
		if (!row) return;
		const left = way * (getComputedStyle(row).direction === 'rtl' ? -1 : 1) * row.clientWidth * 0.7;
		row.scrollBy({ left, behavior: theme.reduceMotion ? 'instant' : 'smooth' });
	};
</script>

<!--
@component
Arrows for a row that scrolls across, for a mouse, which has no way to scroll one.
One stands at whichever end there is more past, while the pointer is on the row, and
the row can be dragged too.

```svelte
<ScrollArrows>
	<ul class="stops">{#each stops as stop (stop.id)}<li><StopCard {stop} /></li>{/each}</ul>
</ScrollArrows>
```

A finger, the keyboard and a screen reader have their own ways along a row, so none
of them meets an arrow. The arrows begin where the row's
own padding ends, level with the middle of its first item, or of what has
`scrollArrowAnchor`. For one page at a time, with somewhere to stop at, use a
`Carousel`.
-->
{#snippet arrow(way: -1 | 1)}
	<button
		type="button"
		class={['k-press', way < 0 ? 'before' : 'after']}
		tabindex="-1"
		aria-hidden="true"
		onmousedown={(event) => event.preventDefault()}
		onpointerenter={() => (over = way)}
		onpointerleave={() => (over = undefined)}
		onclick={() => go(way)}
	>
		<Icon icon={way < 0 ? theme.icons.chevronLeft : theme.icons.chevronRight} size="var(--k-sizing-icon-small)" />
	</button>
{/snippet}

<div
	{...rest}
	class={['scroll-arrows', className]}
	style={styles({ '--_level': at && `${at.level}px`, '--_start': at && `${at.inset[0]}px`, '--_end': at && `${at.inset[1]}px` }, style)}
	{@attach arrows}
>
	{@render children()}
	{#if at?.before || over === -1}{@render arrow(-1)}{/if}
	{#if at?.after || over === 1}{@render arrow(1)}{/if}
</div>

<style>
	.scroll-arrows {
		position: relative;
		display: grid;
		grid-template-columns: minmax(0, 1fr);
		min-width: 0;
		/* What is over the row is over nothing else. */
		isolation: isolate;
	}
	button {
		--_press-scale: 0.92;
		--_border-width: calc(var(--k-high-contrast) * var(--k-sizing-border-width));
		position: absolute;
		z-index: 1;
		top: var(--_level, 50%);
		display: none;
		place-items: center;
		width: 32px;
		height: 32px;
		margin: -16px 0 0;
		box-sizing: border-box;
		padding: 0;
		border: var(--_border-width) solid var(--k-colour-outline);
		border-radius: var(--k-shape-pill);
		background: var(--k-colour-surface-raised);
		box-shadow: var(--k-elevation-medium);
		color: var(--k-colour-content);
	}
	.before {
		inset-inline-start: var(--_start, 0);
	}
	.after {
		inset-inline-end: var(--_end, 0);
	}
	/* The chevrons point as they are drawn. */
	button > :global(*) {
		scale: var(--k-direction, 1) 1;
	}
	@media (hover: hover) and (pointer: fine) {
		.scroll-arrows:hover > button {
			display: grid;
		}
	}
</style>
