<script lang="ts">
	import { Select } from '@kontour-labs/ui';

	const modes = ['Any', 'Train', 'Bus', 'Ferry'];
	let mode: string | undefined = $state('Any');
</script>

<Select bind:value={mode} options={modes} label="Mode" />
