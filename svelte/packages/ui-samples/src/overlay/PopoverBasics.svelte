<script lang="ts">
	import { IconButton, Popover, Text } from '@kontour-labs/ui';
	import { IconInfoCircle } from '@tabler/icons-svelte-runes';

	let open = $state(false);
</script>

<!-- It points at the element it is written in, so both live in one `<span>`. -->
<span>
	<IconButton icon={IconInfoCircle} aria-label="About this route" aria-expanded={open} onclick={() => (open = !open)} />
	<Popover bind:visible={open} title="Route 950">
		<Text textStyle="bodySmall" colour="contentMuted">
			Runs every 15 minutes until 11pm, then every 30 minutes overnight.
		</Text>
	</Popover>
</span>
