<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Half marks'), flag('Allow zero', true), flag('Enabled', true)];
</script>

<script lang="ts">
	import { Rating } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let score = $state(3);
	let saved = $state(3);
</script>

<div style="display: grid; justify-items: center; gap: 16px">
	<Rating
		aria-label="Your rating"
		name="score"
		bind:value={score}
		onValueChangeFinished={() => (saved = score)}
		allowHalf={values['Half marks'] === true}
		allowZero={values['Allow zero'] === true}
		disabled={values['Enabled'] !== true}
	/>
	<Rating aria-label="Average rating" value={4.3} readonly />
	<output>{score}, saved {saved}</output>
</div>
