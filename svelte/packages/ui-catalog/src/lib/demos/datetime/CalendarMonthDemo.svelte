<script lang="ts" module>
	import { flag } from '../../knobs.ts';

	export const knobs = [flag('Drag over days')];
</script>

<script lang="ts">
	import { CalendarMonth, compareDates, sameDate, type LocalDate, type RangePosition } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';
	import { day, today } from './decorations.ts';

	let { values }: { values: KnobValues } = $props();
	let picked = $state.raw(day(6, 18));
	let range = $state.raw<readonly [LocalDate, LocalDate]>([day(6, 9), day(6, 16)]);

	function position(date: LocalDate): RangePosition {
		const [from, to] = range;
		if (sameDate(from, to)) return sameDate(date, from) ? 'startAndEnd' : 'none';
		if (sameDate(date, from)) return 'start';
		if (sameDate(date, to)) return 'end';
		return compareDates(date, from) > 0 && compareDates(date, to) < 0 ? 'middle' : 'none';
	}
</script>

{#if values['Drag over days']}
	<CalendarMonth
		month={today}
		isSelected={() => false}
		rangePositionOf={position}
		onSelectedChange={(date) => (range = [date, date])}
		onDragSelect={(from, to) => (range = compareDates(from, to) <= 0 ? [from, to] : [to, from])}
		style="margin-inline: auto"
	/>
{:else}
	<CalendarMonth month={today} isSelected={(date) => sameDate(date, picked)} onSelectedChange={(date) => (picked = date)} style="margin-inline: auto" />
{/if}
