<script lang="ts">
	import { groupPosition, Icon, ListItem, Tag } from '@kontour-labs/ui';
	import { IconBus, IconTrain } from '@tabler/icons-svelte-runes';
	import { departures, running } from './transit.ts';
</script>

<div class="board">
	{#each departures as departure, index (index)}
		<ListItem
			label="{departure.route} to {departure.towards}"
			supporting="{departure.mode === 'train' ? `Platform ${departure.platform}` : departure.platform} · {departure.minutes} min"
			position={groupPosition(index, departures.length)}
			onclick={() => {}}
		>
			{#snippet leading()}<Icon icon={departure.mode === 'train' ? IconTrain : IconBus} />{/snippet}
			{#snippet trailing()}<Tag tone={running(departure).tone}>{running(departure).label}</Tag>{/snippet}
		</ListItem>
	{/each}
</div>

<style>
	.board {
		display: flex;
		flex-direction: column;
		gap: 2px;
		padding: 0 var(--k-spacing-md) var(--k-spacing-md);
	}
</style>
