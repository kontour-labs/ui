<script lang="ts">
	import { Card, sharedBounds, Text } from '@kontour-labs/ui';
	import { stops, type Stop } from './stand-ins.ts'; // not shown

	let { onOpen }: { onOpen: (stop: Stop) => void } = $props();
</script>

{#each stops as stop (stop.name)}
	<Card onclick={() => onOpen(stop)} {@attach sharedBounds(`stop-${stop.name}`)}>
		<Text>{stop.name}</Text>
	</Card>
{/each}
