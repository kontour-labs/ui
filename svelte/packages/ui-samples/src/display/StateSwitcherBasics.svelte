<script lang="ts">
	import { EmptyState, ErrorState, LoadingState, StateSwitcher, Text } from '@kontour-labs/ui';
	import { stops } from './stand-ins.ts'; // not shown

	let status = $state<'loading' | 'failed' | 'empty' | 'ready'>('loading');
</script>

<!-- One place for all four. The one leaving fades through the one arriving,
	and the space between them changes size smoothly rather than in a frame. -->
<StateSwitcher target={status} style="width: 100%">
	{#snippet children(now)}
		{#if now === 'loading'}
			<LoadingState title="Loading your favourites" />
		{:else if now === 'failed'}
			<ErrorState
				title="Couldn't load your favourites"
				message="Check your connection and try again."
				onRetry={() => (status = 'loading')}
			/>
		{:else if now === 'empty'}
			<EmptyState title="No favourites yet" />
		{:else}
			{#each stops as stop (stop.name)}<Text as="p">{stop.name}</Text>{/each}
		{/if}
	{/snippet}
</StateSwitcher>
