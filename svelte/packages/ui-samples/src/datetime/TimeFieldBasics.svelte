<script lang="ts">
	import { FieldPicker, TimeField, TimePicker, type LocalTime } from '@kontour-labs/ui';

	let departAt = $state.raw<LocalTime>({ hour: 8, minute: 15 });
	let picking = $state(false);
</script>

<!-- A button that opens a picker. Typing a time into a text field is how you get 25:61. -->
<TimeField value={departAt} onclick={() => (picking = true)} label="Leave at" />

<!-- The wheels set the time as they turn, so there is no Cancel. A sheet on a phone, and a dialog on anything wider. -->
<FieldPicker bind:visible={picking} title="Leave at">
	<TimePicker bind:value={departAt} minuteStep={5} />
</FieldPicker>
