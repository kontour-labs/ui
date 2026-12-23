<script lang="ts">
	import { atVisibleFoot, BottomSheet, FloatingActionButton, SheetDetent, SheetState } from '@kontour-labs/ui';
	import { IconPlus } from '@tabler/icons-svelte-runes';
	import { addStop } from './stand-ins.ts'; // not shown
	import StopRows from './stop-rows.svelte'; // not shown

	const sheet = new SheetState({ detents: [SheetDetent.half, SheetDetent.expanded] });
</script>

<BottomSheet state={sheet} scrollExpands={false} paneTitle="Stops">
	<div class="list"><StopRows /></div>
	<div class="add" {@attach atVisibleFoot(sheet)}>
		<FloatingActionButton icon={IconPlus} aria-label="Add a stop" onclick={addStop} />
	</div>
</BottomSheet>

<style>
	.list {
		padding-bottom: var(--k-sheet-bottom);
	}
	.add {
		position: absolute;
		right: var(--k-spacing-md);
		bottom: calc(var(--k-sheet-bottom) + var(--k-spacing-md));
	}
</style>
