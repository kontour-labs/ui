<script lang="ts">
	import { BottomSheet, Button, FloatingControl, IconButton, SheetDetent, SheetState } from '@kontour-labs/ui';
	import { IconCurrentLocation, IconStack2 } from '@tabler/icons-svelte-runes';
	import { openLayers, openStop, recentre } from './stand-ins.ts'; // not shown
	import StopRows from './stop-rows.svelte'; // not shown

	const sheet = new SheetState({
		detents: [SheetDetent.hidden, SheetDetent.half, SheetDetent.full],
		initialDetent: SheetDetent.half,
	});
</script>

<BottomSheet state={sheet} paneTitle="Stops">
	{#snippet floatingControls()}
		<!-- What the sheet is showing: into its top when it is full. -->
		<FloatingControl atFullHeight="top">
			<Button variant="secondary" onclick={() => openStop('Perth Underground')}>Live · 2 min</Button>
		</FloatingControl>
		<span style="flex: 1"></span>
		<!-- Still at hand when it is full: beside the sheet where there is room,
		     at its foot where there isn't. -->
		<FloatingControl atFullHeight="beside">
			<IconButton icon={IconStack2} aria-label="Layers" variant="secondary" onclick={openLayers} />
			<IconButton icon={IconCurrentLocation} aria-label="Recentre" variant="secondary" onclick={recentre} />
		</FloatingControl>
	{/snippet}

	<!-- It grows by the buttons, once they are there, so the last stop scrolls
	     up from behind them. -->
	<div style="padding-bottom: var(--k-sheet-bottom)"><StopRows /></div>
</BottomSheet>
