<script lang="ts" module>
	import type { MenuItemProps } from '../../overlay/MenuItem.svelte';

	export type EventMenuDeleteProps = Pick<MenuItemProps, 'class' | 'style'>;
</script>

<script lang="ts">
	import MenuItem from '../../overlay/MenuItem.svelte';
	import { useCalendarMenu } from './calendar-menu.ts';

	let look: EventMenuDeleteProps = $props();

	const { scope, menu } = useCalendarMenu('EventMenuDelete', 'eventMenu');
	const { event } = menu.at!;
</script>

<!--
@component
A row of an `EventCalendar`'s `eventMenu` that deletes the event, by the calendar's
`onEventDelete`. It is nothing where the event can't be deleted.

```svelte
{#snippet eventMenu(event)}
	<MenuItem label="Duplicate" onclick={() => duplicate(event)} />
	<EventMenuDelete />
{/snippet}
```
-->
{#if scope.deletable(event)}
	<MenuItem {...look} label={scope.given.strings.deleteEvent} destructive onclick={() => scope.delete(event)} />
{/if}
