<script lang="ts">
	import { RangeSlider } from '@kontour-labs/ui';

	let hours: readonly [number, number] = $state([7, 19]);
</script>

<RangeSlider
	aria-label="Depart between"
	bind:value={hours}
	valueRange={[0, 24]}
	steps={23}
	startLabel="Earliest departure"
	endLabel="Latest departure"
	stateDescription={([from, to]) => `${from}:00 to ${to}:00`}
/>
