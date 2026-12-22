<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Animate', true), flag('Enabled', true)];
</script>

<script lang="ts">
	import { Stepper, Text } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const shared = $derived({ animateValue: values['Animate'] === true, disabled: values['Enabled'] !== true });
	let adults = $state(2);
	let bags = $state(1);
</script>

<div style="display: grid; grid-template-columns: auto auto; align-items: center; gap: 12px 24px">
	<Text>Adults</Text>
	<Stepper aria-label="Adults" name="adults" bind:value={adults} valueRange={[1, 9]} {...shared} />
	<Text>Bags</Text>
	<Stepper aria-label="Bags" bind:value={bags} valueRange={[0, 4]} format={(n) => (n === 1 ? '1 bag' : `${n} bags`)} {...shared} />
</div>
