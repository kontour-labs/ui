<script lang="ts">
	import { Button } from '@kontour-labs/ui';

	let saving = $state(false);
</script>

<Button onclick={() => (saving = true)} loading={saving}>Save this trip</Button>
