<script lang="ts" module>
	import type { LocalDate } from '../../locale/date-time.ts';
	import type { CalendarPickerProps } from './CalendarFrame.svelte';

	export interface DatePickerProps extends CalendarPickerProps {
		/** The day chosen, or `null` for none yet. `bind:value` keeps yours in step. */
		value?: LocalDate | null;
		/** Called with the new day whenever the reader chooses one. */
		onValueChange?: (value: LocalDate) => void;
		/** The name a form sends the date under, as `2026-06-18`. */
		name?: string;
	}
</script>

<script lang="ts">
	import { untrack } from 'svelte';
	import { isoDate, sameDate } from '../../locale/date-maths.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { onFormReset } from '../selection/native-input.ts';
	import CalendarFrame from './CalendarFrame.svelte';
	import { OwnNavigation } from './calendar-navigation.svelte.ts';

	const theme = useTheme();

	let {
		value = $bindable(null),
		onValueChange,
		disabled = false,
		today = null,
		formats = theme.formats,
		navigation,
		name,
		...rest
	}: DatePickerProps = $props();

	const own = new OwnNavigation(() => value ?? today);
	const initial = untrack(() => value);

	function choose(date: LocalDate) {
		value = date;
		onValueChange?.(date);
	}
</script>

<!--
@component
A calendar to pick a day from.

```svelte
<DatePicker
	bind:value={depart}
	{today}
	isDateSelectable={(date) => compareDates(date, today) >= 0}
	chooserIcon={theme.icons.chevronDown}
/>
```

Its weeks scroll up and down, for as many years as there are, and the month that
most of them are in is in the header. An arrow goes to the next, and `chooserIcon`
opens wheels to go further.

With the keyboard the whole calendar is one stop: arrows go from day to day, Home
and End to the ends of the week, Page Up and Page Down from month to month, and
with Shift from year to year.

It is as tall as its weeks, so put it in something that scrolls. On a form, a
`DateField` opens it in a `FieldPicker`.
-->
<CalendarFrame
	{...rest}
	{disabled}
	{today}
	{formats}
	navigation={navigation ?? own.state}
	isSelected={(date) => sameDate(date, value)}
	onTap={choose}
	{@attach onFormReset(() => (value = initial))}
>
	{#snippet foot()}
		{#if name && value}<input type="hidden" {name} value={isoDate(value)} {disabled} />{/if}
	{/snippet}
</CalendarFrame>
