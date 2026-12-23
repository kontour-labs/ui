<script lang="ts">
	import { Card, sharedBounds, Text } from '@kontour-labs/ui';
	import type { Stop } from './stand-ins.ts'; // not shown

	let { stop }: { stop: Stop } = $props();
</script>

<Card {@attach sharedBounds(`stop-${stop.name}`)}>
	<Text>{stop.name}</Text>
</Card>
<Text>{stop.routes} routes</Text>
