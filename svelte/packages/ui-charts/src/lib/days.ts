import type { DayOfWeek, LocalDate } from '@kontour-labs/ui';

const day = 86_400_000;

export const weekdays: readonly DayOfWeek[] = ['monday', 'tuesday', 'wednesday', 'thursday', 'friday', 'saturday', 'sunday'];

/** A date as a number to plot: how many days it is from the first of January 1970. */
export function dayOfDate({ year, month, day: on }: LocalDate): number {
	const at = new Date(0);
	// `Date.UTC` reads the year 26 as 1926.
	at.setUTCFullYear(year, month - 1, on);
	return Math.round(at.getTime() / day);
}

export function dateOfDay(days: number): LocalDate {
	const at = new Date(Math.round(days) * day);
	return { year: at.getUTCFullYear(), month: at.getUTCMonth() + 1, day: at.getUTCDate() };
}
