<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Marker', ['underline', 'pill', 'fixed', 'leading']),
		flag('Wide', false),
		flag('Right to left', false),
		flag('Hide the chosen one', false),
	];
</script>

<script lang="ts">
	import { selectionIndicatorItem, SelectionIndicatorBox, Text, type IndicatorSizing } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let current = $state('departures');

	const tabs = { departures: 'Departures', map: 'Route map', alerts: 'Alerts' };
	const sizings: Record<string, IndicatorSizing> = {
		underline: { edge: 'bottom', thickness: 3, inset: 12 },
		leading: { edge: 'start', thickness: 3 },
		pill: { inset: { horizontal: 4, vertical: 2 } },
		fixed: { width: 56, height: 28 },
	};
	const marker = $derived(String(values['Marker']));
	const solid = $derived(marker === 'underline' || marker === 'leading');
</script>

<div style:width={values['Wide'] ? '100%' : undefined} dir={values['Right to left'] ? 'rtl' : undefined}>
	<SelectionIndicatorBox sizing={sizings[marker]!}>
		{#snippet indicator()}
			<div class="marker" style:background-color="var(--k-colour-accent-{solid ? 'solid' : 'container'})"></div>
		{/snippet}
		<div class="tabs" role="tablist">
			{#each Object.entries(tabs) as [id, label] (id)}
				{#if !(values['Hide the chosen one'] && id === current)}
					<button
						role="tab"
						aria-selected={id === current}
						onclick={() => (current = id)}
						{...selectionIndicatorItem(id, id === current)}
						data-k-indicator-leans
					>
						<Text textStyle="labelMedium">{label}</Text>
					</button>
				{/if}
			{/each}
		</div>
	</SelectionIndicatorBox>
</div>

<style>
	.marker {
		border-radius: var(--k-shape-pill);
	}
	.tabs {
		display: flex;
	}
	.tabs > button {
		flex: 1 1 auto;
		padding: 16px;
		border: 0;
		background: none;
		color: inherit;
		font: inherit;
		cursor: pointer;
	}
	.tabs > button:active {
		scale: 0.9;
	}
</style>
