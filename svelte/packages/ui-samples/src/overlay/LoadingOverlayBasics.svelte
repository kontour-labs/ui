<script lang="ts">
	import { Button, LoadingOverlay } from '@kontour-labs/ui';
	import { save as findTrip } from './stand-ins.ts'; // not shown

	let planning = $state(false);

	async function plan() {
		planning = true;
		await findTrip();
		planning = false;
	}
</script>

<Button onclick={plan}>Plan a trip</Button>

<LoadingOverlay visible={planning} label="Planning your trip" />
