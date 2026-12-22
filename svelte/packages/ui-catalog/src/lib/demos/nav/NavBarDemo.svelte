<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';
	import { drags } from './destinations.ts';

	export const knobs = [
		choice('Style', ['floating', 'docked']),
		flag('Labels'),
		flag('Search in the bar'),
		choice('Panel', ['aboveKeyboard', 'top']),
		flag('Action'),
		choice('Item width', ['equal', 'natural']),
		choice('Marker', ['Destination', 'Glyph']),
		choice('Shape', ['Default', 'Rounded']),
		choice('Drag the marker', Object.keys(drags)),
		flag('Fade under', true),
		flag('More'),
	];
	export const also = ['NavSlot', 'NavMore'];
</script>

<script lang="ts">
	import { FloatingActionButton, NavBar, NavMore, NavSearch, NavSearchState, NavSlot, type NavBarItemWidth, type NavBarStyle, type NavExpandPlacement } from '@kontour-labs/ui';
	import { IconPlus } from '@tabler/icons-svelte-runes';
	import DemoWindow from '../../DemoWindow.svelte';
	import type { KnobValues } from '../../knobs.ts';
	import Destinations from './Destinations.svelte';
	import PageBehind from './PageBehind.svelte';

	let { values }: { values: KnobValues } = $props();
	let here = $state('map');
	const search = new NavSearchState();
</script>

{#snippet add()}<FloatingActionButton icon={IconPlus} aria-label="New trip" />{/snippet}

<DemoWindow height={160} sunken>
	<PageBehind />
	<div class="foot">
		<NavBar
			barStyle={values['Style'] as NavBarStyle}
			showLabels={values['Labels'] === true}
			shape={values['Shape'] === 'Rounded' ? 20 : undefined}
			itemWidth={values['Item width'] as NavBarItemWidth}
			marker={values['Marker'] === 'Glyph' ? 'glyph' : 'destination'}
			markerDrag={drags[values['Drag the marker'] as keyof typeof drags]}
			fadeUnder={values['Fade under'] === true}
			action={values['Action'] ? add : undefined}
		>
			<Destinations bind:here to={2} badges={false} />
			{#if values['Search in the bar']}
				<NavSlot weight={1}><NavSearch state={search} placement={values['Panel'] as NavExpandPlacement} placeholder="Search stops" /></NavSlot>
			{/if}
			<Destinations bind:here from={2} to={4} badges={false} />
			{#if values['More']}
				<NavMore><Destinations bind:here from={4} to={8} /></NavMore>
			{/if}
		</NavBar>
	</div>
</DemoWindow>

<style>
	.foot {
		position: absolute;
		inset: auto 0 0;
	}
</style>
