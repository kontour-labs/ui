<!--
A sheet between two sizes that holds a list put in order by hand, and a part pinned
to its foot that another takes the place of. With `?nested`, a modal sheet is opened
from inside it. With `?headed`, it is a page of its own: a bar with a picture, stuck
to the top of a long list. With `?room`, a list that scrolls by itself has a header first
in it, which has room above for its buttons unless that is `none`, and sticks if it is `sticky`. With `sheet` or `sheet-sticky` it is the sheet that scrolls.
-->
<script lang="ts">
	import { BottomSheet, Button, IconButton, ListItem, ModalBottomSheet, ReorderableItem, ReorderableState, SheetDetent, SheetPart, SheetState, TopBar } from '@kontour-labs/ui';
	import { IconGripVertical, IconStar } from '@tabler/icons-svelte-runes';
	import { page } from '$app/state';
	import OwnList from './OwnList.svelte';

	const sheet = new SheetState({ initialDetent: SheetDetent.half, detents: [SheetDetent.half, SheetDetent.expanded] });
	let stops = $state(['Perth', 'Leederville', 'Glendalough', 'Stirling']);
	const reorder = new ReorderableState({ onMove: (from, to) => stops.splice(to, 0, ...stops.splice(from, 1)) });
	let searching = $state(false);
	let sorting = $state(true);
	let nested = $state(false);
</script>

<svelte:head><title>Sheeted · kui for Svelte</title></svelte:head>

<main>
	<Button onclick={() => (searching = !searching)}>Swap</Button>
	<Button onclick={() => (sorting = !sorting)}>Sort</Button>
</main>
<BottomSheet state={sheet} paneTitle="Stops">
	{#if page.url.searchParams.has('headed')}
		<TopBar label="Perth depot" barStyle="hero">
			{#snippet image()}<img alt="" width="600" height="300" style="width: 100%; height: 100%; object-fit: cover" src="data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='600' height='300'%3E%3Crect width='600' height='300' fill='teal'/%3E%3C/svg%3E" />{/snippet}
			{#snippet actions()}<IconButton icon={IconStar} aria-label="Save the depot" />{/snippet}
		</TopBar>
		{#each { length: 40 }, at (at)}<ListItem label="Bus {at}" />{/each}
	{/if}
	{#if page.url.searchParams.has('room')}<OwnList how={page.url.searchParams.get('room')} />{/if}
	{#if page.url.searchParams.has('nested')}
		<Button onclick={() => (nested = true)}>Rename</Button>
		<ModalBottomSheet bind:visible={nested} paneTitle="Rename"><div style="height: 300px">Name</div></ModalBottomSheet>
	{/if}
	{#each stops as stop, index (stop)}
		<ReorderableItem state={reorder} {index} itemCount={stops.length} handleIcon={sorting ? IconGripVertical : undefined} start={page.url.searchParams.has('hold') ? 'longPress' : 'auto'}>
			<ListItem label={stop}>
				{#snippet trailing()}<IconButton icon={IconStar} aria-label="Save {stop}" />{/snippet}
			</ListItem>
		</ReorderableItem>
	{/each}
	{#if searching}
		<SheetPart pin="bottom">Search</SheetPart>
	{:else}
		<SheetPart pin="bottom">Home</SheetPart>
	{/if}
</BottomSheet>
