<script lang="ts">
	import { Text } from '@kontour-labs/ui';

	let { data } = $props();
</script>

<Text>Routes {data.stop.routes}</Text>
{#if data.next}<a href="/app/stops/{data.next.id}">Next: {data.next.name}</a>{/if}
