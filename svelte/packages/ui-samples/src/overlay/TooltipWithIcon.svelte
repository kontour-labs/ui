<script lang="ts">
	import { Button, Icon, tooltip } from '@kontour-labs/ui';
	import { IconCurrentLocation } from '@tabler/icons-svelte-runes';
</script>

{#snippet hint()}
	<Icon icon={IconCurrentLocation} />Bring the map back to you
{/snippet}

<Button {@attach tooltip(hint)}>Recentre</Button>
