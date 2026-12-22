<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Indicator', ['needle', 'none', 'thumb', 'needleAndThumb']),
		choice('Ticks', ['Inside', 'Outside', 'None']),
		choice('Sweep', ['180', '270', '360'], '270'),
		choice('Thickness', ['8', '14', '24'], '14'),
		choice('Fill', ['Bands', 'Smooth bands', 'Gradient', 'Solid']),
		choice('Needle length', ['0.6', '0.8', '1'], '0.8'),
		flag('Flat ends'),
		flag('Needle matches fill'),
		flag('Label background'),
		flag('From the middle'),
		flag('Animated', true),
	];
</script>

<script lang="ts">
	import { Gauge, useTheme, type GaugeIndicator, type ScaleColours } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();

	const theme = useTheme();
	let rpm = $state(8500);
	const bands = [
		{ from: 0, colour: 'success.solid' },
		{ from: 6000, colour: 'warning.solid' },
		{ from: 8000, colour: 'danger.solid' },
	];
	const fill = $derived<ScaleColours>(
		(
			{
				Bands: { bands },
				'Smooth bands': { bands, smoothing: 0.5 },
				Gradient: ['#7C5CFF', '#FF5C9E'],
				Solid: 'primary',
			} as Record<string, ScaleColours>
		)[values['Fill'] as string]!,
	);
	const ticked = $derived(values['Ticks'] !== 'None');
</script>

<div>
	<Gauge
		value={rpm}
		valueRange={[0, 10_000]}
		origin={values['From the middle'] ? 5000 : 0}
		size={200}
		sweepAngle={Number(values['Sweep'])}
		thickness={Number(values['Thickness'])}
		cap={values['Flat ends'] ? 'butt' : undefined}
		colours={{ indicator: fill }}
		indicator={values['Indicator'] as GaugeIndicator}
		needleLength={Number(values['Needle length'])}
		needleMatchesFill={values['Needle matches fill'] === true}
		majorTicks={ticked ? 6 : 0}
		minorTicks={1}
		tickLabel={(it) => theme.formats.integer(it / 1000)}
		tickPlacement={values['Ticks'] === 'Outside' ? 'outside' : 'inside'}
		showContentBackground={values['Label background'] === true}
		animateValue={values['Animated'] === true}
		aria-label="Engine speed"
		stateDescription={(it) => `${theme.formats.integer(Math.round(it))} rpm`}
		label="RPM"
	>
		{theme.formats.decimal(rpm / 1000, 1)}k
	</Gauge>
	<input type="range" min="0" max="10000" step="100" bind:value={rpm} aria-label="Engine speed" />
</div>

<style>
	div {
		display: grid;
		justify-items: center;
		gap: var(--k-spacing-lg);
	}
</style>
