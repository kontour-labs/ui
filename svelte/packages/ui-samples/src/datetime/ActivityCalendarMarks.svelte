<script lang="ts">
	import { ActivityCalendar, type ActivityMark, type LocalDate } from '@kontour-labs/ui';
	import { IconPlane } from '@tabler/icons-svelte-runes';
	import { flights, publicHolidays, tripsByDay } from '../stand-ins.ts'; // not shown

	const pad = (it: number) => String(it).padStart(2, '0');

	function marksFor({ year, month, day }: LocalDate, count: number) {
		const date = `${year}-${pad(month)}-${pad(day)}`;
		const marks: ActivityMark[] = [];
		if (publicHolidays.includes(date)) marks.push({ corner: 'warning.solid', description: 'Public holiday' });
		if (flights[date]) marks.push({ icon: IconPlane, description: flights[date] });
		if (count >= 10) marks.push({ text: `${count}` });
		return marks;
	}
</script>

<!--
	A mark draws on a day as well as its shade: a folded corner, an icon, a count
	spelled out. It says in words what it means, for the tooltip and the screen
	reader, which can't see a corner. A day can have several.
-->
<ActivityCalendar aria-label="Trips" activity={tripsByDay} end={{ year: 2026, month: 6, day: 5 }} {marksFor} />
