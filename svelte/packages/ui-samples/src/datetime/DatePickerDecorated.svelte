<script lang="ts">
	import { DatePicker, isoDate, useTheme, type DayDecoration, type LocalDate } from '@kontour-labs/ui';

	const theme = useTheme();
	let travelDate = $state<LocalDate | null>(null);

	const fares: Record<string, number> = { '2026-06-15': 42, '2026-06-16': 38 };
	const holidays = ['2026-06-08'];
	const booked = ['2026-06-16'];

	function decoration(date: LocalDate): DayDecoration | null {
		const day = isoDate(date);
		const fare = fares[day];
		if (fare === undefined && !holidays.includes(day) && !booked.includes(day)) return null;
		return {
			// The fare under the day, the cheapest in green, and said in words after the date.
			text: fare === undefined ? undefined : theme.formats.currency(fare, 'AUD'),
			textColour: fare !== undefined && fare < 40 ? 'success.solid' : undefined,
			// A dot for a trip already booked.
			dots: booked.includes(day) ? ['info.solid'] : [],
			// A public holiday in a colour of its own; the chosen day is drawn over it.
			containerColour: holidays.includes(day) ? 'warning.container' : undefined,
			// Green and blue on the chosen day too, not its ink.
			keepColours: true,
		};
	}
</script>

<DatePicker bind:value={travelDate} today={{ year: 2026, month: 6, day: 12 }} decorationFor={decoration} />
