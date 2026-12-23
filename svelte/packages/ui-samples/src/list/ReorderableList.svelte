<script lang="ts">
	import { ListGroup, ListItem, ReorderableItem, ReorderableState } from '@kontour-labs/ui';
	import { stops as initial } from './stand-ins.ts'; // not shown

	let stops = $state(initial);
	const reorder = new ReorderableState({
		onMove: (from, to) => stops.splice(to, 0, ...stops.splice(from, 1)),
	});
</script>

<!-- One group: a list item's gap between the rows, each in its place. -->
<ListGroup>
	{#each stops as stop, index (stop.name)}
		<ReorderableItem state={reorder} {index} itemCount={stops.length}>
			<ListItem label={stop.name} />
		</ReorderableItem>
	{/each}
</ListGroup>
