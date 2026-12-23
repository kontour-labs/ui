<script lang="ts">
	import { IconButton } from '@kontour-labs/ui';
	import { IconChevronDown } from '@tabler/icons-svelte-runes';

	let expanded = $state(false);
</script>

<IconButton
	icon={IconChevronDown}
	aria-label={expanded ? 'Collapse' : 'Expand'}
	onclick={() => (expanded = !expanded)}
	rotation={expanded ? 180 : 0}
/>
