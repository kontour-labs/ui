<script lang="ts">
	import { Text } from '@kontour-labs/ui';
	import { stopName } from './stand-ins.ts'; // not shown
</script>

<Text textStyle="titleSmall" maxLines={2} overflow="ellipsis" autoSize={{ min: 11, max: 14, step: 0.5 }}>
	{stopName}
</Text>
