<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const also = ['TimelineRow', 'TimelineGroupRow'];
	export const knobs = [
		choice('Style', ['plain', 'grouped']),
		choice('Progress', ['None', 'At Perth Station', 'Walking', 'Arrived']),
		choice('Motion', ['band', 'arrow', 'arrows']),
		flag('Reversed'),
		flag('Loading'),
		flag('Icons'),
		flag('Fold stops'),
	];
</script>

<script lang="ts">
	import { TimelineGroupRow, TimelineList, TimelineRow, type TimelineListStyle, type TimelineMotion } from '@kontour-labs/ui';
	import { IconBus, IconFlag2, IconTrain, IconWalk } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();

	const listStyle = $derived(values['Style'] as TimelineListStyle);
	const icons = $derived(values['Icons'] === true);
	const waiting = $derived(values['Loading'] === true);
	const progress = $derived({ 'At Perth Station': 0, Walking: 1.5, Arrived: 3 }[values['Progress'] as string]);
	let said = $state('');

	// A bus's whole route, with the rider on it at the third stop. Those before it, and
	// those after the one they get off at, are a row each until they are opened.
	const past = ['Hospital Av', 'Kings Park Rd', 'Havelock St'];
	const ahead = ['Wellington St', 'Perth Busport', 'Beaufort St', 'Walcott St'];
	let showPast = $state(false);
	let showAhead = $state(false);
</script>

{#if values['Fold stops']}
	<TimelineList {listStyle} progress={showPast ? past.length + 1 : 2}>
		<TimelineRow label="Shenton Park Station" trailing="11:34 pm" />
		{#if showPast}
			{#each past as stop (stop)}<TimelineRow label={stop} filled={false} />{/each}
		{:else}
			<TimelineGroupRow count={past.length} label="Show {past.length} past stops" connector="dotted" onclick={() => (showPast = true)} />
		{/if}
		<TimelineRow label="Elizabeth Quay Bus Station" supporting="Stand A6" trailing="11:47 pm" />
		{#if showAhead}
			{#each ahead as stop (stop)}<TimelineRow label={stop} filled={false} />{/each}
		{:else}
			<TimelineGroupRow count={ahead.length} label="Show {ahead.length} upcoming stops" connector="dotted" onclick={() => (showAhead = true)} />
		{/if}
		<TimelineRow label="Morley" supporting="Stand 10" trailing="12:19 am" />
	</TimelineList>
{:else}
	<!-- Every stop opens, and none is picked: it is progress that says where the trip has got to. -->
	<TimelineList {listStyle} {progress} progressMotion={values['Motion'] as TimelineMotion} progressReversed={values['Reversed'] === true} leadIn="dotted">
		<TimelineRow
			label="Perth Station"
			supporting="Platform 3 · Joondalup line"
			trailing="08:12"
			nodeColour="#1b5e20"
			icon={icons ? IconTrain : undefined}
			onclick={() => (said = 'Opened Perth Station')}
		/>
		<TimelineRow
			label={waiting ? 'Finding your platform' : 'Walk to Elizabeth Quay'}
			supporting="4 min · 350 m"
			connector="dashed"
			filled={false}
			loading={waiting}
			icon={icons ? IconWalk : undefined}
			onclick={() => (said = 'Opened the walk')}
		/>
		<TimelineRow
			overline="Route 950"
			label="Elizabeth Quay"
			supporting="Stand C"
			trailing="08:21"
			nodeColour="#0d47a1"
			icon={icons ? IconBus : undefined}
			onclick={() => (said = 'Opened Elizabeth Quay')}
		/>
		<TimelineRow label="Perth Busport" supporting="Stand 24" trailing="08:29" icon={icons ? IconFlag2 : undefined} onclick={() => (said = 'Opened Perth Busport')} />
	</TimelineList>
{/if}
<output>{said}</output>
