<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Resizable')];
</script>

<script lang="ts">
	import { Button, Stat, SupportingPaneScaffold, Text } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';
	import AdaptiveFrame from './AdaptiveFrame.svelte';

	let { values }: { values: KnobValues } = $props();
	let visible = $state(true);
</script>

<div class="demo">
	<AdaptiveFrame>
		<SupportingPaneScaffold supportingVisible={visible} onDismissSupporting={() => (visible = false)} resizable={values['Resizable'] === true} paneTitle="Conditions">
			{#snippet main()}
				<div class="pane">
					<Text as="h2" textStyle="titleMedium">Toodyay Rd run</Text>
					<Text textStyle="bodySmall" colour="var(--k-colour-content-muted)">42.0 km · 38:04 · peak boost 18.6 psi</Text>
				</div>
			{/snippet}
			{#snippet supporting()}
				<div class="pane">
					<Text as="h2" textStyle="titleSmall">Conditions</Text>
					<div class="stats">
						<Stat value="24 °C" label="Air" />
						<Stat value="31 °C" label="Road" />
						<Stat value="12 km/h" label="Wind, E" />
					</div>
					<Text textStyle="bodySmall" colour="var(--k-colour-content-muted)">Dry. Two of the four markers fell inside a rain radius on the previous run.</Text>
					<Button size="small" variant="ghost" onclick={() => (visible = false)}>Hide</Button>
				</div>
			{/snippet}
		</SupportingPaneScaffold>
	</AdaptiveFrame>
	{#if !visible}
		<Button size="small" variant="secondary" onclick={() => (visible = true)}>Show supporting pane</Button>
	{/if}
</div>

<style>
	.demo {
		display: grid;
		justify-items: center;
		gap: var(--k-spacing-md);
		width: 100%;
	}
	.pane {
		display: grid;
		justify-items: start;
		gap: var(--k-spacing-sm);
		padding: var(--k-spacing-md);
	}
	.stats {
		display: flex;
		flex-wrap: wrap;
		gap: var(--k-spacing-lg);
	}
</style>
