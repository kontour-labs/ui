import { readFileSync } from 'node:fs';
import { expect, test } from 'vitest';
import { compareDates, dayOfWeek, daysInMonth, daysUntil, isoDate, isoTime, parseIsoDate, parseIsoTime, plusDays, plusMonths, sameDate } from './date-maths.ts';

type Cases = Record<'plusDays' | 'plusMonths' | 'daysUntil' | 'daysInMonth' | 'dayOfWeek', [string, string | number, string | number][]>;
const fixture = JSON.parse(readFileSync(new URL('../../../../../../design/fixtures/dates.json', import.meta.url), 'utf8')) as Cases;
const read = (text: string | number) => parseIsoDate(String(text))!;

test.each(fixture.plusDays)('%s and %i days', (from, days, to) => expect(isoDate(plusDays(read(from), Number(days)))).toBe(to));
test.each(fixture.plusMonths)('%s and %i months', (from, months, to) => expect(isoDate(plusMonths(read(from), Number(months)))).toBe(to));
test.each(fixture.daysUntil)('from %s to %s', (from, to, days) => expect(daysUntil(read(from), read(to))).toBe(days));
test.each(fixture.daysInMonth)('the days in the month of %s', (date, days) => expect(daysInMonth(read(date))).toBe(days));
test.each(fixture.dayOfWeek)('the weekday of %s', (date, day) => expect(dayOfWeek(read(date))).toBe(day));

test('only a date there is, and a time there is, are read', () => {
	expect(parseIsoDate('2026-02-29')).toBeUndefined();
	expect(parseIsoDate('2026-13-01')).toBeUndefined();
	expect(parseIsoDate('2026-00-01')).toBeUndefined();
	expect(parseIsoDate('5/6/2026')).toBeUndefined();
	expect(parseIsoTime('24:00')).toBeUndefined();
	expect(parseIsoTime('09:60')).toBeUndefined();
	expect(parseIsoTime('09:05:30')).toEqual({ hour: 9, minute: 5 });
	expect(isoTime({ hour: 9, minute: 5 })).toBe('09:05');
});

test('dates are compared by what they are, and not which object', () => {
	expect(compareDates(read('2026-06-05'), read('2026-07-01'))).toBeLessThan(0);
	expect(compareDates(read('2027-01-01'), read('2026-12-31'))).toBeGreaterThan(0);
	expect(sameDate(read('2026-06-05'), { year: 2026, month: 6, day: 5 })).toBe(true);
	expect(sameDate(null, null)).toBe(false);
});
