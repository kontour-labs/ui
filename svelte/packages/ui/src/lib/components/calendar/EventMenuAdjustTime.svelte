<script lang="ts" module>
	import type { MenuItemProps } from '../../overlay/MenuItem.svelte';

	export type EventMenuAdjustTimeProps = Pick<MenuItemProps, 'class' | 'style'>;
</script>

<script lang="ts">
	import MenuDivider from '../../overlay/MenuDivider.svelte';
	import MenuItem from '../../overlay/MenuItem.svelte';
	import { useCalendarMenu } from './calendar-menu.ts';
	import { minutesPerDay } from './wall-time.ts';

	let look: EventMenuAdjustTimeProps = $props();

	const { scope, menu } = useCalendarMenu('EventMenuAdjustTime', 'eventMenu');
	const { given } = scope;
	const { by, byDays, edges } = menu;
	const at = menu.at!;

	const movable = $derived(scope.movable(at.event));
	const resizable = $derived(scope.resizable(at.event) && edges);
	const move = (minutes: number) => () => scope.moveBy(at, minutes, undefined, byDays);
	const end = (minutes: number) => () => scope.moveBy(at, minutes, 'end', byDays);
	const step = $derived(byDays ? minutesPerDay : given.snap);
</script>

<!--
@component
A row of an `EventCalendar`'s `eventMenu`: when the event is. Under a finger it is
one row, which gives the event handles to drag its start and its end by. Opened
from the keyboard, where nothing is dragged, it is a row for each way the event can
go. With a mouse, which has the edges already, it is nothing.

```svelte
<EventCalendar {state} {events} {onEventResize}>
	{#snippet eventMenu(event)}
		<MenuItem label="Duplicate" onclick={() => duplicate(event)} />
		<EventMenuAdjustTime />
		<EventMenuDelete />
	{/snippet}
</EventCalendar>
```
-->
{#if by === 'touch' && resizable}
	<MenuItem {...look} label={given.strings.adjustTime} onclick={() => (scope.active = at.event.id)} />
{:else if by === 'keyboard'}
	{#if movable}
		{#if !byDays && !at.event.allDay}
			<MenuItem {...look} label={given.strings.moveEarlier} onclick={move(-given.snap)} />
			<MenuItem {...look} label={given.strings.moveLater} onclick={move(given.snap)} />
		{/if}
		<MenuItem {...look} label={given.strings.moveToPreviousDay} onclick={move(-minutesPerDay)} />
		<MenuItem {...look} label={given.strings.moveToNextDay} onclick={move(minutesPerDay)} />
	{/if}
	{#if resizable}
		<MenuItem {...look} label={given.strings.makeLonger} onclick={end(step)} />
		<MenuItem {...look} label={given.strings.makeShorter} onclick={end(-step)} />
	{/if}
	{#if (movable || resizable) && scope.deletable(at.event)}<MenuDivider />{/if}
{/if}
