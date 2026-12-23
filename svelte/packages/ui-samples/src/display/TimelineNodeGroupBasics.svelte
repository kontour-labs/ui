<script lang="ts">
	import { TimelineGroupRow, TimelineList, TimelineRow } from '@kontour-labs/ui';

	let { onshowpast, onshowupcoming }: { onshowpast: () => void; onshowupcoming: () => void } = $props();
</script>

<!--
	Each group is one row for the stops it folds away: one node to progress, one
	press to open them.
-->
<TimelineList progress={2}>
	<TimelineRow label="Hospital Av" trailing="11:34 pm" />
	<TimelineGroupRow label="Show 10 past stops" count={10} connector="dotted" onclick={onshowpast} />
	<TimelineRow label="Elizabeth Quay Bus Station" supporting="Stand A6" trailing="11:47 pm" />
	<TimelineGroupRow label="Show 38 upcoming stops" count={38} connector="dotted" onclick={onshowupcoming} />
	<TimelineRow label="Morley" supporting="Stand 10" trailing="12:19 am" />
</TimelineList>
