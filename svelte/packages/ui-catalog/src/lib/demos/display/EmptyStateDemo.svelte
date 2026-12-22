<script lang="ts" module>
	import { choice } from '../../knobs.ts';

	export const knobs = [choice('State', ['Empty', 'Error', 'Loading'])];
	export const also = ['ErrorState', 'LoadingState', 'StateSwitcher'];
</script>

<script lang="ts">
	import { Button, EmptyState, ErrorState, Icon, LoadingState, StateSwitcher } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();

	// The knob's state, until a retry moves it on.
	let state = $derived(values['State'] as string);
	let waiting: ReturnType<typeof setTimeout> | undefined;

	function retry() {
		state = 'Loading';
		clearTimeout(waiting);
		waiting = setTimeout(() => (state = 'Empty'), 1200);
	}
</script>

{#snippet star()}<Icon icon={IconStar} />{/snippet}
{#snippet find()}<Button variant="secondary">Find a stop</Button>{/snippet}

<StateSwitcher target={state} style="width: 100%">
	{#snippet children(state)}
		{#if state === 'Empty'}
			<EmptyState title="No favourites yet" message="Star a stop and it will appear here." leading={star} action={find} />
		{:else if state === 'Error'}
			<ErrorState title="Couldn't load your favourites" message="Check your connection and try again." onRetry={retry} />
		{:else}
			<LoadingState title="Loading your favourites" />
		{/if}
	{/snippet}
</StateSwitcher>
