<script lang="ts">
	import { ListGroup, ListItem, PullToRefresh } from '@kontour-labs/ui';
	import { refresh, stops } from './stand-ins.ts'; // not shown

	let refreshing = $state(false);
</script>

<PullToRefresh {refreshing} onRefresh={refresh}>
	<ListGroup>
		{#each stops as stop (stop.name)}
			<ListItem label={stop.name} />
		{/each}
	</ListGroup>
</PullToRefresh>
