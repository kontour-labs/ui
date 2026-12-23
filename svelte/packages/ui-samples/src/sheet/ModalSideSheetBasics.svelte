<script lang="ts">
	import { Button, ModalSideSheet, SheetHeader, Text } from '@kontour-labs/ui';

	let open = $state(false);
</script>

<Button onclick={() => (open = true)}>Filters</Button>

<!-- Given a back arrow, the sheet becomes a second level rather than a dead
     end: the filters open, and closing them returns to the list. -->
<ModalSideSheet bind:visible={open} side="end" onBack={() => (open = false)} paneTitle="Filters">
	<SheetHeader label="Filters" />
	<div style="padding-inline: var(--k-spacing-md)">
		<Text>Only show routes that run in the next hour</Text>
	</div>
</ModalSideSheet>
