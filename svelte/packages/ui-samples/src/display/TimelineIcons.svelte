<script lang="ts">
	import { TimelineList, TimelineRow } from '@kontour-labs/ui';
	import { IconFlag2, IconTrain, IconWalk } from '@tabler/icons-svelte-runes';
</script>

<!-- An icon inside a node grows it to hold one; the stops without keep their dot. -->
<TimelineList>
	<TimelineRow label="Perth Station" trailing="08:12" icon={IconTrain} />
	<TimelineRow label="Walk 4 min" connector="dashed" filled={false} icon={IconWalk} />
	<TimelineRow label="Elizabeth Quay" trailing="08:21" />
	<TimelineRow label="Perth Busport" trailing="08:29" icon={IconFlag2} />
</TimelineList>
