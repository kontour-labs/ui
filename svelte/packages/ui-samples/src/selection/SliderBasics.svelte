<script lang="ts">
	import { Slider } from '@kontour-labs/ui';

	let walkSpeed = $state(4);
</script>

<!--
	Without `stateDescription` the announcement is a bare percentage, which is not
	the number the reader is choosing.
-->
<Slider
	aria-label="Walking speed"
	bind:value={walkSpeed}
	valueRange={[2, 7]}
	steps={4}
	showTicks
	stateDescription={(it) => `${it} km/h`}
/>
