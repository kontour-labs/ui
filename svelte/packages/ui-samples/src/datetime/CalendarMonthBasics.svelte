<script lang="ts">
	import { CalendarMonth, sameDate, type LocalDate } from '@kontour-labs/ui';

	let selected = $state<LocalDate>({ year: 2026, month: 6, day: 18 });
</script>

<!-- The grid on its own, with no header and no scrolling, for a page that shows three months at once, or has its own way between them. -->
<CalendarMonth
	month={{ year: 2026, month: 6, day: 1 }}
	isSelected={(date) => sameDate(date, selected)}
	onSelectedChange={(date) => (selected = date)}
	today={{ year: 2026, month: 6, day: 12 }}
/>
