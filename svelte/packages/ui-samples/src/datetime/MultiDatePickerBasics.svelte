<script lang="ts">
	import { dayOfWeek, isoDate, MultiDatePicker, sameDate, type LocalDate } from '@kontour-labs/ui';

	const today: LocalDate = { year: 2026, month: 12, day: 11 };
	const full: LocalDate = { year: 2026, month: 12, day: 17 };
	let suits = $state<readonly LocalDate[]>([]);
</script>

<!-- Every day that suits; the workshop calls to settle on one of them.
     Nothing past, not a Sunday, and not a day that is already full. -->
<MultiDatePicker
	bind:values={suits}
	{today}
	isDateSelectable={(date) => isoDate(date) >= isoDate(today) && dayOfWeek(date) !== 'sunday' && !sameDate(date, full)}
	decorationFor={(date) => (sameDate(date, full) ? { text: 'Full' } : null)}
	maxSelected={5}
/>
