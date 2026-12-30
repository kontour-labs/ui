<!-- A component of its own, because `sheetHeaderRoom()` asks which sheet it is in. -->
<script lang="ts">
	import { SheetHeader, sheetHeaderRoom } from '@kontour-labs/ui';

	let { how }: { how: string | null } = $props();
	const room = sheetHeaderRoom();
	const own = $derived(!how?.startsWith('sheet'));
</script>

<!-- `sheet` and `sheet-sticky` leave the scrolling to the sheet, and `below` has a row above the header. -->
<div class={own ? 'own' : 'whole'} data-how={how} {@attach how === 'none' || !own ? undefined : room}>
	{#if how === 'below'}<div class="stop">Before</div>{/if}
	{#if how !== 'headless'}<SheetHeader label="Perth Underground" onBack={() => {}} />{/if}
	{#each { length: 40 }, at (at)}<div class="stop">Stop {at}</div>{/each}
</div>

<style>
	.own {
		flex: 1;
		min-height: 0;
		overflow-y: auto;
	}
	[data-how$='sticky'] > :global([data-k-sheet-header]) {
		position: sticky;
		top: 0;
		z-index: 1;
		background: blue;
	}
	.stop {
		height: 56px;
		background: red;
	}
</style>
