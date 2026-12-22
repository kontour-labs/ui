<script lang="ts" module>
	import { choice } from '../../knobs.ts';

	export const knobs = [choice('Panel', ['aboveKeyboard', 'top'])];
</script>

<script lang="ts">
	import { Button, Icon, NavBar, NavExpandingSlot, NavSlot, Surface, Text, type NavExpandPlacement } from '@kontour-labs/ui';
	import { IconFilter } from '@tabler/icons-svelte-runes';
	import DemoWindow from '../../DemoWindow.svelte';
	import type { KnobValues } from '../../knobs.ts';
	import Destinations from './Destinations.svelte';

	let { values }: { values: KnobValues } = $props();
	let here = $state('map');
	let expanded = $state(false);
</script>

<DemoWindow height={280} sunken>
	<div class="foot">
		<NavBar>
			<Destinations bind:here to={2} />
			<NavSlot weight={1}>
				<NavExpandingSlot bind:expanded placement={values['Panel'] as NavExpandPlacement}>
					<Icon icon={IconFilter} />
					<Text>Filters</Text>
					{#snippet expandedContent()}
						<Surface shape="panel" style="display: grid; gap: 12px; padding: 16px">
							<Text textStyle="titleMedium">Filters</Text>
							<Text colour="contentMuted">Trains, buses and ferries, within ten minutes’ walk.</Text>
							<Button onclick={() => (expanded = false)}>Show departures</Button>
						</Surface>
					{/snippet}
				</NavExpandingSlot>
			</NavSlot>
		</NavBar>
	</div>
</DemoWindow>

<style>
	.foot {
		position: absolute;
		inset: auto 0 0;
	}
</style>
