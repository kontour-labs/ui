<script lang="ts" module>
	import { choice } from '../../knobs.ts';

	export const knobs = [choice('Orientation', ['vertical', 'horizontal'], 'vertical')];
</script>

<script lang="ts">
	import { fadingEdges, ListGroup, ListItem, Tag } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
</script>

<!-- svelte-ignore a11y_no_noninteractive_tabindex -->
{#if values['Orientation'] === 'horizontal'}
	<div class="row" role="region" aria-label="Routes" tabindex="0" {@attach fadingEdges({ orientation: 'horizontal' })}>
		{#each { length: 20 }, index (index)}<Tag>Route {index + 1}</Tag>{/each}
	</div>
{:else}
	<div class="box" role="region" aria-label="Departures" tabindex="0" {@attach fadingEdges()}>
		<ListGroup>
			{#each { length: 10 }, index (index)}
				<ListItem label="Departure {index + 1}" supporting="Elizabeth Quay" />
			{/each}
		</ListGroup>
	</div>
{/if}

<style>
	.box {
		width: 100%;
		height: 200px;
		overflow-y: auto;
	}
	.row {
		display: flex;
		gap: var(--k-spacing-xs);
		width: 100%;
		overflow-x: auto;
	}
	.row > :global(*) {
		flex: none;
	}
</style>
