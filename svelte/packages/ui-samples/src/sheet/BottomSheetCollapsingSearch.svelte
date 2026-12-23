<script lang="ts">
	import { BottomSheet, SearchField, SheetDetent, SheetPart, SheetState } from '@kontour-labs/ui';
	import StopRows from './stop-rows.svelte'; // not shown

	const sheet = new SheetState({
		detents: [SheetDetent.parts(), SheetDetent.half, SheetDetent.expanded],
		initialDetent: SheetDetent.half,
	});
	let query = $state('');
</script>

<BottomSheet state={sheet} paneTitle="Stops">
	<div class="list">
		<!-- The head of the list, scrolling with it. Collapse the sheet and it is
		     carried to the top while the stops fade away, from wherever it had
		     scrolled to, and what was typed in it stays. -->
		<SheetPart pin="collapsed">
			<SearchField bind:value={query} placeholder="Search stops" aria-label="Search stops" />
		</SheetPart>
		<StopRows />
	</div>
</BottomSheet>

<style>
	.list {
		padding: var(--k-sheet-top) var(--k-spacing-md) var(--k-sheet-bottom);
	}
</style>
