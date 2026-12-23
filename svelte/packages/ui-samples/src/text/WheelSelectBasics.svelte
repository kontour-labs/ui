<script lang="ts">
	import { WheelSelect } from '@kontour-labs/ui';

	let passengers = $state(2);
</script>

<!-- A press opens the wheel over the field. A drag up or down on the closed field turns it at once, and it closes when it comes to rest. -->
<WheelSelect bind:value={passengers} options={[1, 2, 3, 4, 5, 6, 7, 8, 9]} label="Passengers" />
