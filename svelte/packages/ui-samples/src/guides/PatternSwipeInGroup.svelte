<script lang="ts">
	import { ListGroup, ListItem, SwipeActions } from '@kontour-labs/ui';
	import { IconTrash } from '@tabler/icons-svelte-runes';
	import { remove, stops } from './stand-ins.ts'; // not shown
</script>

<!-- In a group, the swipe clips the row as the group draws it: square where
	it meets a neighbour, round at the group's ends. -->
<ListGroup>
	{#each stops as stop (stop.id)}
		<SwipeActions end={[{ label: 'Remove', icon: IconTrash, onAction: remove, background: 'danger.solid' }]}>
			<ListItem label={stop.name} href="/stops/{stop.id}" />
		</SwipeActions>
	{/each}
</ListGroup>
