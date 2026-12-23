<script lang="ts">
	import { Icon, ListGroup, ListItem, Scaffold, TopBar } from '@kontour-labs/ui';
	import { IconBus } from '@tabler/icons-svelte-runes';
	import { stops } from './stand-ins.ts'; // not shown
</script>

<!-- The page scrolls, not a box in it. The scaffold keeps it clear of the bar,
     and the rows scroll under the bar as they go. -->
<Scaffold>
	{#snippet topBar()}<TopBar label="Stops" />{/snippet}
	<main>
		<ListGroup>
			{#each stops as stop (stop.id)}
				<ListItem label={stop.name} supporting="{stop.routes} routes" href="/stops/{stop.id}">
					{#snippet leading()}<Icon icon={IconBus} />{/snippet}
				</ListItem>
			{/each}
		</ListGroup>
	</main>
</Scaffold>

<style>
	main {
		/* The page's margin. The bar's height is already kept clear. */
		padding: 0 var(--k-spacing-md) var(--k-spacing-xl);
	}
</style>
