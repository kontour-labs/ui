<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		flag('Steps'),
		choice('Sweep', ['180°', '270°', '320°'], '270°'),
		choice('Fill', ['Solid', 'Gradient', 'Bands'], 'Solid'),
		flag('Tap to type', true),
		flag('Enabled', true),
	];
</script>

<script lang="ts">
	import { Knob, type ScaleColours } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();

	let volume = $state(40);
	let balance = $state(0.5);

	const fill = (top: number): ScaleColours => {
		if (values['Fill'] === 'Gradient') return ['#2EC4B6', '#3A86FF'];
		if (values['Fill'] !== 'Bands') return 'primary';
		return {
			bands: [
				{ from: 0, colour: 'success.solid' },
				{ from: top * 0.7, colour: 'warning.solid' },
				{ from: top * 0.9, colour: 'danger.solid' },
			],
		};
	};
	const shared = $derived({
		steps: values['Steps'] ? 9 : 0,
		sweepAngle: parseInt(String(values['Sweep'])),
		editable: values['Tap to type'] === true,
		disabled: !values['Enabled'],
	});
</script>

<div>
	<!-- In the units it shows, so that the number a tap opens is the number on its face. -->
	<Knob bind:value={volume} valueRange={[0, 100]} colours={{ indicator: fill(100) }} aria-label="Volume" stateDescription={(it) => `${Math.round(it)}%`} {...shared}>
		{Math.round(volume)}
	</Knob>
	<Knob bind:value={balance} size={72} colours={{ indicator: fill(1) }} aria-label="Balance" {...shared} />
</div>

<style>
	div {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-lg);
	}
</style>
