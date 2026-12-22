<!-- Every page, by family, for the rail beside the page and the one that a phone opens. -->
<script lang="ts">
	import site from 'virtual:kontour-docs/site';
	import { NavGroup, NavItem, NavSection } from '@kontour-labs/ui';
	import { base } from '#content/site-address.ts';

	/** `path` is the page being read. */
	let { path }: { path: string | undefined } = $props();

	/** The families that the reader has opened or closed, which wins over the one they are in being open. */
	let chosen = $state<Record<string, boolean>>({});
	const current = $derived(path ? site.pages[path]?.family : undefined);
	$effect(() => {
		// A family that has just been come into is open, whatever was done to it before.
		if (current) delete chosen[current];
	});
	const label = (page: string) => site.pages[page]!.label;
</script>

{#snippet row(page: string, name: string)}
	<NavItem label={name} href="{base}/{page}" match="page" selected={path === page} key={page} />
{/snippet}

{#each site.families as family (family.name)}
	{#if family.index}
		<NavGroup label={family.name} key="family:{family.name}" bind:expanded={() => chosen[family.name] ?? current === family.name, (open) => (chosen[family.name] = open)}>
			{@render row(family.index, 'Overview')}
			{#each family.pages as page (page)}{@render row(page, label(page))}{/each}
		</NavGroup>
	{:else}
		<NavSection title={family.name}>
			{#each family.pages as page (page)}{@render row(page, label(page))}{/each}
		</NavSection>
	{/if}
{/each}
