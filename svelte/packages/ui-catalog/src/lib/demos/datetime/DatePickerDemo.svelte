<script lang="ts" module>
	import { decorated, decorations, day, fromToday, today } from './decorations.ts';

	export const knobs = decorated;
</script>

<script lang="ts">
	import { DatePicker, isoDate, Text, useTheme } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const theme = useTheme();
	let depart = $state.raw(day(6, 18));
</script>

<div>
	<DatePicker
		value={depart}
		name="depart"
		onValueChange={(date) => (depart = date)}
		{today}
		isDateSelectable={fromToday}
		chooserIcon={theme.icons.chevronDown}
		decorationFor={decorations(values, theme.formats)}
	/>
	<Text textStyle="labelSmall" colour="contentMuted">{isoDate(depart)}</Text>
</div>

<style>
	div {
		display: flex;
		flex-direction: column;
		align-items: center;
		gap: var(--k-spacing-sm);
		width: 100%;
	}
</style>
