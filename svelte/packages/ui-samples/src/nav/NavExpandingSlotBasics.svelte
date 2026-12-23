<script lang="ts">
	import { Icon, NavExpandingSlot, Surface, Text } from '@kontour-labs/ui';
	import { IconFilter } from '@tabler/icons-svelte-runes';

	let open = $state(false);
</script>

<!-- The same pill-and-panel with something other than a search in it. -->
<NavExpandingSlot bind:expanded={open}>
	<Icon icon={IconFilter} />
	Filters
	{#snippet expandedContent()}
		<Surface shape="panel" style="padding: var(--k-spacing-md)"><Text>Filters go here</Text></Surface>
	{/snippet}
</NavExpandingSlot>
