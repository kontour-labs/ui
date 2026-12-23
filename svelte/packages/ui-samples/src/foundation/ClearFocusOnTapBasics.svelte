<script lang="ts">
	import { clearFocusOnTap, TextField } from '@kontour-labs/ui';

	let origin = $state('');
</script>

<main style="min-height: 100dvh" {@attach clearFocusOnTap()}>
	<TextField label="Origin" bind:value={origin} />
</main>
