<script lang="ts">
	import { BottomSheet, DragHandle, SheetDetent, SheetHeader, sheetPeekAnchor, SheetState } from '@kontour-labs/ui';
	import Departures from './stop-rows.svelte'; // not shown

	const sheet = new SheetState({ detents: [SheetDetent.peek(140), SheetDetent.expanded] });
</script>

<!-- Every sheet draws one already. Pass `dragHandle` only to replace it, or
     `null` to take it away: a sheet with `draggable={false}` should not
     advertise a gesture it does not have. -->
<BottomSheet state={sheet} paneTitle="Perth Underground">
	{#snippet dragHandle()}<DragHandle />{/snippet}
	<SheetHeader label="Perth Underground" {@attach sheetPeekAnchor(sheet)} />
	<Departures />
</BottomSheet>
