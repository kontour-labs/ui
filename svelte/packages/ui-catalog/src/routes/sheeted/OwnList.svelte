<!-- A component of its own, because `sheetHeaderRoom()` asks which sheet it is in. -->
<script lang="ts">
	import { SheetHeader, sheetHeaderRoom } from '@kontour-labs/ui';

	let { how }: { how: string | null } = $props();
	const room = sheetHeaderRoom();
</script>

<div class="own" data-how={how} {@attach how === 'none' ? undefined : room}>
	{#if how !== 'headless'}<SheetHeader label="Perth Underground" onBack={() => {}} />{/if}
	{#each { length: 40 }, at (at)}<div class="stop">Stop {at}</div>{/each}
</div>

<style>
	.own {
		flex: 1;
		min-height: 0;
		overflow-y: auto;
	}
	.own[data-how='sticky'] > :global([data-k-sheet-header]) {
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
