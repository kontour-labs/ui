<!-- A list and what is chosen from it, each with an address: side by side where there is room. -->
<script lang="ts">
	import { page } from '$app/state';
	import { groupPosition, ListDetailPaneScaffold, ListItem } from '@kontour-labs/ui';
	import { provideListPage } from '@kontour-labs/ui-kit';
	import { stops } from '#lib/stops.ts';

	let { children } = $props();
	const toList = provideListPage('/app/trips');
</script>

<div class="room">
	<ListDetailPaneScaffold focus={page.params.id ? 'detail' : 'list'} onBack={toList}>
		{#snippet list()}
			<div class="group">
				{#each stops as stop, index (stop.id)}
					<ListItem href="/app/trips/{stop.id}" label="From {stop.name}" selected={page.params.id === stop.id} position={groupPosition(index, stops.length)} />
				{/each}
			</div>
		{/snippet}
		{#snippet detail()}{@render children()}{/snippet}
	</ListDetailPaneScaffold>
</div>

<style>
	.room {
		height: 420px;
	}
	.group {
		display: grid;
		gap: var(--k-list-item-spacing);
	}
</style>
