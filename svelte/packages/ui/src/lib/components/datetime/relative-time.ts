import type { LocaleFormats, RelativeUnit } from '../../locale/locale-formats.ts';

// What a countdown says, and when it next says something else. Compose's rules,
// kept apart from the component so that they can be tested without a clock.
// Every duration is in milliseconds, and one that is past is below zero.

const second = 1000;
const minute = 60 * second;
const hour = 60 * minute;
const day = 24 * hour;

/** In whole seconds, rounded up, as a countdown is shown: 3:59.98 is 4:00. */
export const secondsUp = (duration: number): number => Math.ceil(duration / second) * second + 0;

export interface RelativeParts {
	/** The whole phrase. */
	text: string;
	/** What comes before the number, and all of it where there is no number to roll. */
	prefix: string;
	/** Nothing where the phrase has no number that can be found once: "now", or a language that writes two as a word. */
	amount?: number;
	suffix: string;
}

/**
 * The phrase for what is left, split at its number. Where the number sits is
 * the language's to say, so it is looked for: `vor 4 Min.` puts a word before
 * it and `4分後` nothing.
 */
export function relativeParts(remaining: number, imminentThreshold: number, formats: LocaleFormats): RelativeParts {
	const absolute = Math.abs(remaining);
	if (absolute < imminentThreshold) {
		const now = formats.relativeNow();
		return { text: now, prefix: now, suffix: '' };
	}
	// Down, and not to the nearest: a bus said to be 2 minutes away when it is 90
	// seconds away is a bus missed.
	const [count, unit]: [number, RelativeUnit] =
		absolute < hour
			? [Math.max(1, Math.floor(absolute / minute)), 'minute']
			: absolute < day
				? [Math.floor(absolute / hour), 'hour']
				: [Math.floor(absolute / day), 'day'];
	const text = formats.relativeTime(remaining < 0 ? -count : count, unit);
	// As the reader writes it, in their digits and with their separators.
	const pieces = text.split(formats.integer(count));
	return pieces.length === 2 ? { text, prefix: pieces[0]!, amount: count, suffix: pieces[1]! } : { text, prefix: text, suffix: '' };
}

/**
 * How long until the phrase says something else. A millisecond past the boundary
 * on the way down, because two minutes exactly is still "in 2 min".
 */
export function untilNextChange(remaining: number, imminentThreshold: number): number {
	const absolute = Math.abs(remaining);
	if (absolute < imminentThreshold) return remaining + imminentThreshold;
	const unit = absolute < hour ? minute : absolute < day ? hour : day;
	const whole = Math.floor(absolute / unit) * unit;
	// Under one minute is "1 min" as well, so there is none lower to change to, and none above it before two.
	if (remaining < 0) return Math.max(whole + unit, 2 * minute) - absolute;
	const floor = unit === minute && whole < 2 * minute ? 0 : whole;
	return remaining - Math.max(floor, imminentThreshold) + 1;
}

/** How long to sleep with `left` to go. The change is worked out in the whole seconds shown, and taken back to the clock from there. */
export function sleepFor(left: number, imminentThreshold: number): number {
	const shown = secondsUp(left);
	return left - shown + secondsUp(untilNextChange(shown, imminentThreshold));
}

/** A length of time as HTML writes one, `PT4M`, which has no way to say that it is past. */
export function isoDuration(duration: number): string {
	const seconds = Math.abs(secondsUp(duration)) / second;
	const [hours, minutes, left] = [Math.floor(seconds / 3600), Math.floor(seconds / 60) % 60, seconds % 60];
	const text = `${hours ? `${hours}H` : ''}${minutes ? `${minutes}M` : ''}${left ? `${left}S` : ''}`;
	return `PT${text || '0S'}`;
}
