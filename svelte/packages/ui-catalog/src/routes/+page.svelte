<script lang="ts">
	import { groupPosition, ListItem, Text } from '@kontour-labs/ui';
	import { registry } from '#lib/registry.ts';
</script>

<svelte:head><title>Kontour UI for Svelte</title></svelte:head>

<main>
	<Text as="h1" textStyle="headlineMedium">Kontour UI for Svelte</Text>
	<nav aria-label="Components">
		{#each registry as demo, index (demo.slug)}
			<ListItem label={demo.name} href="/components/{demo.slug}" position={groupPosition(index, registry.length)} />
		{/each}
	</nav>
</main>

<style>
	main {
		display: grid;
		gap: var(--k-spacing-lg);
		max-width: 560px;
		margin: 0 auto;
		padding: var(--k-spacing-xl) var(--k-spacing-md);
	}
	nav {
		display: grid;
		gap: var(--k-list-item-spacing);
	}
</style>
