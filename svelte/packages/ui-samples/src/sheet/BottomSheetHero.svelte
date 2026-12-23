<script lang="ts">
	import { BottomSheet, SheetDetent, SheetState, TopBar } from '@kontour-labs/ui';
	import { back, photo } from './stand-ins.ts'; // not shown
	import StopRows from './stop-rows.svelte'; // not shown

	const sheet = new SheetState({ detents: [SheetDetent.half, SheetDetent.expanded] });
</script>

<BottomSheet state={sheet} dragHandleFloats paneTitle="Kings Park">
	<TopBar barStyle="hero" label="Kings Park" onBack={back}>
		{#snippet image()}<img src={photo} alt="" />{/snippet}
	</TopBar>
	<div style="padding-bottom: var(--k-sheet-bottom)"><StopRows /></div>
</BottomSheet>
