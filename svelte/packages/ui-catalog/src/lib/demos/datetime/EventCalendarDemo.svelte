<script lang="ts" module>
	import type { CalendarView } from '@kontour-labs/ui';
	import { choice, flag } from '../../knobs.ts';

	export const also = ['CalendarHeader', 'EventContent', 'EventMenuAdjustTime', 'EventMenuDelete', 'EmptyMenuNewEvent'];
	const viewsByName: Record<string, CalendarView> = { Day: 'day', 'Three days': 'threeDays', Week: 'week', Month: 'month', Year: 'year', Schedule: 'schedule' };

	export const knobs = [
		choice('View', Object.keys(viewsByName), 'Month'),
		choice('Weeks', ['1', '2', '3']),
		choice('Days', ['Hours', 'Condensed']),
		flag('Timed events', true),
		choice('Switcher', ['Segmented', 'Dropdown']),
		flag('Day view', true),
	];
</script>

<script lang="ts">
	import { CalendarHeader, EventCalendar, EventCalendarState, sameDate, Text, type CalendarEvent, type LocalDateTime } from '@kontour-labs/ui';
	import { untrack } from 'svelte';
	import type { KnobValues } from '../../knobs.ts';
	import { events as given, now, today } from './calendar-events.ts';

	let { values }: { values: KnobValues } = $props();

	const calendar = new EventCalendarState({ initialDate: today, initialView: untrack(() => viewsByName[String(values['View'])]) });
	let events = $state.raw(given);
	let next = 100;
	let said = $state('Press an event, or a day');

	const all = Object.values(viewsByName);
	const views = $derived(values['Day view'] ? all : all.filter((it) => it !== 'day'));

	$effect(() => {
		const view = viewsByName[String(values['View'])]!;
		untrack(() => calendar.show(view));
	});
	$effect(() => {
		const weeks = Number(values['Weeks']);
		untrack(() => {
			if (calendar.weekCount !== weeks) calendar.showWeeks(weeks);
		});
	});

	const clock = ({ hour, minute }: LocalDateTime) => `${hour}:${String(minute).padStart(2, '0')}`;
	const put = (event: CalendarEvent, start: LocalDateTime, end: LocalDateTime) => (events = events.map((it) => (it.id === event.id ? { ...it, start, end } : it)));
</script>

<div>
	<EventCalendar
		state={calendar}
		{events}
		{now}
		{views}
		daysStyle={values['Days'] === 'Condensed' ? 'condensed' : 'hours'}
		showTimedEvents={values['Timed events'] === true}
		onEventClick={(event) => (said = `Pressed ${event.title}`)}
		onDateClick={(date) => {
			said = `Pressed ${date.day}/${date.month}`;
			calendar.show(date, 'day');
		}}
		onCreateRequest={(start, end) => {
			const allDay = !start.hour && !start.minute && !end.hour && !end.minute && !sameDate(start, end);
			events = [...events, { id: next++, title: 'New event', start, end, allDay }];
			said = allDay ? 'Made a new event, all day' : `Made a new event, ${clock(start)} to ${clock(end)}`;
		}}
		onEventMove={(event, start, end) => {
			put(event, start, end);
			said = `Moved ${event.title} to ${start.day}/${start.month} ${clock(start)}`;
		}}
		onEventResize={(event, start, end) => {
			put(event, start, end);
			said = `${event.title} is now ${clock(start)} to ${clock(end)}`;
		}}
		onEventDelete={(event) => {
			events = events.filter((it) => it.id !== event.id);
			said = `Deleted ${event.title}`;
		}}
		style="height: 640px"
	>
		{#snippet header(state)}
			<CalendarHeader {state} switcher={values['Switcher'] === 'Dropdown' ? 'dropdown' : 'segmented'} />
		{/snippet}
	</EventCalendar>
	<Text textStyle="labelSmall" colour="contentMuted" data-testid="said">{said}</Text>
</div>

<style>
	div {
		display: grid;
		grid-template-columns: minmax(0, 1fr);
		gap: var(--k-spacing-sm);
		width: 100%;
	}
</style>
