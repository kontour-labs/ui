<script lang="ts">
	import { IconToggleButton } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';

	let favourite = $state(false);
</script>

<IconToggleButton icon={IconStar} aria-label="Favourite" bind:checked={favourite} />
