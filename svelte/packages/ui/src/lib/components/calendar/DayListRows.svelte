<script lang="ts">
	import { untrack } from 'svelte';
	import { takesUpEvents } from './calendar-gestures.ts';
	import { provideCalendar, type CalendarScope } from './calendar-scope.svelte.ts';
	import EventChip from './EventChip.svelte';
	import { eventKeys } from './event-keys.ts';

	let { scope, day }: { scope: CalendarScope; day: number } = $props();
	// A panel is drawn at the top of the page, where the calendar's own context doesn't reach.
	untrack(() => provideCalendar(scope));

	const events = $derived(scope.between(day, day).sort((a, b) => a.from - b.from));
</script>

<div class="k-event-calendar list" {@attach takesUpEvents(scope)} {@attach eventKeys(scope)}>
	{#each events as at (at.event.id)}
		<EventChip class="k-event-row" {at} presentation={at.timed ? 'line' : 'bar'} cutStart={at.first < day} cutEnd={at.last > day} listedOn={day} />
	{/each}
</div>

<style>
	.list {
		display: grid;
		grid-template-columns: minmax(0, 1fr);
		gap: var(--k-spacing-xxs);
		min-width: 12rem;
	}
	.list > :global(.k-event-row) {
		position: relative;
		width: 100%;
		height: var(--_item);
	}
</style>
