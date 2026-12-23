<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Wrap around', true), flag('Refuses 05'), flag('Disabled')];
</script>

<script lang="ts">
	import { Button, Text, WheelPicker } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const hours = Array.from({ length: 24 }, (_, hour) => String(hour).padStart(2, '0'));
	let index = $state(2);
	let heard = $state(0);
	let settled = $state(0);
</script>

<div class="demo">
	<WheelPicker
		items={hours}
		bind:selectedIndex={() => index, (next) => (index = next === 5 && values['Refuses 05'] ? index : next)}
		onSelectedIndexChange={() => heard++}
		infinite={values['Wrap around'] === true}
		disabled={values['Disabled'] === true}
		aria-label="Hour"
		onSelectedIndexChangeFinished={() => settled++}
	/>
	<Text textStyle="bodySmall" role="status">Hour {hours[index]}, heard {heard}, settled {settled}</Text>
	<Button size="small" variant="secondary" onclick={() => (index = 20)}>Set to 20</Button>
</div>

<style>
	.demo {
		display: grid;
		justify-items: center;
		gap: var(--k-spacing-sm);
		width: min(100%, 240px);
	}
</style>
