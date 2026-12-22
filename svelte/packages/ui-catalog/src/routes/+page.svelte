<script lang="ts">
	import { groupPosition, ListItem, Text } from '@kontour-labs/ui';
	import { registry } from '#lib/registry.ts';

	const areas = [...new Set(registry.map((it) => it.area))]
		.sort()
		.map((area) => ({ area, demos: registry.filter((it) => it.area === area) }));
</script>

<svelte:head><title>Kontour UI for Svelte</title></svelte:head>

<main>
	<Text as="h1" textStyle="headlineMedium">Kontour UI for Svelte</Text>
	{#each areas as { area, demos } (area)}
		<nav aria-labelledby="area-{area}">
			<Text as="h2" id="area-{area}" textStyle="titleSmall" colour="contentMuted">{area[0]?.toUpperCase()}{area.slice(1)}</Text>
			{#each demos as demo, index (demo.slug)}
				<ListItem label={demo.name} href="/components/{demo.slug}" position={groupPosition(index, demos.length)} />
			{/each}
		</nav>
	{/each}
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
