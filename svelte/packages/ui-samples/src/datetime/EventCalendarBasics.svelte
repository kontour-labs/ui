<script lang="ts">
	import { allDayEvent, EventCalendar, EventCalendarState, type CalendarEvent } from '@kontour-labs/ui';
	import { open } from '../stand-ins.ts'; // not shown

	const calendar = new EventCalendarState();
	const events: CalendarEvent[] = [
		{ id: 1, title: 'Stand-up', start: { year: 2026, month: 10, day: 14, hour: 9, minute: 0 }, end: { year: 2026, month: 10, day: 14, hour: 9, minute: 15 } },
		allDayEvent({ id: 2, title: 'Perth trip', startDate: { year: 2026, month: 10, day: 13 }, endDate: { year: 2026, month: 10, day: 16 }, tone: 'warning' }),
	];
</script>

<!-- The app keeps the events; the calendar shows them and says what was pressed. -->
<EventCalendar state={calendar} {events} onEventClick={(event) => open(event.title)} style="height: 40rem" />
