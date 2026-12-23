<script lang="ts">
	import { compareDates, DateTimePicker, type LocalDateTime } from '@kontour-labs/ui';

	const today = { year: 2026, month: 6, day: 12 };
	let leaveAt = $state.raw<LocalDateTime>({ ...today, hour: 8, minute: 15 });
</script>

<!-- One value, a day and a time: a day pressed keeps the time, and a wheel turned keeps the day. -->
<DateTimePicker bind:value={leaveAt} {today} isDateSelectable={(date) => compareDates(date, today) >= 0} minuteStep={5} />
