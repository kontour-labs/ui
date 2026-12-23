<script lang="ts">
	import { IconButton, ListGroup, ListItem, PullToRefresh, TopBar } from '@kontour-labs/ui';
	import { IconRefresh } from '@tabler/icons-svelte-runes';
	import { refresh, stops } from './stand-ins.ts'; // not shown

	let refreshing = $state(false);
</script>

<!-- The same refresh where a mouse finds it: the pull is the shortcut, not
	the route. -->
<TopBar label="Stops">
	{#snippet actions()}
		<IconButton icon={IconRefresh} aria-label="Refresh" loading={refreshing} onclick={refresh} />
	{/snippet}
</TopBar>
<PullToRefresh {refreshing} onRefresh={refresh}>
	<ListGroup>
		{#each stops as stop (stop.id)}
			<ListItem label={stop.name} />
		{/each}
	</ListGroup>
</PullToRefresh>
