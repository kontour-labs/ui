<script lang="ts">
	import { marquee, Text } from '@kontour-labs/ui';
	import { stop } from './stand-ins.ts'; // not shown
</script>

<Text maxLines={1} overflow="ellipsis" {@attach marquee({ draggable: true })}>{stop.name}</Text>
