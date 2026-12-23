<script lang="ts" module>
	import { choice } from '../../knobs.ts';

	export const knobs = [choice('Split', ['50/50', 'Auto/square', 'Square/auto', '2/1', '1/2'], '50/50')];
</script>

<script lang="ts">
	import { Icon, ListGroup, ListItem, SplitListItem, type ListItemSplit } from '@kontour-labs/ui';
	import { IconStar, IconTrain } from '@tabler/icons-svelte-runes';
	import { SvelteSet } from 'svelte/reactivity';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const splits: Record<string, ListItemSplit> = {
		'50/50': 'halves',
		'Auto/square': 'autoSquare',
		'Square/auto': 'squareAuto',
		'2/1': 'twoToOne',
		'1/2': 'oneToTwo',
	};
	const split = $derived(splits[values['Split'] as string]!);

	const stops = [
		['Perth Underground', 'Platform 2 · Joondalup line'],
		['Elizabeth Quay', 'Stand C · Route 950'],
	] as const;
	const modes = [
		[['Trains', 'Next in 4 min'], ['Buses', 'Next in 11 min']],
		[['Ferries', 'Next in 25 min'], ['Bikes', '3 docks free']],
	] as const;
	const saved = new SvelteSet(['Perth Underground']);
	let pressed = $state('');
</script>

{#snippet train()}<Icon icon={IconTrain} />{/snippet}
{#snippet star()}<Icon icon={IconStar} />{/snippet}
{#snippet words(stop: string, where: string)}
	<ListItem label={stop} supporting={where} leading={train} onclick={() => (pressed = stop)} />
{/snippet}
{#snippet save(stop: string)}
	<ListItem
		role="checkbox"
		selected={saved.has(stop)}
		aria-label="Save {stop}"
		leading={star}
		onclick={() => (saved.has(stop) ? saved.delete(stop) : saved.add(stop))}
	/>
{/snippet}

<div style="width: 100%">
	<ListGroup>
		{#if split === 'autoSquare' || split === 'squareAuto'}
			{#each stops as [stop, where] (stop)}
				<SplitListItem {split}>
					{#if split === 'squareAuto'}
						{@render save(stop)}
						{@render words(stop, where)}
					{:else}
						{@render words(stop, where)}
						{@render save(stop)}
					{/if}
				</SplitListItem>
			{/each}
		{:else}
			{#each modes as pair, index (index)}
				<SplitListItem {split}>
					{#each pair as [mode, next] (mode)}
						<ListItem label={mode} supporting={next} onclick={() => (pressed = mode)} />
					{/each}
				</SplitListItem>
			{/each}
		{/if}
	</ListGroup>
	<output>{pressed}</output>
</div>
