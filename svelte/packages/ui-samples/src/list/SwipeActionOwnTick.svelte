<script lang="ts">
	import { ListItem, SwipeActions } from '@kontour-labs/ui';
	import { IconPin, IconTrash } from '@tabler/icons-svelte-runes';
	import { pin, remove, stops } from './stand-ins.ts'; // not shown
	const stop = stops[0]!; // not shown
</script>

<SwipeActions
	end={[
		// Undone from the toast it raises, so it runs as the row arrives.
		{
			label: 'Remove',
			icon: IconTrash,
			onAction: () => remove(stop.name),
			background: 'danger.solid',
			fullSwipeConfirmation: false,
			tapConfirmation: false,
		},
		{ label: 'Pin', icon: IconPin, onAction: () => pin(stop.name), background: 'accent.solid' },
	]}
>
	<ListItem label={stop.name} supporting="{stop.routes} routes" />
</SwipeActions>
