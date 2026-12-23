<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Pulls with a mouse')];
</script>

<script lang="ts">
	import { ListGroup, ListItem, PullToRefresh, Text } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const stops = ['Perth Underground', 'Elizabeth Quay', 'McIver', 'Claisebrook', 'East Perth', 'Mount Lawley', 'Maylands', 'Meltham'];
	let refreshing = $state(false);
	let times = $state(0);

	function refresh() {
		refreshing = true;
		setTimeout(() => {
			refreshing = false;
			times++;
		}, 1400);
	}
</script>

<div style="display: grid; gap: var(--k-spacing-sm); width: min(400px, 100%)">
	<Text colour="contentMuted">Pull the list down from its top.</Text>
	<PullToRefresh {refreshing} onRefresh={refresh} pullsWithMouse={values['Pulls with a mouse'] === true} style="height: 200px; overflow: clip">
		<!-- svelte-ignore a11y_no_noninteractive_tabindex -->
		<div role="region" aria-label="Stops" tabindex="0" style="height: 200px; overflow-y: auto">
			<ListGroup>
				{#each stops as stop (stop)}
					<ListItem label={stop} />
				{/each}
			</ListGroup>
		</div>
	</PullToRefresh>
	<output>{times ? `Refreshed ${times}` : ''}</output>
</div>
