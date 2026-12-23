<script lang="ts" module>
	import type { MenuItemProps } from '../../overlay/MenuItem.svelte';

	export type EmptyMenuNewEventProps = Pick<MenuItemProps, 'class' | 'style'>;
</script>

<script lang="ts">
	import MenuItem from '../../overlay/MenuItem.svelte';
	import { useCalendarMenu } from './calendar-menu.ts';

	let look: EmptyMenuNewEventProps = $props();

	const { scope, menu } = useCalendarMenu('EmptyMenuNewEvent', 'emptyMenu');
</script>

<!--
@component
A row of an `EventCalendar`'s `emptyMenu` that makes a new event at the time the
menu was opened on, by the calendar's `onCreateRequest`. It is nothing where there
isn't one.

```svelte
{#snippet emptyMenu(start, end)}
	<EmptyMenuNewEvent />
	<MenuItem label="New reminder" onclick={() => remind(start)} />
{/snippet}
```
-->
{#if scope.creates}
	<MenuItem {...look} label={scope.given.strings.newEvent} onclick={() => scope.create(menu.from, menu.to)} />
{/if}
