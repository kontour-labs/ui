<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [
		flag('Indeterminate'),
		flag('Step working'),
		flag('Step measured'),
		flag('Uneven steps'),
		flag('No gap'),
		flag('Square theme'),
	];
	export const also = ['CircularProgress', 'StepProgress', 'CircularStepProgress'];
</script>

<script lang="ts">
	import { Button, CircularProgress, CircularStepProgress, KontourTheme, LinearProgress, squareShapes, StepProgress } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();

	let step = $state(2);
	const progress = $derived(values['Indeterminate'] ? null : step / 4);
	const steps = $derived({
		current: values['Indeterminate'] ? null : step,
		total: 4,
		working: values['Step working'] === true,
		stepProgress: values['Step measured'] ? 0.6 : undefined,
		weights: values['Uneven steps'] ? [1, 2, 3, 4] : undefined,
		gap: values['No gap'] ? 0 : undefined,
	});
</script>

<KontourTheme shapes={values['Square theme'] ? squareShapes({ corner: 4 }) : undefined}>
	<div class="all">
		<LinearProgress {progress} aria-label="Uploading" />
		<StepProgress {...steps} />
		<div class="rings">
			<CircularProgress {progress} aria-label="Uploading" />
			<CircularStepProgress {...steps} />
			<CircularStepProgress {...steps} size={96} strokeWidth={8} gap={values['No gap'] ? 0 : 8} />
		</div>
		<Button variant="secondary" onclick={() => (step = step === 4 ? 0 : step + 1)}>Next step</Button>
	</div>
</KontourTheme>

<style>
	.all {
		display: grid;
		gap: var(--k-spacing-lg);
		justify-items: start;
		width: min(320px, 100%);
	}

	.rings {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-lg);
	}
</style>
