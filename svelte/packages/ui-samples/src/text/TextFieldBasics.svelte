<script lang="ts">
	import { TextField } from '@kontour-labs/ui';

	let query = $state('');
</script>

<TextField bind:value={query} label="Where to?" placeholder="Station, stop or address" />
