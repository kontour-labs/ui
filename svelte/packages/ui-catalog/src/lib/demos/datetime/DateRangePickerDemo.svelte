<script lang="ts" module>
	import { decorated, decorations, day, today } from './decorations.ts';

	export const knobs = decorated;
</script>

<script lang="ts">
	import { DateRangePicker, useTheme, type LocalDate } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const theme = useTheme();
	let start = $state.raw<LocalDate | null>(day(6, 9));
	let end = $state.raw<LocalDate | null>(day(6, 21));
</script>

<DateRangePicker bind:start bind:end startName="from" endName="to" {today} chooserIcon={theme.icons.chevronDown} decorationFor={decorations(values, theme.formats)} />
