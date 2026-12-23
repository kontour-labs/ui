<script lang="ts">
	import { TimelineList, TimelineRow } from '@kontour-labs/ui';
	import { openStop } from './stand-ins.ts'; // not shown
</script>

<!--
	One and a half stops along: the first leg is travelled, the walk is half done,
	and the rows are list rows, so each one opens its stop.
-->
<TimelineList progress={1.5}>
	<TimelineRow label="Perth Station" supporting="Platform 3" trailing="08:12" onclick={() => openStop('Perth Station')} />
	<!-- The connector is the leg after the stop: this one is the walk. -->
	<TimelineRow label="Walk 4 min" connector="dashed" filled={false} />
	<TimelineRow label="Elizabeth Quay" supporting="Stand C" trailing="08:21" onclick={() => openStop('Elizabeth Quay')} />
</TimelineList>
