<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLOlAttributes } from 'svelte/elements';
	import type { Length } from '../../theme/css.ts';
	import type { BranchProgress, BranchTimelineColours, TimelineMotion, TimelineNodeAlignment } from './timeline.ts';

	export interface BranchTimelineProps<T> extends Omit<HTMLOlAttributes, 'children' | 'reversed' | 'start' | 'type'> {
		/** The commits, newest first, each above its parents. */
		items: readonly T[];
		/** What a commit is known by, which is what `parents` answers with. */
		key: (item: T) => string | number;
		/** What a commit came from. The first is the one it continues, and a second makes it a merge. One that isn't in the list has a line that runs off the bottom. */
		parents: (item: T) => readonly (string | number)[];
		/** A commit's row: one `<TimelineRow>`. */
		children: Snippet<[item: T]>;
		/** None of its rows can be used. The rail is drawn as it was. */
		disabled?: boolean;
		/** How far through the history something has got, such as a release. What it has reached keeps its colour and the rest is muted. */
		progress?: BranchProgress;
		/** How the line that is being moved along moves. */
		progressMotion?: TimelineMotion;
		/** Any of its colours. */
		colours?: Partial<BranchTimelineColours>;
		/** How big the nodes are across. */
		nodeSize?: Length;
		/** How far apart the lanes are. Nodes with icons need more. */
		laneWidth?: Length;
		/** The column that the first lane is in. */
		gutterWidth?: Length;
		/** Whether each node is on its label's first line, or in the middle of its row, level with what is in `leading`. Its lines and its spinner go with it. */
		nodeAlignment?: TimelineNodeAlignment;
	}
</script>

<script lang="ts" generics="T">
	import { useMotion } from '../../theme/theme-motion.ts';
	import BranchTimelineCommit from './BranchTimelineCommit.svelte';
	import { BranchStops, journeyWay } from './timeline-places.svelte.ts';
	import { branchColours, branchRail, branchShape } from './timeline.ts';
	import TimelineRows from './TimelineRows.svelte';

	let {
		items,
		key,
		parents,
		children,
		disabled = false,
		progress,
		progressMotion = 'band',
		colours,
		nodeSize = 12,
		laneWidth = 20,
		gutterWidth = 28,
		nodeAlignment = 'firstLine',
		...rest
	}: BranchTimelineProps<T> = $props();

	const ids = $derived(items.map(key));
	const from = $derived(items.map(parents));
	const shape = $derived(branchShape(ids, from, progress));
	const all = $derived(branchColours(colours));
	const stops = new BranchStops();
	const way = journeyWay(
		{
			// Whether there is anything to move is all that is asked of it.
			get progress() {
				return shape.towardsRow >= 0 ? 0 : undefined;
			},
			get motion() {
				return progressMotion;
			},
			reversed: false,
		},
		useMotion(),
	);
	const railAt = (index: number) => branchRail(shape, index, (row) => stops.get(ids[row]!), all, progressMotion);
</script>

<!--
@component
A history that branches and merges, as `git log --graph` draws one: a row for each
commit, beside the lanes that join them.

```svelte
<BranchTimeline items={commits} key={(it) => it.hash} parents={(it) => it.parents}>
	{#snippet children(commit)}
		<TimelineRow label={commit.message} supporting={commit.author} trailing={commit.time} />
	{/snippet}
</BranchTimeline>
```

It works out the lanes from the commits it is given, so give it the whole of what it is to draw.
-->
<TimelineRows {...rest} lanes={shape.graph.width} {nodeSize} {gutterWidth} {laneWidth} {way}>
	{#each items as item, index (key(item))}
		<BranchTimelineCommit id={key(item)} {index} merge={new Set(from[index]).size > 1} {disabled} {nodeAlignment} {stops} {railAt}>
			{@render children(item)}
		</BranchTimelineCommit>
	{/each}
</TimelineRows>
