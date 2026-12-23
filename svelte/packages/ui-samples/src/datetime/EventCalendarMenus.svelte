<script lang="ts">
	import { EmptyMenuNewEvent, EventCalendar, EventCalendarState, EventMenuAdjustTime, EventMenuDelete, MenuDivider, MenuItem, type CalendarEvent } from '@kontour-labs/ui';
	import { IconShare } from '@tabler/icons-svelte-runes';
	import { share } from '../stand-ins.ts'; // not shown

	const calendar = new EventCalendarState();
	let events = $state.raw<CalendarEvent[]>([]);
</script>

<EventCalendar state={calendar} {events} onEventDelete={({ id }) => (events = events.filter((it) => it.id !== id))}>
	{#snippet eventMenu(event)}
		<MenuItem label="Share" leadingIcon={IconShare} onclick={() => share(event.title)} />
		<MenuDivider />
		<EventMenuAdjustTime />
		<EventMenuDelete />
	{/snippet}
	{#snippet emptyMenu(start, end)}
		<MenuItem label="Block out" onclick={() => (events = [...events, { id: crypto.randomUUID(), title: 'Busy', start, end }])} />
		<EmptyMenuNewEvent />
	{/snippet}
</EventCalendar>
