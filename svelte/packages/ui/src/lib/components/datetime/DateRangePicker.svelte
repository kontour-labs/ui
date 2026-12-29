<script lang="ts" module>
	import type { LocalDate } from '../../locale/date-time.ts';
	import type { CalendarPickerProps } from './CalendarFrame.svelte';

	export interface DateRangePickerProps extends CalendarPickerProps {
		/** The first day, or `null` for none yet. `bind:start` keeps yours in step. */
		start?: LocalDate | null;
		/** The last day, or `null` where there is only a first so far. `bind:end` keeps yours in step. */
		end?: LocalDate | null;
		/** Hears both, and each day that a drag crosses. */
		onRangeChange?: (start: LocalDate, end: LocalDate | null) => void;
		/** The names a form sends them under, as `2026-06-18`. */
		startName?: string;
		/** The name a form sends the last day under. */
		endName?: string;
	}
</script>

<script lang="ts">
	import { untrack } from 'svelte';
	import { isoDate } from '../../locale/date-maths.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { onFormReset } from '../selection/native-input.ts';
	import { rangeTapped } from './calendar-days.ts';
	import CalendarFrame from './CalendarFrame.svelte';
	import { OwnNavigation } from './calendar-navigation.svelte.ts';

	const theme = useTheme();

	let {
		start = $bindable(null),
		end = $bindable(null),
		onRangeChange,
		disabled = false,
		today = null,
		formats = theme.formats,
		navigation,
		startName,
		endName,
		...rest
	}: DateRangePickerProps = $props();

	const own = new OwnNavigation(() => start ?? today);
	const initial = untrack(() => [start, end]);

	function choose(from: LocalDate, to: LocalDate | null) {
		start = from;
		end = to;
		onRangeChange?.(from, to);
	}
</script>

<!--
@component
A calendar to pick a first and a last day from.

```svelte
<DateRangePicker bind:start bind:end {today} />
```

A press chooses the first day and the next one the last. One before the first
begins again from there. `end` is `null` in between, so a stay can be shown half
chosen.

It can be drawn in one go as well, over as many months as it needs: with a mouse,
drag from the first day to the last. A finger scrolls the weeks, so it sets off
sideways, or holds a day for a moment first. Either end of a range that is there
can be picked up and moved, or tapped to begin again from there, and near the top or the foot the weeks scroll under it.

The keyboard is a `DatePicker`'s, with a press for each end.
-->
<CalendarFrame
	{...rest}
	{disabled}
	{today}
	{formats}
	navigation={navigation ?? own.state}
	isSelected={() => false}
	range={[start, end]}
	onTap={(date) => choose(...rangeTapped(date, start, end))}
	onDrag={(from, to) => {
		own.stay(from);
		choose(from, to);
	}}
	{@attach onFormReset(() => ([start, end] = initial as [LocalDate | null, LocalDate | null]))}
>
	{#snippet foot()}
		{#if startName && start}<input type="hidden" name={startName} value={isoDate(start)} {disabled} />{/if}
		{#if endName && end}<input type="hidden" name={endName} value={isoDate(end)} {disabled} />{/if}
	{/snippet}
</CalendarFrame>
