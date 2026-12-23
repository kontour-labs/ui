<script lang="ts">
	import { fabHeights, FloatingActionButton, groupPosition, ListItem, Scaffold, TopBar } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';
	import { add, openStop, stops } from './stand-ins.ts'; // not shown
</script>

<Scaffold>
	{#snippet topBar()}<TopBar label="Favourites" />{/snippet}
	{#snippet floatingActionButton()}
		<FloatingActionButton icon={IconStar} aria-label="Add a favourite" onclick={add} />
	{/snippet}

	<!-- The page is laid out clear of the bars and the window's edges, not of the
		button, so the list adds the button's room under its last row: its height,
		over its margin. -->
	<div class="stops" style:padding-bottom="{fabHeights.medium + 16}px">
		{#each stops as stop, index (stop.name)}
			<ListItem
				label={stop.name}
				position={groupPosition(index, stops.length)}
				onclick={() => openStop(stop.name)}
			/>
		{/each}
	</div>
</Scaffold>

<style>
	.stops {
		display: grid;
		gap: var(--k-list-item-spacing);
		padding-inline: var(--k-spacing-md);
	}
</style>
