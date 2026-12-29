import type { Colour } from '../../theme/css.ts';

/** A `Rating`'s colours. Give `colours` the ones you want to change. */
export interface RatingColours {
	/** The marks up to the score. */
	filled: Colour;
	/** The rest. */
	empty: Colour;
	/** The marks up to the score while it is disabled. */
	filledDisabled: Colour;
	/** The rest while it is disabled. */
	emptyDisabled: Colour;
}

export interface RatingScale {
	count: number;
	allowHalf: boolean;
	allowZero: boolean;
}

/** What a key makes of a score, or `undefined` for a key that isn't one of its own. */
export function ratingKeyTarget(key: string, value: number, { count, allowHalf, allowZero }: RatingScale, rtl: boolean): number | undefined {
	const step = allowHalf ? 0.5 : 1;
	const least = allowZero ? 0 : step;
	if (key === 'Home') return least;
	if (key === 'End') return count;
	const forward = rtl ? -1 : 1;
	const direction = { ArrowRight: forward, ArrowLeft: -forward, ArrowUp: 1, ArrowDown: -1 }[key];
	if (direction === undefined) return undefined;
	// From one between two steps, an average, the next one along and not one and a bit.
	const on = direction > 0 ? Math.floor(value / step) * step : Math.ceil(value / step) * step;
	return Math.min(count, Math.max(least, on + direction * step));
}

/** The score at `x`, among marks laid out at `marks`, or `undefined` if there are none. */
export function ratingAt(x: number, marks: readonly { left: number; width: number }[], { allowHalf, allowZero }: RatingScale, rtl: boolean): number | undefined {
	const first = marks[0];
	if (!first || marks.every((mark) => mark.width <= 0)) return undefined;
	if (allowZero && (rtl ? x > first.left + first.width : x < first.left)) return 0;
	const away = marks.map((mark) => Math.abs(mark.left + mark.width / 2 - x));
	const index = away.indexOf(Math.min(...away));
	const mark = marks[index]!;
	const within = Math.min(1, Math.max(0, (x - mark.left) / mark.width));
	return allowHalf && (rtl ? 1 - within : within) < 0.5 ? index + 0.5 : index + 1;
}
