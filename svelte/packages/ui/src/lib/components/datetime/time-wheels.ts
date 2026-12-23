import type { LocalTime } from '../../locale/date-time.ts';
import { shortestTurn, wrapped } from './wheel.ts';

/** The time now on the reader's own clock: what a time picker's Now turns to. */
export function currentTime(): LocalTime {
	const now = new Date();
	return { hour: now.getHours(), minute: now.getMinutes() };
}

/** How far into its day a time is, in minutes. */
export const minuteOf = ({ hour, minute }: LocalTime): number => hour * 60 + minute;
const timeAt = (minutes: number): LocalTime => ({ hour: Math.floor(minutes / 60), minute: minutes % 60 });

export const sameTime = (a: LocalTime, b: LocalTime): boolean => minuteOf(a) === minuteOf(b);

/** `time` to the nearest `step` of the minutes, a half going up, and whether that was past midnight: 23:58 by fives is 00:00 tomorrow. */
export function nearestStep(time: LocalTime, step: number): { time: LocalTime; tomorrow: boolean } {
	const minute = Math.floor((time.minute * 2 + step) / (2 * step)) * step;
	const hour = minute >= 60 ? time.hour + 1 : time.hour;
	return { time: { hour: hour % 24, minute: minute >= 60 ? 0 : minute }, tomorrow: hour >= 24 };
}

/**
 * The earliest and the latest a time picker can say, on the steps of its minutes.
 *
 * An earliest after the day's last step leaves that step, and a latest before the
 * earliest leaves the earliest. Neither throws, because a bound worked out from
 * the time now crosses midnight, or the other bound, as the clock runs.
 */
export class TimeBounds {
	readonly bounded: boolean;
	readonly first: LocalTime;
	readonly last: LocalTime;

	constructor(earliest: LocalTime | null | undefined, latest: LocalTime | null | undefined, step: number) {
		const lastStep = 23 * 60 + Math.floor(59 / step) * step;
		// On the hour again in every hour, which a step that doesn't go into sixty isn't by itself.
		const up = (time: LocalTime) => {
			// A `PlainTime` has seconds, and a second into 9:07 is after it.
			const { second = 0 } = time as LocalTime & { second?: number };
			const at = minuteOf(time) + (second > 0 ? 1 : 0);
			const [hour, minute] = [Math.floor(at / 60), Math.ceil((at % 60) / step) * step];
			return Math.min(lastStep, hour * 60 + (minute >= 60 ? 60 : minute));
		};
		const first = earliest ? up(earliest) : 0;
		this.bounded = Boolean(earliest || latest);
		this.first = timeAt(first);
		this.last = latest ? timeAt(Math.max(first, latest.hour * 60 + Math.floor(latest.minute / step) * step)) : timeAt(lastStep);
	}

	/** The nearest there is to a time. */
	clamp(time: LocalTime): LocalTime {
		if (minuteOf(time) < minuteOf(this.first)) return this.first;
		return minuteOf(time) > minuteOf(this.last) ? this.last : time;
	}
	/** Whether any of an hour, of the twenty-four, is inside them. */
	allowsHour(hour: number): boolean {
		return hour >= this.first.hour && hour <= this.last.hour;
	}
	allows(time: LocalTime): boolean {
		return minuteOf(time) >= minuteOf(this.first) && minuteOf(time) <= minuteOf(this.last);
	}
	/** Whether any of the morning, or of the afternoon, is. */
	allowsHalf(afternoon: boolean): boolean {
		return afternoon ? this.last.hour >= 12 : this.first.hour < 12;
	}
}

/**
 * Whether the hours turned from one row to another, the short way, go from the
 * morning into the afternoon or back: from 11 to 12, or 11 to 0 in Japan. Counted
 * along the way, because a flick passes several rows in a frame.
 */
export function passesPeriodChange(hours: readonly number[], from: number, to: number): boolean {
	if (from === to || hours[from] === undefined || hours[to] === undefined) return false;
	const turn = shortestTurn(from, to, hours.length);
	let changes = 0;
	for (let gone = 0; gone !== turn; gone += Math.sign(turn)) {
		const [a, b] = [gone, gone + Math.sign(turn)].map((by) => hours[wrapped(from + by, hours.length)]! % 12);
		if (Math.abs(a! - b!) === 11) changes++;
	}
	return changes % 2 === 1;
}
