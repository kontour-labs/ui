<script lang="ts">
	import { ActivityCalendar, type LocalDate } from '@kontour-labs/ui';
	import { tripsByDay } from '../stand-ins.ts'; // not shown

	let picked = $state<LocalDate | null>(null);
</script>

<!--
	A year to today, a shade a day. Point at a day, press and hold it or reach it
	with the arrow keys to see its count; press it to pick it.
-->
<ActivityCalendar
	aria-label="Trips"
	activity={tripsByDay}
	end={{ year: 2026, month: 6, day: 5 }}
	today={{ year: 2026, month: 6, day: 5 }}
	selected={picked}
	onDayClick={(day) => (picked = day)}
/>
