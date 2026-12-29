<script lang="ts">
	import { ActivityCalendar, type ActivityMark, type LocalDate } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, ...rest }: SpecimenProps = $props();

	const end = { year: 2026, month: 6, day: 5 };
	// The same ten weeks as Compose's, whose days are counted back from the end.
	const activity = Object.fromEntries(
		Array.from({ length: 70 }, (_, back) => [
			new Date(Date.UTC(2026, 5, 5 - back)).toISOString().slice(0, 10),
			(back * 7 + Math.floor(back / 3)) % 5,
		]),
	);
	const marksFor = ({ month, day }: LocalDate): ActivityMark[] => {
		if (month === 6 && day === 1) return [{ corner: 'warning.solid', contentDescription: 'Public holiday' }];
		if (month === 5 && day === 26) return [{ dot: 'info.solid', contentDescription: 'Trip' }];
		return [];
	};
</script>

<ActivityCalendar {activity} {end} weeks={10} today={end} {marksFor} {disabled} onDayClick={onactivate} {...rest} />
