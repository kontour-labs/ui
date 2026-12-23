<script lang="ts" module>
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { Colour, Length } from '../../theme/css.ts';
	import type { ListItemProps } from '../list/ListItem.svelte';
	import type { ConnectorStyle } from './timeline.ts';

	export interface TimelineRowProps
		extends Omit<ListItemProps, 'position' | 'shape' | 'containerColour' | 'selectedContainerColour' | 'contentColour' | 'minHeight'> {
		/** The node's colour. The list's, or its branch's, where it is left out. */
		nodeColour?: Colour;
		/** A solid node for a stop, and a ring for a point that is passed through. In a `BranchTimeline` a merge is a ring where it is left out. */
		filled?: boolean;
		/** A spinner in the node's place, for the one that is being waited on. It says nothing to a screen reader, so say it in the words too. */
		loading?: boolean;
		/** A small icon in the node, which grows to 20px to hold it. It is decoration: say what it means in the words. */
		icon?: IconSource;
		/** The icon's colour. One that can be read on the node where it is left out. */
		iconColour?: Colour;
		/** The leg after it, or in a history the lines down to its parents. */
		connector?: ConnectorStyle;
		/** The leg's colour. The list's, or its branch's, where it is left out. */
		connectorColour?: Colour;
		/** How thick the leg and a ring are. */
		connectorWidth?: Length;
	}
</script>

<script lang="ts">
	import TimelineListRow from './TimelineListRow.svelte';

	let { loading = false, connector = 'solid', ...rest }: TimelineRowProps = $props();
</script>

<!--
@component
A stop in a `TimelineList`, or a commit in a `BranchTimeline`: a `ListItem` with the
rail beside it.

```svelte
<TimelineRow label="Perth Station" supporting="Platform 3" trailing="08:12" onclick={open} />
```
-->
<TimelineListRow {...rest} {loading} {connector} />
