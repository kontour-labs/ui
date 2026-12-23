<script lang="ts">
	import { Scrollbar, Text } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _, onactivate: __, class: className, style }: SpecimenProps = $props();
	let scroller = $state<HTMLElement>();
</script>

<!-- Always there, or there would be no picture of it under a finger. The margin keeps the thumb off the words. -->
<div class={className} style="position: relative; width: max-content; height: 96px; {style}">
	<!-- svelte-ignore a11y_no_noninteractive_tabindex -->
	<div bind:this={scroller} tabindex="0" role="region" aria-label="Stops" style="height: 100%; overflow-y: auto; padding-inline-end: var(--k-spacing-md)">
		{#each { length: 12 }, index (index)}<Text>Stop {index + 1}</Text>{/each}
	</div>
	<Scrollbar {scroller} alwaysVisible />
</div>
