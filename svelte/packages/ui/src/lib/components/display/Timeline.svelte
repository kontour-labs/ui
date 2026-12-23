<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLOlAttributes } from 'svelte/elements';
	import type { TimelineColours, TimelineMotion } from './timeline.ts';

	export interface TimelineProps extends Omit<HTMLOlAttributes, 'children' | 'reversed' | 'start' | 'type'> {
		/** Its events, in order: a `<TimelineItem>` or a `<TimelineNodeGroup>` each. */
		children: Snippet;
		/** How far along the journey is, in items: `0` at the first, `1.5` halfway between the second and the third. Left out, it isn't being travelled. */
		progress?: number;
		/** How the leg the journey is on moves. */
		progressMotion?: TimelineMotion;
		/** The journey runs back, from the last item to the first. `progress` is still counted from the first. */
		progressReversed?: boolean;
		/** Any of its colours, for items that don't have their own. */
		colours?: Partial<TimelineColours>;
	}
</script>

<script lang="ts">
	import { styles } from '../../theme/css.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import { inStep } from './rail-motion.ts';
	import { journeyWay, Places, provideTimeline } from './timeline-places.svelte.ts';
	import { timelineColours } from './timeline.ts';

	let { children, progress, progressMotion = 'band', progressReversed = false, colours, class: className, style, ...rest }: TimelineProps = $props();

	const places = new Places();
	const all = $derived(timelineColours(colours));
	const journey = {
		across: false,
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
</script>

<!--
@component
Events in order, joined by a line: a journey's stops, an order's steps.

```svelte
<Timeline progress={0.5}>
	<TimelineItem label="Perth Station" supporting="Platform 3" />
	<TimelineItem label="Walk 4 min" connector="dashed" filled={false} />
	<TimelineItem label="Elizabeth Quay" connector="none" />
</Timeline>
```

For stops that are each something to open there is `TimelineList`, and across the page
`HorizontalTimeline`.
-->
<!-- svelte-ignore a11y_no_redundant_roles (Safari takes a list with no markers for no list) -->
<ol
	role="list"
	{...rest}
	class={['timeline', className]}
	data-k-turning={way.turning}
	style={styles(way.styles, style)}
	{@attach places.watched}
	{@attach inStep}
>
	{@render children()}
</ol>

<style>
	.timeline {
		display: flex;
		flex-direction: column;
		box-sizing: border-box;
		width: 100%;
		margin: 0;
		padding: 0;
		list-style: none;
	}
</style>
