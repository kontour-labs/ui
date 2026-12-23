import { compareDates, isoDate, isoTime, sameDate } from '../../locale/date-maths.ts';
import type { LocalDate, LocalDateTime, LocalTime } from '../../locale/date-time.ts';
import { currentDate } from './current-date.ts';
import { currentTime, minuteOf, sameTime, TimeBounds } from './time-wheels.ts';

/** The date and time now on the reader's own clock: what a date and time picker's Now turns to. */
export function currentDateTime(): LocalDateTime {
	return at(currentDate(), currentTime());
}

/** The two as one. Read a part at a time, since a `Temporal` object's can't be spread. */
export const at = ({ year, month, day }: LocalDate, { hour, minute }: LocalTime): LocalDateTime => ({ year, month, day, hour, minute });

/** As a form sends it, and as `<input type="datetime-local">` does: `2026-06-18T08:15`. */
export const isoDateTime = (value: LocalDateTime): string => `${isoDate(value)}T${isoTime(value)}`;

export const sameDateTime = (a: LocalDateTime, b: LocalDateTime): boolean => sameDate(a, b) && sameTime(a, b);

/** The earliest and the latest that can be chosen: whole days outside them can't be, and on their own days not the times past them. */
export class DateTimeBounds {
	readonly #earliest: LocalDateTime | null | undefined;
	readonly #latest: LocalDateTime | null | undefined;
	readonly #step: number;

	constructor(earliest: LocalDateTime | null | undefined, latest: LocalDateTime | null | undefined, step: number) {
		this.#earliest = earliest;
		this.#latest = latest;
		this.#step = step;
	}

	/** The time a day can't be before, and none on any but the earliest's own. */
	earliestOn(day: LocalDate): LocalTime | null {
		return this.#earliest && sameDate(this.#earliest, day) ? this.#earliest : null;
	}
	latestOn(day: LocalDate): LocalTime | null {
		return this.#latest && sameDate(this.#latest, day) ? this.#latest : null;
	}
	allowsDay(day: LocalDate): boolean {
		return (!this.#earliest || compareDates(day, this.#earliest) >= 0) && (!this.#latest || compareDates(day, this.#latest) <= 0);
	}
	/** A time on its day, moved to the nearest that the wheels could show. */
	onItsDay(value: LocalDateTime): LocalDateTime {
		const times = new TimeBounds(this.earliestOn(value), this.latestOn(value), this.#step);
		return times.bounded ? at(value, times.clamp(value)) : value;
	}
	/** A value outside them, moved to the nearest inside. One inside is as it was, between two steps or not. */
	clamp(value: LocalDateTime): LocalDateTime {
		const compare = (other: LocalDateTime) => compareDates(value, other) || minuteOf(value) - minuteOf(other);
		if (this.#earliest && compare(this.#earliest) < 0) return this.onItsDay(at(compareDates(value, this.#earliest) < 0 ? this.#earliest : value, value));
		if (this.#latest && compare(this.#latest) > 0) return this.onItsDay(at(compareDates(value, this.#latest) > 0 ? this.#latest : value, value));
		return value;
	}
}
