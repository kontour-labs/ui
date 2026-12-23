<script lang="ts">
	import { Switch } from '@kontour-labs/ui';

	let liveAlerts = $state(true);
</script>

<Switch aria-label="Live alerts" bind:checked={liveAlerts} />
