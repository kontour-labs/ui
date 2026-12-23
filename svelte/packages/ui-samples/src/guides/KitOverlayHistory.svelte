<script lang="ts">
	import { Button, ModalBottomSheet, SheetHeader } from '@kontour-labs/ui';
	import { OverlayHistory } from '@kontour-labs/ui-kit';

	const filters = new OverlayHistory('filters');
</script>

<Button onclick={() => filters.show()}>Filters</Button>

<ModalBottomSheet bind:visible={filters.visible} paneTitle="Filters">
	<SheetHeader label="Filters" />
</ModalBottomSheet>
