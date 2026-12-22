<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Orientation', ['horizontal', 'vertical']),
		choice('Content', ['fixed', 'atValue']),
		choice('Indicator', ['thumb', 'none', 'needle', 'needleAndThumb']),
		choice('Ticks', ['Outside', 'Inside', 'None']),
		choice('Thickness', ['4', '8', '16'], '8'),
		choice('Fill', ['Bands', 'Smooth bands', 'Gradient', 'Solid']),
		flag('Flat ends'),
		flag('Needle matches fill'),
		flag('Label background'),
		flag('From the middle'),
		flag('Animated', true),
	];
</script>

<script lang="ts">
	import { Meter, useTheme, type GaugeIndicator, type MeterContentPlacement, type MeterOrientation, type ScaleColours } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();

	const theme = useTheme();
	let charge = $state(62);
	const bands = [
		{ from: 0, colour: 'danger.solid' },
		{ from: 20, colour: 'warning.solid' },
		{ from: 40, colour: 'success.solid' },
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
</script>

<div>
	<Meter
		value={charge}
		valueRange={[0, 100]}
		origin={values['From the middle'] ? 50 : 0}
		orientation={values['Orientation'] as MeterOrientation}
		contentPlacement={values['Content'] as MeterContentPlacement}
		thickness={Number(values['Thickness'])}
		cap={values['Flat ends'] ? 'butt' : undefined}
		colours={{ indicator: fill }}
		indicator={values['Indicator'] as GaugeIndicator}
		needleMatchesFill={values['Needle matches fill'] === true}
		majorTicks={values['Ticks'] === 'None' ? 0 : 5}
		minorTicks={1}
		tickLabel={(it) => theme.formats.integer(it)}
		tickPlacement={values['Ticks'] === 'Inside' ? 'inside' : 'outside'}
		showContentBackground={values['Label background'] === true}
		animateValue={values['Animated'] === true}
		label="Charge"
	>
		{theme.formats.percent(charge / 100)}
	</Meter>
	<input type="range" bind:value={charge} aria-label="Charge" />
</div>

<style>
	div {
		display: grid;
		justify-items: center;
		gap: var(--k-spacing-lg);
		width: min(320px, 100%);
	}
</style>
