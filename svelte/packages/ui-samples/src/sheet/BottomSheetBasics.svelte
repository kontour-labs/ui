<script lang="ts">
	import { BottomSheet, IconButton, SheetDetent, SheetHeader, sheetPeekAnchor, SheetState } from '@kontour-labs/ui';
	import { IconCurrentLocation } from '@tabler/icons-svelte-runes';
	import Departures from './stop-rows.svelte'; // not shown
	import { recentre } from './stand-ins.ts'; // not shown

	const peek = SheetDetent.peek(140);
	const sheet = new SheetState({
		detents: [SheetDetent.hidden, peek, SheetDetent.half, SheetDetent.expanded],
		initialDetent: peek,
	});
</script>

<BottomSheet state={sheet} paneTitle="Perth Underground">
	<!-- Controls that ride up with the sheet rather than being covered by it:
	     the map's "recentre" button is the case this is for. -->
	{#snippet floatingControls()}
		<IconButton icon={IconCurrentLocation} aria-label="Recentre" variant="secondary" onclick={recentre} />
	{/snippet}

	<!-- `sheetPeekAnchor` is what makes `peek` mean "as tall as this", so the
	     peek height follows the header instead of being a number to maintain. -->
	<SheetHeader label="Perth Underground" supporting="Platform 2 · Joondalup line" {@attach sheetPeekAnchor(sheet)} />
	<Departures />
</BottomSheet>
