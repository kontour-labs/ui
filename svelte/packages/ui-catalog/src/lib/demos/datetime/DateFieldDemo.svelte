<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [flag('Starts empty'), choice('Style', ['short', 'medium', 'long', 'full'], 'medium'), flag('Done on a phone', true)];
	/** Shown here too. */
	export const also = ['MultiDateField'];
</script>

<script lang="ts">
	import { DateField, DatePicker, FieldPicker, MultiDateField, MultiDatePicker, useTheme, type DateStyle, type LocalDate } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';
	import { day, fromToday, today } from './decorations.ts';

	let { values }: { values: KnobValues } = $props();
	const theme = useTheme();
	const empty = $derived(values['Starts empty'] === true);
	let date = $derived<LocalDate | null>(empty ? null : day(3, 14));
	let suits = $derived<readonly LocalDate[]>(empty ? [] : [day(6, 15), day(6, 16)]);
	let pickingDate = $state(false);
	let pickingSuits = $state(false);
</script>

<div>
	<DateField value={date} onclick={() => (pickingDate = true)} label="Post date" name="posted" dateStyle={values['Style'] as DateStyle} />
	<MultiDateField values={suits} onclick={() => (pickingSuits = true)} label="Days that suit" name="suits" />
</div>

<FieldPicker bind:visible={pickingDate} title="Post date">
	<DatePicker
		value={date}
		onValueChange={(picked) => {
			date = picked;
			pickingDate = false;
		}}
		{today}
		chooserIcon={theme.icons.chevronDown}
	/>
</FieldPicker>

<FieldPicker bind:visible={pickingSuits} title="Days that suit" done={values['Done on a phone'] === true}>
	<MultiDatePicker
		values={suits}
		onValuesChange={(picked) => (suits = picked)}
		{today}
		isDateSelectable={fromToday}
		chooserIcon={theme.icons.chevronDown}
	/>
</FieldPicker>

<style>
	div {
		display: flex;
		flex-direction: column;
		gap: var(--k-spacing-sm);
		width: 100%;
	}
</style>
