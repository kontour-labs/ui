<script lang="ts">
	import { HorizontalTimeline, TimelineItem } from '@kontour-labs/ui';
</script>

<!--
	The same items, laid across: each node at its item's start, the words under
	it, and the connector running on to the next.
-->
<HorizontalTimeline>
	<TimelineItem label="Ordered" supporting="Mon 3" />
	<TimelineItem label="Packed" supporting="Tue 4" />
	<TimelineItem label="On its way" supporting="Wed 5" connector="dashed" />
	<TimelineItem label="Delivered" supporting="Thu 6, expected" filled={false} connector="none" />
</HorizontalTimeline>
