import { describe, expect, it } from 'vitest';
import { allDayEvent, counted } from './calendar-event.ts';
import { runOf } from './run-on.ts';
import { epochDay } from './wall-time.ts';
import { packWeek, weekItems } from './week-packing.ts';

const monday = epochDay({ year: 2026, month: 10, day: 12 });
const date = (day: number) => ({ year: 2026, month: 10, day });
const pack = (start: number, first: number, last: number) =>
	packWeek(weekItems(start, [counted(trip(first, last))], false), Infinity, 7);
const trips = new Map<string, ReturnType<typeof allDayEvent>>();
/** The same event each time, since a page knows it by that. */
function trip(first: number, last: number) {
	const key = `${first} ${last}`;
	if (!trips.has(key)) trips.set(key, allDayEvent({ id: 1, title: 'Trip', startDate: date(first), endDate: date(last) }));
	return trips.get(key)!;
}

describe('A bar that runs into the next week', () => {
	const [here, next] = [pack(monday, 17, 21), pack(monday + 7, 17, 21)];
	it('has its title at its start, at rest', () => {
		expect(runOf(here.placed[0]!, 7, 0, undefined, next)).toBe(0);
	});
	it('has one title between its two pieces, in one place on screen', () => {
		// Two days of it here and three there, with the screen a day into it.
		const mine = runOf(here.placed[0]!, 7, 6, undefined, next);
		const theirs = runOf(next.placed[0]!, 7, 6 - 7, here, undefined);
		expect(5 + mine * 2).toBeCloseTo(6);
		expect(7 + theirs * 3).toBeCloseTo(6);
	});
	it('takes its title along once its end gets to it', () => {
		expect(runOf(next.placed[0]!, 7, 5, here, undefined) * 3).toBeCloseTo(2);
	});
});

it('one that ends in its week has nowhere to run', () => {
	expect(runOf(pack(monday, 13, 16).placed[0]!, 7, 3, undefined, undefined)).toBe(0);
});
