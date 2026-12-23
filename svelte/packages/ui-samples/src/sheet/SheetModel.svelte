<script lang="ts">
	import { BottomSheet, SheetDetent, SheetHeader, sheetPeekAnchor, SheetState } from '@kontour-labs/ui';
	import StopRows from './stop-rows.svelte'; // not shown

	const sheet = new SheetState({
		detents: [SheetDetent.hidden, SheetDetent.peek(140), SheetDetent.half, SheetDetent.expanded],
	});
</script>

<!-- The sheet fills what it is written in, which needs a height and a `position`. -->
<div style="position: relative; height: 100dvh">
	<div class="map" style:padding-bottom="{sheet.visibleHeight}px"></div>

	<BottomSheet state={sheet} paneTitle="Perth Underground">
		<SheetHeader label="Perth Underground" {@attach sheetPeekAnchor(sheet)} />
		<StopRows />
	</BottomSheet>
</div>
