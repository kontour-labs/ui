<script lang="ts">
	import { RadioButton, SelectionRow } from '@kontour-labs/ui';

	let mode = $state('Train');
</script>

<!--
	The row is the control, and the button in it draws the row's state. A bare
	`RadioButton` is for a table cell or a custom row: everywhere else, use `RadioGroup`.
-->
<SelectionRow
	role="radio"
	name="mode"
	label="Train"
	selected={mode === 'Train'}
	onSelectedChange={() => (mode = 'Train')}
>
	{#snippet leading()}<RadioButton />{/snippet}
</SelectionRow>
