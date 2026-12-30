<script lang="ts">
	import { ScrollArrows, Tag } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _, onactivate: __, class: className, style }: SpecimenProps = $props();
</script>

<!-- As it is with no pointer on it: only the row, for the arrows are a mouse's. -->
<ScrollArrows class={className} style="width: 240px; {style}">
	<!-- svelte-ignore a11y_no_noninteractive_tabindex -->
	<div tabindex="0" role="region" aria-label="Routes" style="display: flex; gap: var(--k-spacing-xs); overflow-x: auto; scrollbar-width: none">
		{#each { length: 12 }, index (index)}<Tag style="flex: none">Route {index + 1}</Tag>{/each}
	</div>
</ScrollArrows>
