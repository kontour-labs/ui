<script lang="ts" module>
	import type { TimelineProps } from './Timeline.svelte';
	import type { TimelineLabelPlacement } from './timeline.ts';

	export interface HorizontalTimelineProps extends TimelineProps {
		/** Where the items' words go. */
		labelPlacement?: TimelineLabelPlacement;
		/** Every item as wide as the widest, or as an even share of the room where that is more. */
		equalWidths?: boolean;
		/** The element that scrolls, to bind, for bringing the stage that something is at into view. */
		scroller?: HTMLElement;
	}
</script>

<script lang="ts">
	import type { Attachment } from 'svelte/attachments';
	import { styles } from '../../theme/css.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import { inStep } from './rail-motion.ts';
	import { journeyWay, Places, provideTimeline } from './timeline-places.svelte.ts';
	import { timelineColours } from './timeline.ts';
	import { scrollbar } from '../list/scrollbar.ts';

	let {
		children,
		progress,
		progressMotion = 'band',
		progressReversed = false,
		labelPlacement = 'below',
		equalWidths = false,
		colours,
		scroller = $bindable(),
		class: className,
		style,
		...rest
	}: HorizontalTimelineProps = $props();

	const places = new Places();
	const all = $derived(timelineColours(colours));
	const journey = {
		across: true,
		places,
		get progress() {
			return progress;
		},
		get motion() {
			return progressMotion;
		},
		get reversed() {
			return progressReversed;
		},
		get colours() {
			return all;
		},
	};
	provideTimeline(journey);
	const way = journeyWay(journey, useMotion());

	/** Whether there is more of it than fits, and nothing in it for the keyboard to go to. */
	let scrolls = $state(false);
	const measured: Attachment<HTMLElement> = (list) => {
		const box = list.parentElement!;
		const read = () => (scrolls = box.scrollWidth > box.clientWidth + 1 && !list.querySelector('a[href], button, input, [tabindex]'));
		const watching = new ResizeObserver(read);
		watching.observe(box);
		watching.observe(list);
		return () => watching.disconnect();
	};
</script>

<!--
@component
A handful of stages across the page, to be read at a glance: an order's, a short trip's.

```svelte
<HorizontalTimeline progress={1}>
	<TimelineItem label="Ordered" supporting="Mon 3" />
	<TimelineItem label="Packed" supporting="Tue 4" />
	<TimelineItem label="Delivered" filled={false} connector="none" />
</HorizontalTimeline>
```
-->
<div class={['across', className]} data-k-turning={way.turning} style={styles(way.styles, style)}>
	<!-- svelte-ignore a11y_no_noninteractive_tabindex (one that scrolls and has nothing in it to focus could not be scrolled from the keyboard) -->
	<div class="scroller" bind:this={scroller} tabindex={scrolls ? 0 : undefined} {@attach scrollbar({ orientation: 'horizontal' })}>
		<!-- svelte-ignore a11y_no_redundant_roles (Safari takes a list with no markers for no list) -->
		<ol
			role="list"
			{...rest}
			data-labels={labelPlacement}
			data-even={equalWidths ? '' : undefined}
			data-travelled={progress === undefined ? undefined : ''}
			{@attach places.watched}
			{@attach inStep}
			{@attach measured}
		>
			{@render children()}
		</ol>
	</div>
</div>

<style>
	.across {
		/* Or the scroller's margin would take this up over what is above it. */
		display: flow-root;
		position: relative;
		width: 100%;
		min-width: 0;
	}

	/* What scrolls sideways cuts off above and below too, where a pulse goes past the rail. */
	.scroller {
		overflow: auto hidden;
		margin-block: -14px;
		padding-block: 14px;
		/* That room is over what is above and below, whose presses these are. */
		pointer-events: none;
	}
	.scroller > ol {
		pointer-events: auto;
	}
	/* A bar for a mouse is taken hold of, so it has a strip of its own below the words. */
	@media (hover: hover) {
		.scroller[tabindex] {
			margin-block-end: 0;
		}
	}
	.scroller:focus-visible {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: calc(-1 * var(--k-sizing-focus-ring-width));
	}

	ol {
		display: grid;
		grid-template-rows: auto auto auto;
		grid-auto-columns: max-content;
		grid-auto-flow: column;
		box-sizing: border-box;
		width: max-content;
		min-width: 100%;
		margin: 0;
		padding: 0;
		list-style: none;
		justify-content: start;
	}
	ol[data-even] {
		grid-auto-columns: 1fr;
		justify-content: normal;
	}
	/* Room before the first node for its pulse. */
	ol[data-travelled] {
		padding-inline-start: 6px;
	}
	ol[data-travelled]:has(> :global([data-icon]:first-child)) {
		padding-inline-start: 9px;
	}

	ol[data-labels='above'] > :global([data-across] > .words),
	ol[data-labels='alternating'] > :global([data-across]:nth-child(even) > .words) {
		grid-row: 1;
		align-self: end;
		padding-block: 0 var(--k-spacing-xs);
	}

	/*
	 * Taking turns, an item has a column for its rail, and its words have that and the
	 * next one's: they only have to clear the words two on. The last has no next one, and
	 * where every item has the same it goes past the end, for its words not to widen all of them.
	 */
	ol[data-labels='alternating'] > :global([data-across]) {
		grid-template-columns: subgrid;
		grid-column: calc(var(--_nth) + 1) / span 2;
	}
	ol[data-labels='alternating'] > :global([data-across] > .rail) {
		grid-column: 1;
		min-width: calc(var(--_half) * 2 + var(--_gap) * 2 + 24px);
	}
	ol[data-labels='alternating'] > :global([data-across] > .words) {
		grid-column: 1 / -1;
		justify-self: start;
	}
	ol[data-labels='alternating'] > :global([data-across]:last-child) {
		grid-column-end: span 1;
	}
	ol[data-labels='alternating'][data-even] > :global([data-across]:last-child > .words) {
		margin-inline-end: -160px;
	}
</style>
