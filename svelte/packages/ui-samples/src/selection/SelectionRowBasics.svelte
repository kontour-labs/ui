<script lang="ts">
	import { Checkbox, SelectionRow } from '@kontour-labs/ui';

	let notifyOnDelay = $state(false);
</script>

<SelectionRow
	role="checkbox"
	label="Notify me about delays"
	supporting="Only for favourited routes"
	bind:selected={notifyOnDelay}
>
	<!-- The row is the control. The checkbox is here to show its state. -->
	{#snippet trailing()}<Checkbox />{/snippet}
</SelectionRow>
