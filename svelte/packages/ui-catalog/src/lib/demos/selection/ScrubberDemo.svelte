<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	const shows: Record<string, number | null> = { '30 minutes': 30, '1½ hours': 90, '3 hours': 180, 'The whole day': null };
	export const knobs = [
		choice('Across the width', Object.keys(shows), '1½ hours'),
		flag('Pull up to slow', true),
		flag('Pull down to speed up'),
		flag('Five-minute steps'),
		flag('Hour lines', true),
		flag('Enabled', true),
	];
</script>

<script lang="ts">
	import { Scrubber, Text, type ScrubberSegment } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();

	// A day on the hill, in minutes after 9am: runs, and the lifts between them.
	let at = $state(42);
	const segments: ScrubberSegment[] = [];
	for (let start = 6, run = 1; start < 350; start += 30 + (run % 4) * 6, run++) {
		segments.push({ start, end: start + 9, colour: 'contentSubtle', label: 'Lift' });
		segments.push({ start: start + 10, end: start + 16 + (run % 3) * 3, colour: 'danger.solid', label: `Run ${run}` });
	}

	const two = (n: number) => String(n).padStart(2, '0');
	const clock = (minutes: number) => `${9 + Math.floor(Math.round(minutes) / 60)}:${two(Math.round(minutes) % 60)}`;
	// To the second, so that a tenth of the speed shows.
	const exactly = $derived.by(() => {
		const seconds = Math.round(at * 60);
		return `${9 + Math.floor(seconds / 3600)}:${two(Math.floor(seconds / 60) % 60)}:${two(seconds % 60)}`;
	});
	const here = $derived(segments.findLast((it) => at >= it.start && at <= it.end)?.label);
</script>

<div>
	<Scrubber
		bind:value={at}
		aria-label="Replay"
		valueRange={[0, 360]}
		{segments}
		ticks={values['Hour lines'] ? [60, 120, 180, 240, 300] : []}
		steps={values['Five-minute steps'] ? 71 : 0}
		visibleSpan={shows[String(values['Across the width'])]}
		speeds={{ slower: values['Pull up to slow'] === true, faster: values['Pull down to speed up'] === true }}
		stateDescription={clock}
		disabled={!values['Enabled']}
	/>
	<Text textStyle="labelSmall" colour="contentMuted">{exactly}{here ? ` · ${here}` : ''}</Text>
</div>

<style>
	div {
		width: 100%;
	}
</style>
