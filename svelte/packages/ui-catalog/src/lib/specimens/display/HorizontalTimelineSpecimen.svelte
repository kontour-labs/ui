<script lang="ts">
	import { HorizontalTimeline, TimelineItem } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled: _disabled, onactivate: _onactivate, ...rest }: SpecimenProps = $props();
</script>

<HorizontalTimeline {...rest}>
	<TimelineItem label="Ordered" />
	<TimelineItem label="Packed" connector="dashed" />
	<TimelineItem label="Delivered" filled={false} connector="none" />
</HorizontalTimeline>
