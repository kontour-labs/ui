<!-- A list and what is chosen from it, each with an address: side by side where there is room. -->
<script lang="ts">
	import { page } from '$app/state';
	import { ListDetailPaneScaffold, ListItem, usePageBack } from '@kontour-labs/ui';
	import { stops } from '#lib/stops.ts';

	let { children } = $props();
	const back = usePageBack();
</script>

<div class="room">
	<ListDetailPaneScaffold focus={page.params.id ? 'detail' : 'list'} onBack={() => back.current?.()}>
		{#snippet list()}
			{#each stops as stop (stop.id)}
				<ListItem href="/app/trips/{stop.id}" label="From {stop.name}" selected={page.params.id === stop.id} />
			{/each}
		{/snippet}
		{#snippet detail()}{@render children()}{/snippet}
	</ListDetailPaneScaffold>
</div>

<style>
	.room {
		height: 420px;
	}
</style>
