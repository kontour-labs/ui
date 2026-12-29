<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { LocalTime } from '../../locale/date-time.ts';
	import type { LocaleFormats } from '../../locale/locale-formats.ts';

	export interface TimePickerProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** The time chosen. `bind:value` keeps yours in step. One the wheels can't show is moved to the nearest that they can. */
		value?: LocalTime;
		/** Hears every row a wheel passes, which is what to show. What should happen once is `onValueChangeFinished`'s. */
		onValueChange?: (value: LocalTime) => void;
		/** The wheels don't turn, and a form leaves it out. */
		disabled?: boolean;
		/** How many minutes apart the minutes are. Five makes sixty rows into twelve. */
		minuteStep?: number;
		/**
		 * Whether the hours and the minutes go round, as a clock does. The half of the
		 * day goes with the hours: 11 PM turned on is 12 AM. The minutes leave the hour
		 * as it is.
		 */
		infinite?: boolean;
		/** The earliest the wheels can be turned to: there are no rows before it. */
		earliest?: LocalTime | null;
		/** The latest, in the same way. */
		latest?: LocalTime | null;
		/** What the Now button turns to. The reader's own clock, where it is left out, and `null` for no button. */
		now?: (() => LocalTime) | null;
		/** How the time is written. The theme's, where it is left out. */
		formats?: LocaleFormats;
		/** A wheel has come to rest after the reader turned it, or they have all reached Now. Your own change doesn't call it. */
		onValueChangeFinished?: () => void;
		/** Its name in a form, which is sent `14:05`. */
		name?: string;
	}
</script>

<script lang="ts">
	import { untrack } from 'svelte';
	import { onFormReset } from '../selection/native-input.ts';
	import TimeWheels from './TimeWheels.svelte';

	let {
		value = $bindable({ hour: 0, minute: 0 }),
		onValueChange,
		minuteStep = 1,
		infinite = true,
		onValueChangeFinished,
		...rest
	}: TimePickerProps = $props();

	const first = untrack(() => value);
	const change = (next: LocalTime) => {
		value = next;
		onValueChange?.(next);
	};
</script>

<!--
@component
Picks a time of day, on wheels.

```svelte
<TimePicker bind:value={departAt} minuteStep={5} />
```

The clock is the theme's: 12 or 24 hours, the order they are in and the digits.
On a form, a `TimeField` opens one in a `FieldPicker`.
-->
<TimeWheels
	role={rest['aria-label'] || rest['aria-labelledby'] ? 'group' : undefined}
	{...rest}
	{value}
	{minuteStep}
	{infinite}
	onChange={change}
	onFinished={onValueChangeFinished}
	{@attach onFormReset(() => rest.name && change(first))}
/>
