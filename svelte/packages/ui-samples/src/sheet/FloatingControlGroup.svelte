<script lang="ts">
	import { BottomSheet, ControlGroup, FloatingControl, IconButton, SheetDetent, SheetState } from '@kontour-labs/ui';
	import { IconCurrentLocation, IconStack2 } from '@tabler/icons-svelte-runes';
	import { openLayers, recentre } from './stand-ins.ts'; // not shown
	import StopRows from './stop-rows.svelte'; // not shown

	const sheet = new SheetState({ detents: [SheetDetent.half, SheetDetent.full] });
</script>

<BottomSheet state={sheet} paneTitle="Stops">
	{#snippet floatingControls()}
		<ControlGroup>
			<FloatingControl atFullHeight="beside">
				<IconButton icon={IconStack2} aria-label="Layers" variant="secondary" onclick={openLayers} />
			</FloatingControl>
			<FloatingControl atFullHeight="beside">
				<IconButton icon={IconCurrentLocation} aria-label="Recentre" variant="secondary" onclick={recentre} />
			</FloatingControl>
		</ControlGroup>
	{/snippet}
	<StopRows />
</BottomSheet>
