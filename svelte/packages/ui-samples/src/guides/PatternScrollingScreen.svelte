<script lang="ts">
	import { groupPosition, Icon, ListItem, Scaffold, TopBar } from '@kontour-labs/ui';
	import { IconBus } from '@tabler/icons-svelte-runes';
	import { stops } from './stand-ins.ts'; // not shown
</script>

<!-- The page scrolls, not a box in it. The scaffold keeps it clear of the bar,
     and the rows scroll under the bar as they go. -->
<Scaffold>
	{#snippet topBar()}<TopBar label="Stops" />{/snippet}
	<main>
		{#each stops as stop, index (stop.id)}
			<ListItem label={stop.name} supporting="{stop.routes} routes" href="/stops/{stop.id}" position={groupPosition(index, stops.length)}>
				{#snippet leading()}<Icon icon={IconBus} />{/snippet}
			</ListItem>
		{/each}
	</main>
</Scaffold>

<style>
	main {
		display: grid;
		gap: var(--k-list-item-spacing);
		/* The page's margin. The bar's height is already kept clear. */
		padding: 0 var(--k-spacing-md) var(--k-spacing-xl);
	}
</style>
