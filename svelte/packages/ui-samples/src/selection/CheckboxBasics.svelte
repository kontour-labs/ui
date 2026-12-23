<script lang="ts">
	import { Checkbox } from '@kontour-labs/ui';

	let notify = $state(false);
</script>

<Checkbox aria-label="Notify me about delays" bind:checked={notify} />
