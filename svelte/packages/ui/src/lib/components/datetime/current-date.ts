import type { LocalDate } from '../../locale/date-time.ts';

/**
 * Today, where this device is. On a server it is the server's own day, which may
 * not be the reader's: for a `today` that is drawn before the page has loaded, use
 * one the request says, or leave it out until `onMount`.
 */
export function currentDate(): LocalDate {
	const now = new Date();
	return { year: now.getFullYear(), month: now.getMonth() + 1, day: now.getDate() };
}
