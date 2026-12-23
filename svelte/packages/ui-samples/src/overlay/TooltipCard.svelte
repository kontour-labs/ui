<script lang="ts">
	import { Button, Meter, Tooltip } from '@kontour-labs/ui';

	let open = $state(false);
</script>

<Button onclick={() => (open = !open)}>Charge</Button>
<div>
	<Meter value={0.81} aria-label="Charge" />
	<Tooltip bind:visible={open} side="end" tooltipStyle="card">81% charged, full by 6:40</Tooltip>
</div>
