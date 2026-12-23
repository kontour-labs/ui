<script lang="ts" module>
	import type { TimelineItemProps } from './TimelineItem.svelte';

	export interface TimelineNodeGroupProps extends Omit<TimelineItemProps, 'loading' | 'icon' | 'iconColour'> {
		/** How many stops it stands for. Up to three nodes are drawn, and the number isn't said, so put it in the words. */
		count: number;
		/** Solid nodes and not rings, which are for stops that are passed over. */
		filled?: boolean;
	}
</script>

<script lang="ts">
	import { bunched } from './timeline.ts';
	import TimelineStop from './TimelineStop.svelte';

	let { count, filled = false, ...rest }: TimelineNodeGroupProps = $props();
</script>

<!--
@component
One item of a `Timeline` that stands for several stops, its node a few of them bunched
together. To the timeline's `progress` it is one stop.

```svelte
<TimelineNodeGroup count={10} label="Show 10 past stops" connector="dotted" />
```
-->
<TimelineStop {...rest} {filled} bunch={bunched(count)} />
