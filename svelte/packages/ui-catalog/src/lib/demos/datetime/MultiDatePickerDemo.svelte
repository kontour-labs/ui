<script lang="ts" module>
	import { flag } from '../../knobs.ts';
	import { decorated, decorations, day, fromToday, today } from './decorations.ts';

	export const knobs = [...decorated, flag('Up to 5')];
</script>

<script lang="ts">
	import { dayOfWeek, MultiDatePicker, useTheme, type LocalDate } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const theme = useTheme();
	// Two of them neighbours, to be seen as two days and not a stay.
	let suits = $state.raw<readonly LocalDate[]>([day(6, 15), day(6, 16), day(6, 25)]);
</script>

<MultiDatePicker
	bind:values={suits}
	name="suits"
	{today}
	isDateSelectable={(date) => fromToday(date) && dayOfWeek(date) !== 'sunday'}
	maxSelected={values['Up to 5'] ? 5 : null}
	chooserIcon={theme.icons.chevronDown}
	decorationFor={decorations(values, theme.formats)}
/>
