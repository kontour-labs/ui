<script lang="ts" module>
	import { choice } from '../../knobs.ts';

	export const knobs = [choice('Intensity', ['×0.5', 'Default', '×1.5'], 'Default')];
</script>

<script lang="ts">
	import { atmosphere, Button, Text } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const intensity = $derived(values['Intensity'] === '×0.5' ? 0.5 : values['Intensity'] === '×1.5' ? 1.5 : 1);
</script>

<div class="opening" style={atmosphere({ intensity })}>
	<Text textStyle="headlineSmall">Every line, one map</Text>
	<Text colour="contentMuted">Trains, buses and ferries across the city, planned in one go.</Text>
	<Button size="small" onclick={() => {}}>Plan a trip</Button>
</div>

<style>
	.opening {
		display: flex;
		flex-direction: column;
		align-items: flex-start;
		justify-content: center;
		gap: var(--k-spacing-sm);
		box-sizing: border-box;
		width: 100%;
		min-height: 240px;
		padding: var(--k-spacing-lg);
		border-radius: var(--k-shape-large);
		corner-shape: var(--k-corner-shape);
	}
</style>
