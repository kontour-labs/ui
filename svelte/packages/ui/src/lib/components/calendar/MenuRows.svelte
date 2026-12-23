<script lang="ts">
	import { untrack } from 'svelte';
	import type { CalendarScope, EditMenu } from './calendar-scope.svelte.ts';
	import { provideCalendar } from './calendar-scope.svelte.ts';
	import { provideMenu } from './calendar-menu.ts';
	import EmptyMenuNewEvent from './EmptyMenuNewEvent.svelte';
	import EventMenuAdjustTime from './EventMenuAdjustTime.svelte';
	import EventMenuDelete from './EventMenuDelete.svelte';
	import { momentOf } from './wall-time.ts';

	let { scope, menu }: { scope: CalendarScope; menu: EditMenu } = $props();

	// A menu is drawn at the top of the page, where the calendar's own context doesn't reach.
	const { given } = untrack(() => {
		provideCalendar(scope);
		return provideMenu({ scope, menu }).scope;
	});
</script>

{#if menu.at}
	{#if given.eventMenu}
		{@render given.eventMenu(menu.at.event)}
	{:else}
		<EventMenuAdjustTime />
		<EventMenuDelete />
	{/if}
{:else if given.emptyMenu}
	{@render given.emptyMenu(momentOf(menu.from), momentOf(menu.to))}
{:else}
	<EmptyMenuNewEvent />
{/if}
