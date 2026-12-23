<script lang="ts">
	import { RangeSlider } from '@kontour-labs/ui';

	let hours: readonly [number, number] = $state([7, 19]);
</script>

<RangeSlider aria-label="Depart between" bind:value={hours} valueRange={[0, 24]} minDistance={1} steps={23} />
