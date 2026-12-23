<script lang="ts" module>
	import type { LocalDate } from '../../locale/date-time.ts';
	import type { CalendarPickerProps } from './CalendarFrame.svelte';

	export interface MultiDatePickerProps extends CalendarPickerProps {
		/** The days chosen, in any order. `bind:values` keeps yours in step. */
		values?: readonly LocalDate[];
		/** Hears all of them after each press, earliest first. */
		onValuesChange?: (values: LocalDate[]) => void;
		/** The most that can be chosen, or `null` for as many as there are. Then the rest can't be, until one is let go. */
		maxSelected?: number | null;
		/** The name a form sends each of them under, as `2026-06-18`. */
		name?: string;
	}
</script>

<script lang="ts">
	import { untrack } from 'svelte';
	import { isoDate, sameDate } from '../../locale/date-maths.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { onFormReset } from '../selection/native-input.ts';
	import { sorted, toggled, writeDays } from './calendar-days.ts';
	import CalendarFrame from './CalendarFrame.svelte';
	import { OwnNavigation } from './calendar-navigation.svelte.ts';

	const theme = useTheme();

	let {
		values = $bindable([]),
		onValuesChange,
		maxSelected = null,
		disabled = false,
		today = null,
		isDateSelectable = () => true,
		formats = theme.formats,
		navigation,
		name,
		...rest
	}: MultiDatePickerProps = $props();

	const own = new OwnNavigation(() => sorted(values)[0] ?? today);
	const initial = untrack(() => values);
	const days = $derived(sorted(values));
	const full = $derived(maxSelected !== null && days.length >= maxSelected);
	$effect.pre(() => {
		if (maxSelected !== null && maxSelected < 1) throw new Error(`MultiDatePicker: maxSelected is the most days that can be chosen, one at least, and not ${maxSelected}. Leave it out for no limit.`);
	});

	const chosen = (date: LocalDate) => days.some((it) => sameDate(it, date));

	function toggle(date: LocalDate) {
		const next = toggled(days, date);
		values = next;
		onValuesChange?.(next);
	}
</script>

<!--
@component
A calendar to pick several separate days from: every day that suits, of which one
will be settled on later.

```svelte
<MultiDatePicker bind:values={suits} {today} maxSelected={5} />
```

A press chooses a day, and another lets it go. Each is a circle of its own, even
beside another: Monday or Tuesday, and not Monday to Tuesday, which is a
`DateRangePicker`'s. A line under the weeks says which are chosen, and once there
are `maxSelected` of them, why there can be no more.

On a form, a `MultiDateField` opens it in a `FieldPicker` with `done`.
-->
<!-- One that is chosen can always be let go, or a day gone past would be stuck in it. -->
<CalendarFrame
	{...rest}
	{disabled}
	{today}
	{formats}
	navigation={navigation ?? own.state}
	several
	isDateSelectable={(date) => chosen(date) || (!full && isDateSelectable(date))}
	isSelected={chosen}
	onTap={toggle}
	{@attach onFormReset(() => (values = initial))}
>
	{#snippet foot()}
		<p class="k-type-body-small" aria-live="polite" data-off={disabled ? '' : undefined}>
			{days.length ? theme.strings.daysChosen(formats.quantity(days.length), writeDays(days, formats)) : theme.strings.noDaysChosen}
			{#if full}<br />{theme.strings.upToDays(formats.quantity(maxSelected!))}{/if}
		</p>
		{#if name}
			{#each days as day (isoDate(day))}<input type="hidden" {name} value={isoDate(day)} {disabled} />{/each}
		{/if}
	{/snippet}
</CalendarFrame>

<style>
	p {
		margin: var(--k-spacing-xs) 0 0;
		padding-inline: var(--k-spacing-sm);
		text-box: var(--k-text-box, trim-both text);
		color: var(--k-colour-content-muted);
	}
	p[data-off] {
		color: var(--k-colour-content-disabled);
	}
</style>
