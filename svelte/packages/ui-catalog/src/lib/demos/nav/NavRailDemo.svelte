<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';
	import { drags } from './destinations.ts';

	export const knobs = [
		flag('Expanded'),
		flag('Toggle', true),
		flag('Sections and groups'),
		choice('Items', ['top', 'centre', 'bottom']),
		choice('Drag the marker', Object.keys(drags)),
		flag('Fewer'),
	];
	export const also = ['NavSection', 'NavGroup', 'NavDivider'];
</script>

<script lang="ts">
	import { NavRail } from '@kontour-labs/ui';
	import DemoWindow from '../../DemoWindow.svelte';
	import type { KnobValues } from '../../knobs.ts';
	import Destinations from './Destinations.svelte';
	import Tree from './Tree.svelte';

	let { values }: { values: KnobValues } = $props();
	let here = $state('map');
	let expanded = $state(false);
	let open = $state(true);
</script>

<DemoWindow height={320} sunken>
	<div class="edge">
		<NavRail
			expanded={values['Toggle'] ? expanded : values['Expanded'] === true}
			onExpandedChange={values['Toggle'] ? (now) => (expanded = now) : undefined}
			itemAlignment={values['Items'] as 'top' | 'centre' | 'bottom'}
			markerDrag={drags[values['Drag the marker'] as keyof typeof drags]}
		>
			{#if values['Sections and groups']}
				<Tree bind:here bind:open />
			{:else}
				<!-- Nine scroll rather than being squashed, and their marker can't be dragged by a finger. Four fit. -->
				<Destinations bind:here to={values['Fewer'] ? 4 : 9} />
			{/if}
		</NavRail>
	</div>
</DemoWindow>

<style>
	.edge {
		align-self: stretch;
		height: 100%;
	}
</style>
