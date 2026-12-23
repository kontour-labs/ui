<script lang="ts">
	import { ListItem, SwipeToDismiss } from '@kontour-labs/ui';
	import { IconTrash } from '@tabler/icons-svelte-runes';
	import { remove, stops } from './stand-ins.ts'; // not shown
	const stop = stops[0]!; // not shown
</script>

<SwipeToDismiss label="Remove" icon={IconTrash} onDismissRequest={() => remove(stop.name)}>
	<ListItem label={stop.name} supporting="{stop.routes} routes" />
</SwipeToDismiss>
