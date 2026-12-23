<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [choice('Scroller', ['Column', 'Grid', 'Row', 'Its own'], 'Column'), flag('Always visible', true)];
</script>

<script lang="ts">
	import { Scrollbar, scrollbar, Text } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const alwaysVisible = $derived(values['Always visible'] === true);
	const kind = $derived(values['Scroller'] as string);
	let scroller = $state<HTMLElement>();
</script>

<!-- svelte-ignore a11y_no_noninteractive_tabindex -->
{#if kind === 'Row'}
	<div class="row" role="region" aria-label="Routes" tabindex="0" {@attach scrollbar({ orientation: 'horizontal', alwaysVisible })}>
		{#each { length: 30 }, index (index)}<Text>Route {index + 1}</Text>{/each}
	</div>
{:else if kind === 'Its own'}
	<div class="beside">
		<div class="box" bind:this={scroller} role="region" aria-label="Departures" tabindex="0">
			{#each { length: 40 }, index (index)}<Text>Departure {index + 1}</Text>{/each}
		</div>
		<Scrollbar {scroller} {alwaysVisible} />
	</div>
{:else}
	<div class={['box', kind === 'Grid' && 'grid']} role="region" aria-label="Departures" tabindex="0" {@attach scrollbar({ alwaysVisible })}>
		{#each { length: kind === 'Grid' ? 90 : 40 }, index (index)}<Text>Departure {index + 1}</Text>{/each}
	</div>
{/if}

<style>
	.box {
		width: 100%;
		height: 160px;
		overflow-y: auto;
	}
	.grid {
		display: grid;
		grid-template-columns: repeat(3, 1fr);
	}
	.row {
		display: flex;
		gap: var(--k-spacing-md);
		width: 100%;
		height: 64px;
		overflow-x: auto;
		white-space: nowrap;
	}
	.row > :global(*) {
		flex: none;
	}
	.beside {
		position: relative;
		width: 100%;
	}
</style>
