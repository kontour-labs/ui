<script lang="ts">
	import { BottomSheet, SearchField, SheetDetent, SheetPart, SheetState } from '@kontour-labs/ui';
	import StopRows from './stop-rows.svelte'; // not shown

	const sheet = new SheetState({
		detents: [SheetDetent.parts(), SheetDetent.half, SheetDetent.expanded],
		initialDetent: SheetDetent.half,
	});
	let query = $state('');
</script>

<BottomSheet state={sheet} paneTitle="Places">
	<!-- Under the handle, out of the scroll: the list starts below it and
	     scrolls up under it, fading as it goes. -->
	<SheetPart pin="top" style="padding-inline: var(--k-spacing-md)">
		<SearchField bind:value={query} placeholder="Search places" aria-label="Search places" />
	</SheetPart>
	<div class="list"><StopRows /></div>
</BottomSheet>

<style>
	.list {
		padding: var(--k-sheet-top) var(--k-spacing-md) var(--k-sheet-bottom);
	}
</style>
