<script lang="ts" module>
	import type { HTMLLiAttributes } from 'svelte/elements';
	import type { Slot } from '../../foundation/slot.ts';
	import type { Colour, Length } from '../../theme/css.ts';
	import type { ConnectorStyle } from './timeline.ts';

	export interface TimelineNodeGroupProps extends Omit<HTMLLiAttributes, 'children' | 'value'> {
		/** How many stops it stands for. Up to three nodes are drawn, and the number isn't said, so put it in the words. */
		count: number;
		/** What they are, such as "10 past stops". */
		label?: Slot;
		/** The detail under it, or by itself for stops that say little. */
		supporting?: Slot;
		/** A small line over it. */
		overline?: Slot;
		/** A value at the end of its line. */
		trailing?: Slot;
		/** The leg after it. The last has `none`. */
		connector?: ConnectorStyle;
		/** The nodes' colour. The timeline's where it is left out. */
		nodeColour?: Colour;
		/** The leg's colour. The timeline's where it is left out. */
		connectorColour?: Colour;
		/** Solid nodes and not rings, which are for stops that are passed over. */
		filled?: boolean;
		/** How big each node is across. */
		nodeSize?: Length;
		/** The column that the nodes and the leg are in. Down a `Timeline` only. */
		gutterWidth?: Length;
		/** How thick the leg and the rings are. */
		connectorWidth?: Length;
	}
</script>

<script lang="ts">
	import { bunched } from './timeline.ts';
	import TimelineStop from './TimelineStop.svelte';

	let {
		count,
		label,
		supporting,
		overline,
		trailing,
		connector = 'solid',
		nodeColour,
		connectorColour,
		filled = false,
		nodeSize = 12,
		gutterWidth = 28,
		connectorWidth,
		...rest
	}: TimelineNodeGroupProps = $props();
</script>

<!--
@component
One item of a `Timeline` that stands for several stops, its node a few of them bunched
together. To the timeline's `progress` it is one stop.

```svelte
<TimelineNodeGroup count={10} label="Show 10 past stops" connector="dotted" />
```
-->
<TimelineStop
	{...rest}
	{label}
	{supporting}
	{overline}
	{trailing}
	{connector}
	{nodeColour}
	{connectorColour}
	{filled}
	{nodeSize}
	{gutterWidth}
	{connectorWidth}
	bunch={bunched(count)}
/>
