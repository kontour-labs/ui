<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Error'), flag('Disabled')];
</script>

<script lang="ts">
	import { Button, FieldPicker, Text, TimeField, TimePicker, type LocalTime } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let leaveAt = $state.raw<LocalTime>({ hour: 8, minute: 15 });
	let picking = $state(false);
	let sent = $state('');
</script>

<form
	class="demo"
	aria-label="Trip"
	onsubmit={(event) => {
		event.preventDefault();
		sent = new URLSearchParams(new FormData(event.currentTarget) as unknown as Record<string, string>).toString();
	}}
>
	<TimeField
		value={leaveAt}
		onclick={() => (picking = true)}
		label="Leave at"
		name="leave"
		errorMessage={values['Error'] ? 'The last train has gone' : undefined}
		disabled={values['Disabled'] === true}
	/>
	<Button type="submit" size="small" variant="secondary">Send</Button>
	<Text textStyle="bodySmall" role="status">{sent}</Text>
</form>
<FieldPicker bind:visible={picking} title="Leave at">
	<TimePicker bind:value={leaveAt} minuteStep={5} />
</FieldPicker>

<style>
	.demo {
		display: grid;
		justify-items: start;
		gap: var(--k-spacing-sm);
		width: min(100%, 360px);
	}
</style>
