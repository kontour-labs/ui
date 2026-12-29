<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLOlAttributes } from 'svelte/elements';
	import type { Colour, Length } from '../../theme/css.ts';
	import type { ConnectorStyle, TimelineColours, TimelineListStyle, TimelineMotion, TimelineNodeAlignment } from './timeline.ts';

	export interface TimelineListProps extends Omit<HTMLOlAttributes, 'children' | 'reversed' | 'start' | 'type'> {
		/** Its stops, in order: a `<TimelineRow>` or a `<TimelineGroupRow>` each. */
		children: Snippet;
		/** None of its rows can be used. The rail is drawn as it was. */
		disabled?: boolean;
		/** Clear rows beside the rail, or grouped rows that it runs through. */
		listStyle?: TimelineListStyle;
		/** How far along the journey is, in stops: `0` at the first, `1.5` halfway between the second and the third. Left out, it isn't being travelled. */
		progress?: number;
		/** How the leg the journey is on moves. */
		progressMotion?: TimelineMotion;
		/** The journey runs back, from the last stop to the first. `progress` is still counted from the first. */
		progressReversed?: boolean;
		/** A leg that arrives at the first stop, for a list that is part of a longer journey. */
		leadIn?: ConnectorStyle;
		/** A leg that leaves the last. */
		leadOut?: ConnectorStyle;
		/** Any of its colours, for stops that don't have their own. */
		colours?: Partial<TimelineColours>;
		/** The ground of `grouped` rows. */
		containerColour?: Colour;
		/** How big the nodes are across. */
		nodeSize?: Length;
		/** The column that the rail is in, at the start of each row. */
		gutterWidth?: Length;
		/** Whether each node is on its label's first line, or in the middle of its row, level with what is in `leading`. Its legs and its spinner go with it. */
		nodeAlignment?: TimelineNodeAlignment;
	}
</script>

<script lang="ts">
	import { useMotion } from '../../theme/theme-motion.ts';
	import { journeyWay, Places, provideRows } from './timeline-places.svelte.ts';
	import { stopLeg, stopNode, timelineColours, type RailLeg, type RailStop } from './timeline.ts';
	import TimelineRows from './TimelineRows.svelte';

	let {
		children,
		disabled = false,
		listStyle = 'plain',
		progress,
		progressMotion = 'band',
		progressReversed = false,
		leadIn = 'none',
		leadOut = 'none',
		colours,
		containerColour = 'surfaceSunken',
		nodeSize = 12,
		gutterWidth = 28,
		nodeAlignment = 'firstLine',
		...rest
	}: TimelineListProps = $props();

	const places = new Places<RailStop>();
	const all = $derived(timelineColours(colours));
	const journey = {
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
	const way = journeyWay(journey, useMotion());

	provideRows({
		get disabled() {
			return disabled;
		},
		get style() {
			return listStyle;
		},
		get containerColour() {
			return containerColour;
		},
		get nodeAlignment() {
			return nodeAlignment;
		},
		ends: true,
		filledByDefault: true,
		add(stop) {
			places.add(stop);
			const index = $derived(places.indexOf(stop));
			const node = $derived(stopNode(stop, index, journey));
			// Each row has half of the leg above its node, which is the stop before's, and half of its own.
			const legs = $derived.by((): RailLeg[] => {
				const before = index > 0 ? places.at(index - 1) : undefined;
				return [
					before ? stopLeg(before, index - 1, journey, ['above', 1, 0.5]) : stopLeg(stop, index - 1, journey, ['above', 1, 0.5], leadIn),
					stopLeg(stop, index, journey, ['below', 0, 0.5]),
				].filter((leg) => leg.style !== 'none');
			});
			const out = $derived(leadOut !== 'none' && places.mayBeLast(stop) ? stopLeg(stop, index, journey, ['below', 0, 0.5], leadOut) : undefined);
			return {
				lane: 0,
				get node() {
					return node;
				},
				get legs() {
					return legs;
				},
				get leadOut() {
					return out;
				},
				place: places.of(stop),
			};
		},
	});
</script>

<!--
@component
A trip's stops, a delivery's scans: a `Timeline`'s rail beside list rows, each of them
something to open, with a value at the end of its line.

```svelte
<TimelineList progress={1.5}>
	{#each stops as stop (stop.id)}
		<TimelineRow label={stop.name} trailing={stop.time} onclick={() => open(stop)} />
	{/each}
</TimelineList>
```
-->
<TimelineRows {...rest} grouped={listStyle === 'grouped'} {nodeSize} {gutterWidth} laneWidth={gutterWidth} {way} watched={places.watched}>
	{@render children()}
</TimelineRows>
