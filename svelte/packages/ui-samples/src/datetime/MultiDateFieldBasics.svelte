<script lang="ts">
	import { FieldPicker, MultiDateField, MultiDatePicker, type LocalDate } from '@kontour-labs/ui';

	let suits = $state<readonly LocalDate[]>([]);
	let picking = $state(false);
</script>

<MultiDateField values={suits} onclick={() => (picking = true)} label="Days that suit" />

<!-- Several presses, so the picker stays open, and a phone's sheet ends in Done. -->
<FieldPicker bind:visible={picking} title="Days that suit" done>
	<MultiDatePicker bind:values={suits} today={{ year: 2026, month: 12, day: 11 }} />
</FieldPicker>
