<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [flag('12-hour'), choice('Earliest today', ['Off', '9:07', '14:00']), flag('Disabled')];
</script>

<script lang="ts">
	import { Button, compareDates, DateTimePicker, Text, useTheme, type LocalDate, type LocalDateTime } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const theme = useTheme();
	const formats = $derived(theme.formats.withConventions({ hourCycle: values['12-hour'] ? 'h12' : 'h23' }));

	const today: LocalDate = { year: 2026, month: 6, day: 12 };
	const earliest = $derived.by((): LocalDateTime | null => {
		const [hour, minute] = String(values['Earliest today']).split(':').map(Number);
		return minute === undefined ? null : { ...today, hour: hour!, minute };
	});

	let leave = $state.raw<LocalDateTime>({ year: 2026, month: 6, day: 18, hour: 8, minute: 15 });
	let settled = $state(0);
	let sent = $state('');
</script>

<form
	class="demo"
	aria-label="Trip"
	onsubmit={(event) => {
		event.preventDefault();
		sent = String(new FormData(event.currentTarget).get('leave'));
	}}
>
	<DateTimePicker
		bind:value={leave}
		name="leave"
		{today}
		isDateSelectable={(date) => compareDates(date, today) >= 0}
		chooserIcon={theme.icons.chevronDown}
		minuteStep={5}
		{earliest}
		now={() => ({ ...today, hour: 23, minute: 58 })}
		{formats}
		disabled={values['Disabled'] === true}
		onValueChangeFinished={() => settled++}
	/>
	<Text textStyle="bodySmall" role="status">{formats.dateTime(leave, leave)}, settled {settled}</Text>
	<div class="row">
		<Button type="submit" size="small" variant="ghost">Send</Button>
		<Button type="reset" size="small" variant="ghost">Reset</Button>
	</div>
	<Text textStyle="bodySmall" data-sent>{sent}</Text>
</form>

<style>
	.demo {
		display: grid;
		grid-template-columns: minmax(0, 1fr);
		justify-items: center;
		gap: var(--k-spacing-sm);
		width: 100%;
	}
	.row {
		display: flex;
		gap: var(--k-spacing-xs);
	}
</style>
