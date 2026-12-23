<script lang="ts">
	import { BottomSheet, IconButton, SearchField, SheetDetent, SheetPart, SheetState } from '@kontour-labs/ui';
	import { IconUser } from '@tabler/icons-svelte-runes';
	import StopRows from './stop-rows.svelte'; // not shown

	const sheet = new SheetState({ detents: [SheetDetent.parts(), SheetDetent.half, SheetDetent.expanded] });
	let query = $state('');
</script>

<BottomSheet state={sheet} paneTitle="Stops">
	<!-- At the foot of what the sheet shows, whatever it is doing, as a
	     navigation bar is, with the sheet's inset round it and the list
	     fading out under it. Collapsed, it is all there is: the search, and
	     the account beside it. -->
	<SheetPart pin="bottom">
		<div class="bar">
			<SearchField bind:value={query} placeholder="Search stops" aria-label="Search stops" style="flex: 1" />
			<IconButton icon={IconUser} aria-label="Account" />
		</div>
	</SheetPart>
	<div class="list"><StopRows /></div>
</BottomSheet>

<style>
	.bar {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xs);
	}
	/* The bottom ends above the bar, so the last row scrolls out from behind
	   it. At the sides, the sheet's inset, the same as the field's. */
	.list {
		padding: var(--k-sheet-top) var(--k-spacing-md) var(--k-sheet-bottom);
	}
</style>
