<script lang="ts">
	import { Text } from '@kontour-labs/ui';

	let { data } = $props();
</script>

<Text as="h2" textStyle="titleLarge">The trip from {data.stop.name}</Text>
