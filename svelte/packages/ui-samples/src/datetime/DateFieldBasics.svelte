<script lang="ts">
	import { currentDate, DateField, DatePicker, FieldPicker, type LocalDate } from '@kontour-labs/ui';

	let date = $state<LocalDate | null>(null);
	let picking = $state(false);
</script>

<!-- One target that opens the picker, as `TimeField` is for a time, and not a text field with a calendar button beside it. -->
<DateField value={date} onclick={() => (picking = true)} label="Post date" />

<!-- A sheet on a phone, a dialog on anything wider, as every field's picker opens. -->
<FieldPicker bind:visible={picking} title="Post date">
	<!-- A date is picked at one press, so the picker goes with it. `today` is marked, and gives the header its way back. -->
	<DatePicker bind:value={date} onValueChange={() => (picking = false)} today={currentDate()} />
</FieldPicker>
