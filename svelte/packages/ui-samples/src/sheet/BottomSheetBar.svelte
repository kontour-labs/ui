<script lang="ts">
	import { BottomSheet, SearchField, SheetDetent, SheetState } from '@kontour-labs/ui';

	// No `hidden`, so there is nowhere to be swiped away to.
	const sheet = new SheetState({ detents: [SheetDetent.height('bar', 64), SheetDetent.half] });
	let query = $state('');
</script>

<BottomSheet state={sheet} paneTitle="Search">
	<SearchField bind:value={query} placeholder="Search stops" aria-label="Search stops" />
</BottomSheet>
