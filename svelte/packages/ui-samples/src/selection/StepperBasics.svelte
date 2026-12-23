<script lang="ts">
	import { Stepper } from '@kontour-labs/ui';

	let adults = $state(1);
</script>

<Stepper aria-label="Adults" bind:value={adults} valueRange={[1, 9]} />
