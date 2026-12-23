<script lang="ts" module>
	import type { TimelineRowProps } from './TimelineRow.svelte';

	export interface TimelineGroupRowProps extends Omit<TimelineRowProps, 'loading' | 'icon' | 'iconColour' | 'selected'> {
		/** How many stops it stands for. Up to three nodes are drawn, and the number isn't said, so put it in the words. */
		count: number;
		/** Solid nodes and not rings, which are for stops that are passed over. */
		filled?: boolean;
	}
</script>

<script lang="ts">
	import { bunched } from './timeline.ts';
	import TimelineListRow from './TimelineListRow.svelte';

	let { count, filled = false, ...rest }: TimelineGroupRowProps = $props();
</script>

<!--
@component
One row of a `TimelineList` that stands for several stops, its node a few of them
bunched together. To the list's `progress` it is one stop.

```svelte
<TimelineGroupRow count={10} label="Show 10 past stops" connector="dotted" onclick={showPast} />
```
-->
<TimelineListRow {...rest} {filled} bunch={bunched(count)} />
