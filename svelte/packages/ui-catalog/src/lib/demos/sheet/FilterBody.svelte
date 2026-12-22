<!-- What both side sheets hold: the filters a board of departures has, and on the button how many are left. -->
<script lang="ts">
	import { Button, ChipGroup, FilterChip, SegmentedControl, SelectionRow, Switch, Text } from '@kontour-labs/ui';

	let { onshow }: { onshow: (count: number) => void } = $props();

	const departures = [
		{ mode: 'train', minutes: 4, stepFree: true },
		{ mode: 'bus', minutes: 7, stepFree: true },
		{ mode: 'bus', minutes: 12, stepFree: false },
		{ mode: 'train', minutes: 18, stepFree: true },
		{ mode: 'bus', minutes: 26, stepFree: true },
		{ mode: 'train', minutes: 41, stepFree: false },
	];
	const windows = ['15 min', '30 min', '1 hr'];

	let trains = $state(true);
	let buses = $state(true);
	let within = $state(windows[1]!);
	let stepFree = $state(false);
	const count = (mode: string) => departures.filter((it) => it.mode === mode).length;
	const shown = $derived(
		departures.filter((it) => (it.mode === 'train' ? trains : buses) && it.minutes <= [15, 30, 60][windows.indexOf(within)]! && (!stepFree || it.stepFree)).length,
	);
	const reset = () => {
		trains = buses = true;
		within = windows[1]!;
		stepFree = false;
	};
</script>

<div class="filters">
	<Text as="h3" textStyle="titleSmall">Show</Text>
	<ChipGroup>
		<FilterChip bind:selected={trains}>Trains · {count('train')}</FilterChip>
		<FilterChip bind:selected={buses}>Buses · {count('bus')}</FilterChip>
	</ChipGroup>
	<Text as="h3" textStyle="titleSmall">Leaving within</Text>
	<SegmentedControl options={windows} bind:value={within} aria-label="Leaving within" />
	<SelectionRow role="switch" label="Step-free only" position="only" bind:selected={stepFree}>
		{#snippet trailing()}<Switch />{/snippet}
	</SelectionRow>
	<Button disabled={shown === 0} onclick={() => onshow(shown)}>Show {shown} departures</Button>
	<Button variant="secondary" onclick={reset}>Reset</Button>
</div>

<style>
	.filters {
		display: flex;
		flex-direction: column;
		gap: var(--k-spacing-md);
		padding: 0 var(--k-spacing-md) var(--k-spacing-md);
	}
</style>
