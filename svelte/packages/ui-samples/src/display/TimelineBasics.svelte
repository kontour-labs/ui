<script lang="ts">
	import { Timeline, TimelineItem } from '@kontour-labs/ui';
</script>

<Timeline>
	<TimelineItem label="Perth Underground" supporting="08:14 · Platform 2" />
	<TimelineItem label="Elizabeth Quay" supporting="08:21 · Platform 1" />
	<!-- The last item draws no connector below it, because there is nothing for it to connect to. -->
	<TimelineItem label="Perth Busport" supporting="08:29 · Stand 24" filled={false} connector="none" />
</Timeline>
