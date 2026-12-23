<script lang="ts">
	import { Timeline, TimelineItem } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<Timeline {...rest}>
	<TimelineItem label="Perth Station" />
	<TimelineItem label="Walk 4 min" connector="dotted" filled={false} />
	<TimelineItem label="Elizabeth Quay" connector="none" />
</Timeline>
