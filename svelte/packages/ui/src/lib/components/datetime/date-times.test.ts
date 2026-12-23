import { describe, expect, it } from 'vitest';
import { at, DateTimeBounds, isoDateTime, sameDateTime } from './date-times.ts';

const day = (day: number) => ({ year: 2026, month: 6, day });
const on = (date: number, hour: number, minute = 0) => at(day(date), { hour, minute });

describe('a date and a time as one', () => {
	it('is written as a form sends it', () => {
		expect(isoDateTime(on(8, 9, 5))).toBe('2026-06-08T09:05');
	});
	it('takes the parts of an object that keeps them out of reach', () => {
		class Plain {
			get year() { return 2026; }
			get month() { return 6; }
			get day() { return 8; }
			get hour() { return 9; }
			get minute() { return 5; }
		}
		expect(at(new Plain(), new Plain())).toEqual(on(8, 9, 5));
		expect(sameDateTime(new Plain(), on(8, 9, 5))).toBe(true);
	});
});

describe('the earliest and the latest', () => {
	const bounds = new DateTimeBounds(on(10, 9, 7), on(20, 17, 30), 5);
	it('refuse the days outside them and no others', () => {
		expect([9, 10, 15, 20, 21].map((it) => bounds.allowsDay(day(it)))).toEqual([false, true, true, true, false]);
	});
	it('bound the time on their own days, which are whole between them', () => {
		expect(bounds.earliestOn(day(10))).toMatchObject({ hour: 9, minute: 7 });
		expect([bounds.earliestOn(day(11)), bounds.latestOn(day(10)), bounds.latestOn(day(19))]).toEqual([null, null, null]);
		expect(bounds.latestOn(day(20))).toMatchObject({ hour: 17, minute: 30 });
	});
	it('move what is outside them to the nearest inside, on the steps of the minutes', () => {
		expect(bounds.clamp(on(3, 12))).toEqual(on(10, 12));
		expect(bounds.clamp(on(3, 8))).toEqual(on(10, 9, 10));
		expect(bounds.clamp(on(10, 9))).toEqual(on(10, 9, 10));
		expect(bounds.clamp(on(25, 23))).toEqual(on(20, 17, 30));
		expect(bounds.clamp(on(12, 23, 58))).toEqual(on(12, 23, 58));
	});
});
