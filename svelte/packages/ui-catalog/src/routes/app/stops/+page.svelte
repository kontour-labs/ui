<script lang="ts">
	import { Button, groupPosition, ListItem, ModalBottomSheet, SheetHeader } from '@kontour-labs/ui';
	import { OverlayHistory } from '@kontour-labs/ui-kit';

	let { data } = $props();
	const filters = new OverlayHistory('filters');
</script>

<div>
	<Button variant="secondary" size="small" onclick={() => (filters.visible = true)}>Sort</Button>
</div>
<div class="group">
	{#each data.stops as stop, index (stop.id)}
		<ListItem label={stop.name} href="/app/stops/{stop.id}" supporting={stop.routes} position={groupPosition(index, data.stops.length)} />
	{/each}
</div>
<ModalBottomSheet bind:visible={filters.visible} paneTitle="Sort the stops">
	<SheetHeader label="Sort the stops" onClose={() => (filters.visible = false)} />
	<div class="group">
		<ListItem label="By name" href="/app/stops?sort=name" onclick={() => (filters.visible = false)} position="first" />
		<ListItem label="Nearest first" href="/app/stops" position="last" />
	</div>
</ModalBottomSheet>

<style>
	.group {
		display: grid;
		gap: var(--k-list-item-spacing);
	}
</style>
