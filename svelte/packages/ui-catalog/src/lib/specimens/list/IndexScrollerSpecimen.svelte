<script lang="ts">
	import { IndexAlphabet, indexedBy, IndexScroller, ListItem, ListSection, useTheme } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate: _, class: className, style }: SpecimenProps = $props();
	const names = ['Armadale', 'Bassendean', 'Claremont', 'Esplanade', 'Fremantle', 'Midland', 'Perth', 'Warwick'];
	const indexed = indexedBy(names, IndexAlphabet.latin, useTheme().formats, (it) => it);
	let list = $state<HTMLElement>();
</script>

<!-- svelte-ignore a11y_no_noninteractive_tabindex -->
<div class={className} style="position: relative; width: 100%; height: 200px; {style}">
	<div bind:this={list} tabindex="0" role="region" aria-label="Stops" style="display: flex; flex-direction: column; height: 100%; padding-inline-end: 20px; overflow-y: auto; box-sizing: border-box">
		{#each indexed.groups as group (group.label)}
			<ListSection title={group.label} style="flex: none">
				{#each group.items as name (name)}<ListItem label={name} />{/each}
			</ListSection>
		{/each}
	</div>
	<IndexScroller {list} sections={indexed.sections} alphabet={IndexAlphabet.latin} {disabled} />
</div>
