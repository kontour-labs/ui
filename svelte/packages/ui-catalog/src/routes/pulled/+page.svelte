<!--
A page of nothing but a list that is pulled down to refresh, each of its rows
swiped, and scrolled by the document, as a phone's is. `?sheet` has it in a sheet
instead. `?dir=rtl` turns it round, `?actions=` is how many each row has, and
`?busy` never finishes refreshing.
-->
<script lang="ts">
	import { ListGroup, ListItem, ModalBottomSheet, PullToRefresh, SwipeActions, type SwipeAction } from '@kontour-labs/ui';
	import { IconArchive, IconPin, IconStar, IconTrash } from '@tabler/icons-svelte-runes';
	import { untrack } from 'svelte';
	import { page } from '$app/state';

	const asked = $derived(page.url.searchParams);
	let refreshing = $state(untrack(() => asked.has('busy')));
	let times = $state(0);
	let said = $state('');
	let gone = $state<number[]>([]);
	const rows = $derived(Array.from({ length: 30 }, (_, index) => index + 1).filter((row) => !gone.includes(row)));

	function refresh() {
		times++;
		refreshing = true;
		setTimeout(() => (refreshing = asked.has('busy')), 600);
	}
	const actions = (row: number): SwipeAction[] =>
		[
			{ label: 'Remove', icon: IconTrash, containerColour: 'danger.solid' as const, onAction: () => gone.push(row) },
			{ label: 'Archive', icon: IconArchive, containerColour: 'warning.solid' as const, onAction: () => (said = `Archived ${row}`) },
			{ label: 'Pin', icon: IconPin, containerColour: 'accent.solid' as const, onAction: () => (said = `Pinned ${row}`) },
			{ label: 'Star', icon: IconStar, containerColour: 'success.solid' as const, onAction: () => (said = `Starred ${row}`) },
		].slice(0, Number(asked.get('actions') ?? 2));
</script>

<svelte:head><title>Departures · kui for Svelte</title></svelte:head>

{#snippet list()}
	<PullToRefresh {refreshing} onRefresh={refresh}>
		<ListGroup>
			{#each rows as row (row)}
				<SwipeActions end={actions(row)}>
					<ListItem label="Departure {row}" supporting="Joondalup" onclick={() => (said = `Opened ${row}`)} />
				</SwipeActions>
			{/each}
		</ListGroup>
	</PullToRefresh>
{/snippet}

<main dir={asked.get('dir') as 'rtl' | null}>
	{#if asked.has('sheet')}
		<ModalBottomSheet visible onDismissRequest={() => (said = 'Dismissed')} aria-label="Departures">{@render list()}</ModalBottomSheet>
	{:else}
		{@render list()}
	{/if}
	<output data-times={times}>{said}</output>
</main>

<style>
	output {
		position: fixed;
		inset-block-end: 0;
	}
</style>
