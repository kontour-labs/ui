import { dayOfWeek, isoDate, type DayDecoration, type LocalDate, type LocaleFormats } from '@kontour-labs/ui';
import { IconPlane } from '@tabler/icons-svelte-runes';
import { flag, type KnobValues } from '../../knobs.ts';

/** Not the real one, or a picture of a calendar would be another every day. */
export const today: LocalDate = { year: 2026, month: 6, day: 12 };
export const day = (month: number, on: number): LocalDate => ({ year: 2026, month, day: on });
export const fromToday = (date: LocalDate): boolean => isoDate(date) >= isoDate(today);

export const decorated = [flag('Fares'), flag('Keep colours')];

/** A fare for most days from today on, a little cheaper midweek, with a holiday in a colour of its own and dots for trips that are booked. */
export function decorations(values: KnobValues, formats: LocaleFormats): ((date: LocalDate) => DayDecoration | null) | undefined {
	if (!values['Fares']) return undefined;
	return (date) => {
		const midweek = ['tuesday', 'wednesday', 'thursday'].includes(dayOfWeek(date));
		const fare = !fromToday(date) || date.day % 7 === 0 ? undefined : 30 + ((date.day * 7) % 25) - (midweek ? 6 : 0);
		const holiday = isoDate(date) === '2026-06-08';
		const trip = date.day === 15 || date.day === 19;
		if (fare === undefined && !holiday && !trip) return null;
		return {
			text: fare === undefined ? undefined : formats.currency(fare, 'AUD').split('.')[0],
			textColour: fare !== undefined && fare < 30 ? 'success.solid' : undefined,
			icon: date.day === 15 ? IconPlane : undefined,
			iconColour: 'info.solid',
			dots: trip ? ['info.solid'] : [],
			containerColour: holiday ? 'warning.container' : undefined,
			keepColours: values['Keep colours'] === true,
		};
	};
}
