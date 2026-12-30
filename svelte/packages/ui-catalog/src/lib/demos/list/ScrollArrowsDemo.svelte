<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Words under each', true)];
</script>

<script lang="ts">
	import { ScrollArrows, scrollArrowAnchor, Text } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
</script>

<ScrollArrows style="width: 100%">
	<!-- svelte-ignore a11y_no_noninteractive_tabindex -->
	<div class="row" role="region" aria-label="Platforms" tabindex="0">
		{#each { length: 12 }, index (index)}
			<div class="stop">
				<div class="picture" {@attach scrollArrowAnchor()}><Text style="title-medium">{index + 1}</Text></div>
				{#if values['Words under each']}<Text style="body-small">Platform {index + 1}</Text>{/if}
			</div>
		{/each}
	</div>
</ScrollArrows>

<style>
	.row {
		display: flex;
		gap: var(--k-spacing-sm);
		overflow-x: auto;
		scrollbar-width: none;
	}
	.stop {
		display: grid;
		flex: none;
		gap: var(--k-spacing-xs);
	}
	.picture {
		display: grid;
		place-items: center;
		width: 120px;
		height: 80px;
		border-radius: var(--k-shape-medium);
		background: var(--k-colour-surface-sunken);
	}
</style>
