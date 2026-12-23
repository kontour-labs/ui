<script lang="ts">
	import { Select } from '@kontour-labs/ui';

	const reasons = ['Running late', 'Cancelled', 'Too full'];
	let reason: string | undefined = $state();
	let otherReason: string | null = $state(null);
</script>

<!--
	"Something else" ends the menu; picked, a box opens in the field to
	type in. The answer is `otherReason ?? reason`.
-->
<Select
	bind:value={reason}
	options={reasons}
	label="Reason"
	bind:otherText={otherReason}
	otherLabel="Something else"
	otherPlaceholder="What happened?"
/>
