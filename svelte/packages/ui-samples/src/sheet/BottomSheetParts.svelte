<script lang="ts">
	import { BottomSheet, SheetDetent, SheetHeader, SheetPart, sheetPeekAnchor, SheetState } from '@kontour-labs/ui';
	import Departures from './stop-rows.svelte'; // not shown

	const sheet = new SheetState({ detents: [SheetDetent.peek(140), SheetDetent.half] });
</script>

<BottomSheet state={sheet} paneTitle="Perth Underground">
	<SheetPart>
		<SheetHeader label="Perth Underground" {@attach sheetPeekAnchor(sheet)} />
	</SheetPart>
	<SheetPart from={SheetDetent.half}><Departures /></SheetPart>
</BottomSheet>
