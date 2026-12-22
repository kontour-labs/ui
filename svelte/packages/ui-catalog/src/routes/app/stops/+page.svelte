<script lang="ts">
	import { Button, ListItem, ModalBottomSheet, SheetHeader } from '@kontour-labs/ui';
	import { OverlayHistory } from '@kontour-labs/ui-kit';

	let { data } = $props();
	const filters = new OverlayHistory('filters');
</script>

<div>
	<Button variant="secondary" size="small" onclick={() => (filters.visible = true)}>Sort</Button>
</div>
<div>
	{#each data.stops as stop (stop.id)}
		<ListItem label={stop.name} href="/app/stops/{stop.id}" supporting={stop.routes} />
	{/each}
</div>
<ModalBottomSheet bind:visible={filters.visible} paneTitle="Sort the stops">
	<SheetHeader label="Sort the stops" onClose={() => (filters.visible = false)} />
	<ListItem label="By name" href="/app/stops?sort=name" onclick={() => (filters.visible = false)} />
	<ListItem label="Nearest first" href="/app/stops" />
</ModalBottomSheet>
