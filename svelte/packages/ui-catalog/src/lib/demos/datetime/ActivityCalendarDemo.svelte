<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const knobs = [
		choice('Look', ['GitHub', 'Minimal']),
		choice('Levels', ['Quantiles', 'Thresholds']),
		flag('Month labels', true),
		flag('Weekday labels', true),
		choice('Legend', ['none', 'steps', 'gradient'], 'steps'),
		choice('Marks', ['None', 'Holidays', 'Trips', 'Busy days', 'All', 'Rings']),
		choice('Cell size', ['Fits the width', '8', '12', '16', '20']),
	];

	const iso = (at: Date) => at.toISOString().slice(0, 10);

	/** A made-up year of trips, the same every time: quieter at weekends, with about a third of the days empty. */
	const activity = Object.fromEntries(
		Array.from({ length: 371 }, (_, back) => {
			const at = new Date(Date.UTC(2026, 5, 5 - back));
			const hash = Number(((BigInt(at.getTime() / 86_400_000) * 2_654_435_761n) >> 9n) % 13n);
			const count = Math.max(0, hash - 3);
			return [iso(at), at.getUTCDay() % 6 === 0 ? Math.floor(count / 3) : count];
		}),
	);

	/** Western Australia's, in the demo's year. */
	const holidays = new Set([
		'2026-01-01', '2026-01-26', '2026-03-02', '2026-04-03', '2026-04-06', '2026-04-27', '2026-06-01', '2025-09-29', '2025-12-25', '2025-12-26',
	]);
	const trips: Record<string, string> = {
		// A holiday as well, so with both it has a folded corner and a plane.
		'2026-01-26': 'Ferry to Rottnest',
		'2026-02-13': 'Flight to Sydney',
		'2026-02-17': 'Flight home',
		'2026-05-08': 'Flight to Broome',
	};
</script>

<script lang="ts">
	import { ActivityCalendar, useTheme, type ActivityLegend, type ActivityMark, type LocalDate } from '@kontour-labs/ui';
	import { IconPlane } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();

	const theme = useTheme();
	const end = { year: 2026, month: 6, day: 5 };
	let picked = $state.raw<LocalDate>();

	const keyOf = ({ year, month, day }: LocalDate) => iso(new Date(Date.UTC(year, month - 1, day)));
	const shows = (marks: string) => values['Marks'] === marks || values['Marks'] === 'All';
	function marksFor(date: LocalDate, count: number): ActivityMark[] {
		const key = keyOf(date);
		const trip = trips[key];
		return [
			...(shows('Holidays') && holidays.has(key) ? [{ corner: 'warning.solid', contentDescription: 'Public holiday' }] : []),
			...(shows('Trips') && trip ? [{ icon: IconPlane, fill: 'info.solid', contentDescription: trip }] : []),
			...(shows('Busy days') && count >= 8 ? [{ text: String(count), contentDescription: 'A busy day' }] : []),
			// On its own, not with the rest: two round each busy day.
			...(values['Marks'] === 'Rings' && count >= 8 ? [{ outline: 'warning.solid', contentDescription: 'Ruby' }, { outline: 'info.solid', contentDescription: 'Omar' }] : []),
		];
	}
</script>

<div style="display: grid; gap: var(--k-spacing-sm); width: 100%">
	<ActivityCalendar
		aria-label="Trips"
		{activity}
		{end}
		today={end}
		selected={picked}
		onDayClick={(day) => (picked = day)}
		{marksFor}
		levels={values['Levels'] === 'Thresholds' ? [1, 3, 6, 9] : 'quantiles'}
		colours={{ full: values['Look'] === 'GitHub' ? 'success.solid' : 'info.solid' }}
		cellSize={values['Cell size'] === 'Fits the width' ? undefined : Number(values['Cell size'])}
		showMonthLabels={values['Month labels'] === true}
		showWeekdayLabels={values['Weekday labels'] === true}
		legend={values['Legend'] as ActivityLegend}
	/>
	<output>{picked ? `${activity[keyOf(picked)] ?? 0} on ${theme.formats.date(picked)}` : ''}</output>
</div>
