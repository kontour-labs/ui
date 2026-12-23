<script lang="ts">
	import { EventCalendar, EventCalendarState } from '@kontour-labs/ui';
	import { events, now, today } from '../../demos/datetime/calendar-events.ts';
	import type { SpecimenProps } from '../../specimen.ts';

	let { disabled, onactivate, style, ...rest }: SpecimenProps = $props();
	const state = new EventCalendarState({ initialDate: today });
</script>

<EventCalendar {state} {events} {now} {disabled} onDateClick={() => onactivate?.()} style="width: 260px; height: 480px; {style}" {...rest} />
