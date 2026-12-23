<script lang="ts">
	import { TimelineList, TimelineRow } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<TimelineList listStyle="grouped" progress={0.5} {disabled} {...rest}>
	<TimelineRow label="Perth Station" trailing="08:12" />
	<TimelineRow label="Walk 4 min" connector="dashed" filled={false} />
	<TimelineRow label="Elizabeth Quay" trailing="08:21" />
</TimelineList>
