<script lang="ts">
	import { DatePicker, isoDate, type LocalDate } from '@kontour-labs/ui';

	const today: LocalDate = { year: 2026, month: 6, day: 12 };
	let travelDate = $state<LocalDate | null>(null);
</script>

<!-- Timetables do not go back, so neither does the picker. -->
<DatePicker bind:value={travelDate} {today} isDateSelectable={(date) => isoDate(date) >= isoDate(today)} />
