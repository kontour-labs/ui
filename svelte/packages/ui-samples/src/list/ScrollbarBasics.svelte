<script lang="ts">
	import { ListGroup, ListItem, scrollbar, Tag } from '@kontour-labs/ui';
	import { stops } from './stand-ins.ts'; // not shown
</script>

<!-- On the scroller itself. Under a finger it appears while the content moves
	and fades after; with a mouse or a keyboard it is there all along. Either way
	it can be dragged while it is there. -->
<div style="height: 100%; overflow-y: auto" {@attach scrollbar()}>
	<ListGroup>
		{#each stops as stop (stop.name)}<ListItem label={stop.name} />{/each}
	</ListGroup>
</div>

<!-- Across as well as down: a row's runs along its foot. -->
<div style="display: flex; overflow-x: auto" {@attach scrollbar({ orientation: 'horizontal' })}>
	{#each stops as stop (stop.name)}<Tag>{stop.name}</Tag>{/each}
</div>
