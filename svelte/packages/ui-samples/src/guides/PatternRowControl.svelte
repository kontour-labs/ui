<script lang="ts">
	import { SelectionRow, Switch } from '@kontour-labs/ui';

	let alerts = $state(true);
</script>

<!-- The whole row is the switch: the row toggles it, and the switch only shows
     its state, so it is given nothing of its own. -->
<SelectionRow role="switch" label="Service alerts" supporting="Delays and diversions" bind:selected={alerts}>
	{#snippet trailing()}<Switch />{/snippet}
</SelectionRow>
