<script lang="ts">
	import { Scrubber } from '@kontour-labs/ui';

	let position = $state(0);
</script>

<Scrubber aria-label="Replay" bind:value={position} speeds={{ faster: true }} />
