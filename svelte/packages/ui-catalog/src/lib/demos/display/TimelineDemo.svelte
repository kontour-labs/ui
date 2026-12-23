<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const also = ['TimelineItem', 'TimelineNodeGroup', 'HorizontalTimeline'];
	export const knobs = [
		choice('Walk connector', ['solid', 'dashed', 'dotted', 'none'], 'dashed'),
		flag('Walk in progress'),
		flag('Icons'),
		flag('Stops between'),
		flag('Horizontal'),
		choice('Labels', ['below', 'above', 'alternating']),
		flag('Equal widths'),
		choice('Progress', ['None', 'At Perth Station', 'Walking', 'On the bus', 'Arrived']),
		choice('Motion', ['band', 'arrow', 'arrows']),
		flag('Reversed'),
	];
</script>

<script lang="ts">
	import {
		HorizontalTimeline,
		Timeline,
		TimelineItem,
		TimelineNodeGroup,
		type ConnectorStyle,
		type TimelineLabelPlacement,
		type TimelineMotion,
	} from '@kontour-labs/ui';
	import { IconBus, IconFlag2, IconTrain, IconWalk } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();

	const icons = $derived(values['Icons'] === true);
	const walking = $derived(values['Walk in progress'] === true);
	const grouped = $derived(values['Stops between'] === true);
	const journey = $derived({
		progress: { 'At Perth Station': 0, Walking: 1.5, 'On the bus': 2.4, Arrived: grouped ? 4 : 3 }[values['Progress'] as string],
		progressMotion: values['Motion'] as TimelineMotion,
		progressReversed: values['Reversed'] === true,
	});
</script>

{#snippet stops()}
	<TimelineItem label="Perth Station" supporting="08:12 — Platform 3" icon={icons ? IconTrain : undefined} />
	<!-- A leg and not a stop, so it has only the quiet line. The spinner says nothing to a screen reader, so the words do. -->
	<TimelineItem
		supporting={walking ? 'Walking — 4 min' : 'Walk 4 min'}
		connector={values['Walk connector'] as ConnectorStyle}
		filled={false}
		loading={walking}
		icon={icons ? IconWalk : undefined}
	/>
	<TimelineItem label="Elizabeth Quay" supporting="08:21 — Route 950" icon={icons ? IconBus : undefined} />
	{#if grouped}<TimelineNodeGroup count={4} supporting="4 stops" />{/if}
	<TimelineItem label="Perth Busport" supporting="08:29 — Stand 24" connector="none" icon={icons ? IconFlag2 : undefined} />
{/snippet}

{#if values['Horizontal']}
	<HorizontalTimeline {...journey} labelPlacement={values['Labels'] as TimelineLabelPlacement} equalWidths={values['Equal widths'] === true}>
		{@render stops()}
	</HorizontalTimeline>
{:else}
	<Timeline {...journey}>{@render stops()}</Timeline>
{/if}
