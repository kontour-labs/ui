<script lang="ts" module>
	import { choice } from '../../knobs.ts';

	export const knobs = [choice('Status', ['idle', 'loading', 'error', 'end'], 'idle')];
</script>

<script lang="ts">
	import { LoadMore, type LoadMoreStatus } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const picked = $derived(values['Status'] as LoadMoreStatus);
	let status = $derived(picked);
	let asked = $state(0);

	// It fails each time, which is the state that most lists forget.
	$effect(() => {
		if (status !== 'loading') return;
		const failing = setTimeout(() => (status = 'error'), 1200);
		return () => clearTimeout(failing);
	});
</script>

<div style="width: 100%">
	<LoadMore
		{status}
		onLoadMore={() => {
			asked++;
			status = 'loading';
		}}
		errorMessage="Couldn't load more departures"
		endLabel="That's everything"
	/>
	<output>Asked {asked}</output>
</div>
