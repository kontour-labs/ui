<!-- src/routes/stops/+layout.svelte -->
<script lang="ts">
	import { page } from '$app/state';
	import { groupPosition, ListDetailPaneScaffold, ListItem } from '@kontour-labs/ui';
	import { provideListPage } from '@kontour-labs/ui-kit';
	import type { Snippet } from 'svelte';

	interface Stop {
		id: string;
		name: string;
	}
	let { children, data }: { children: Snippet; data: { stops: Stop[] } } = $props();
	const toList = provideListPage('/stops');
</script>

<div class="room">
	<ListDetailPaneScaffold focus={page.params.id ? 'detail' : 'list'} onBack={toList}>
		{#snippet list()}
			<div class="group">
				{#each data.stops as { id, name }, index (id)}
					<ListItem label={name} href="/stops/{id}" selected={page.params.id === id} position={groupPosition(index, data.stops.length)} />
				{/each}
			</div>
		{/snippet}
		<!-- `[id]/+page.svelte`, and before anything is picked, `+page.svelte`. -->
		{#snippet detail()}{@render children()}{/snippet}
	</ListDetailPaneScaffold>
</div>

<style>
	.room {
		height: 100dvh;
	}
	.group {
		display: grid;
		gap: var(--k-list-item-spacing);
	}
</style>
