<script lang="ts">
	import { fadingEdges, Text } from '@kontour-labs/ui';
</script>

<!-- A hard edge at the top of a scrolling list reads as the end of the content.
	The fade says there is more, and it appears only on the side that has any. -->
<div style="overflow-y: auto" {@attach fadingEdges({ orientation: 'vertical' })}>
	<Text>Departures</Text>
</div>
