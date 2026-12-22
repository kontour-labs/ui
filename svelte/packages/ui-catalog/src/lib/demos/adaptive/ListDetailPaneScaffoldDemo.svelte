<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [choice('Focus', ['list', 'detail']), flag('Resizable'), choice('Back', ['predictive', 'swipe'])];
</script>

<script lang="ts">
	import { groupPosition, ListDetailPaneScaffold, ListItem, provideBackStyle, type BackStyle, type PaneFocus } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';
	import AdaptiveFrame from './AdaptiveFrame.svelte';
	import StopPane from './StopPane.svelte';

	let { values }: { values: KnobValues } = $props();
	provideBackStyle(() => values['Back'] as BackStyle);

	const stops = [
		'Perth Underground', 'Elizabeth Quay', 'Perth Busport', 'McIver', 'Claisebrook', 'East Perth', 'Mount Lawley', 'Maylands', 'Meltham', 'Bayswater',
	];
	// The knob sets the pane, and a stop in the list still goes to it.
	let focus = $derived(values['Focus'] as PaneFocus);
	let selected = $state(1);
</script>

<AdaptiveFrame>
	<ListDetailPaneScaffold {focus} onBack={() => (focus = 'list')} resizable={values['Resizable'] === true}>
		{#snippet list()}
			<div class="list">
				{#each stops as stop, index (stop)}
					<ListItem
						label={stop}
						selected={index === selected}
						position={groupPosition(index, stops.length)}
						onclick={() => {
							selected = index;
							focus = 'detail';
						}}
					/>
				{/each}
			</div>
		{/snippet}
		{#snippet detail()}<StopPane name={stops[selected]!} />{/snippet}
	</ListDetailPaneScaffold>
</AdaptiveFrame>

<style>
	.list {
		display: grid;
		gap: var(--k-list-item-spacing);
	}
</style>
