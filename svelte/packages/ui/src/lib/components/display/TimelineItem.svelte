<script lang="ts" module>
	import type { HTMLLiAttributes } from 'svelte/elements';
	import type { Slot } from '../../foundation/slot.ts';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { Colour, Length } from '../../theme/css.ts';
	import type { ConnectorStyle } from './timeline.ts';

	export interface TimelineItemProps extends Omit<HTMLLiAttributes, 'children' | 'value'> {
		/** What the stop is. A leg between two stops, such as a walk, can have `supporting` alone. */
		label?: Slot;
		/** The detail under it, smaller and quieter. */
		supporting?: Slot;
		/** A small line over it. */
		overline?: Slot;
		/** A value at the end of its line, or under the detail across a `HorizontalTimeline`. */
		trailing?: Slot;
		/** The leg after it. The last has `none`. */
		connector?: ConnectorStyle;
		/** The node's colour. The timeline's where it is left out. */
		nodeColour?: Colour;
		/** The leg's colour. The timeline's where it is left out. */
		connectorColour?: Colour;
		/** A solid node for a place that is stopped at, and a ring for one that is passed through. */
		filled?: boolean;
		/** A spinner in the node's place, for a step that is happening now. It says nothing to a screen reader, so say it in the words too. */
		loading?: boolean;
		/** A small icon in the node, which grows to 20px to hold it. It is decoration: say what it means in the words. */
		icon?: IconSource;
		/** The icon's colour. One that can be read on the node where it is left out. */
		iconColour?: Colour;
		/** How big the node is across. */
		nodeSize?: Length;
		/** The column that the node and the leg are in, beside the words. Down a `Timeline` only. */
		gutterWidth?: Length;
		/** How thick the leg and a ring are. The theme's strong border, and thicker at high contrast, where it is left out. */
		connectorWidth?: Length;
	}
</script>

<script lang="ts">
	import TimelineStop from './TimelineStop.svelte';

	let {
		label,
		supporting,
		overline,
		trailing,
		connector = 'solid',
		nodeColour,
		connectorColour,
		filled = true,
		loading = false,
		icon,
		iconColour,
		nodeSize = 12,
		gutterWidth = 28,
		connectorWidth,
		...rest
	}: TimelineItemProps = $props();
</script>

<!--
@component
One event in a `Timeline` or a `HorizontalTimeline`.

```svelte
<TimelineItem label="Perth Busport" supporting="08:29 · Stand 24" filled={false} connector="none" />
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
	{loading}
	{icon}
	{iconColour}
	{nodeSize}
	{gutterWidth}
	{connectorWidth}
/>
