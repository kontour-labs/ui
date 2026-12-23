import { readFileSync } from 'node:fs';
import { expect, test } from 'vitest';
import { isoDate, isoTime, parseIsoDate, parseIsoTime } from '../../locale/date-maths.ts';
import type { DayOfWeek } from '../../locale/date-time.ts';
import { allDayEvent, counted, type Counted } from './calendar-event.ts';
import { threeDaysLanding } from './landing.ts';
import { dominantMonth, eventHeight, eventLines, linesIn, mostWeeksIn, rowHeight, weekForMonth, zoomAnchor } from './month-maths.ts';
import { CalendarPeriods, offered, type CalendarView } from './periods.ts';
import { scheduledOn, scheduleItems, scheduleRowFor } from './schedule.ts';
import { layoutTimedDay } from './timed-layout.ts';
import { dateOfDay, epochDay, epochMinute, floorTo, minutesPerDay, momentOf, movedStart, resizedEnd, resizedStart, roundTo } from './wall-time.ts';
import { barRows, packWeek, weekItems } from './week-packing.ts';

type Event = [id: string, start: string, end: string, allDay?: 'allDay'];
type Resize = [start: string, end: string, proposed: string, step: number, to: string];

interface Cases {
	days: { of: string; day: string; least: number; cascade?: number; events: Event[]; placed: unknown[][] }[];
	rows: { of: string; from: string; days: number; most: number; lines: boolean; events: Event[]; placed: unknown[][]; more: number[]; shownRows: number[] }[];
	resizedEnd: Resize[];
	resizedStart: Resize[];
	movedStart: [string, number, string, boolean, number, string][];
	periods: [DayOfWeek, number, string, CalendarView, string, string, string, string][];
	schedule: { from: string; to: string; today: string | null; events: Event[]; rows: string[][] }[];
	dominant: [DayOfWeek, string, number, string, string][];
}
const cases = JSON.parse(readFileSync(new URL('../../../../../../../design/fixtures/event-layout.json', import.meta.url), 'utf8')) as Cases;

const moment = (text: string) => ({ ...parseIsoDate(text.slice(0, 10))!, ...parseIsoTime(text.slice(11))! });
const minute = (text: string) => epochMinute(moment(text));
const day = (text: string) => epochDay(parseIsoDate(text)!);
const said = (minutes: number) => `${isoDate(momentOf(minutes))}T${isoTime(momentOf(minutes))}`;
const event = ([id, start, end, allDay]: Event): Counted => counted({ id, title: id, start: moment(start), end: moment(end), allDay: !!allDay });
const ends = (before: boolean, after: boolean) => `${before ? '<' : ''}${after ? '>' : ''}`;

test.each(cases.days)("a day's hours: $of", (each) => {
	const placed = layoutTimedDay(day(each.day), each.events.map(event), each.least, each.cascade);
	expect(placed.map((it) => [it.at.event.id, it.start, it.end, it.lane, it.lanes, it.span, it.depth, ends(it.clippedStart, it.clippedEnd)])).toEqual(each.placed);
});

test.each(cases.rows)('a row of days: $of', (each) => {
	const events = each.events.map(event);
	const pack = packWeek(weekItems(day(each.from), events, each.lines, each.days), each.most, each.days, barRows(events, each.lines));
	expect(pack.placed.map(({ item, row }) => [item.at.event.id, row, item.from, item.to, ends(item.continuesBefore, item.continuesAfter)])).toEqual(each.placed);
	expect(pack.more).toEqual(each.more);
	expect(pack.shownRows).toEqual(each.shownRows);
});

test('how far an end, a start and a whole event can go', () => {
	for (const [start, end, proposed, step, to] of cases.resizedEnd) expect(said(resizedEnd(minute(start), minute(end), minute(proposed), step)), `${start} to ${end}, at ${proposed}`).toBe(to);
	for (const [start, end, proposed, step, to] of cases.resizedStart) expect(said(resizedStart(minute(start), minute(end), minute(proposed), step)), `${start} to ${end}, at ${proposed}`).toBe(to);
	for (const [proposed, length, on, oneDay, step, to] of cases.movedStart) expect(said(movedStart(minute(proposed), length, day(on) * minutesPerDay, oneDay, step)), `${length} at ${proposed}`).toBe(to);
});

test('which dates each view shows', () => {
	for (const [first, weeks, anchor, view, date, start, end, next] of cases.periods) {
		const periods = new CalendarPeriods(first, weeks, day(anchor));
		const index = periods.indexOf(parseIsoDate(date)!, view);
		const shown = periods.datesOf(index, view);
		expect([isoDate(shown.start), isoDate(shown.end), isoDate(periods.datesOf(index + 1, view).start)], `${view} of ${date}`).toEqual([start, end, next]);
	}
});

test("a schedule's rows, and the one for a day", () => {
	for (const { from, to, today, events, rows } of cases.schedule) {
		const items = scheduleItems(events.map(event), day(from), day(to), today ? day(today) : undefined);
		expect(items.map((it) => ('month' in it ? [isoDate(it.month).slice(0, 7)] : [isoDate(it.date), ...it.events.map((at) => at.event.id)]))).toEqual(rows);
	}
	const { from, to, events } = cases.schedule[0]!;
	const items = scheduleItems(events.map(event), day(from), day(to), undefined);
	expect(items[scheduleRowFor(items, day('2026-11-01'))]).toHaveProperty('month');
	expect(items[scheduleRowFor(items, day('2026-10-14'))]).toHaveProperty('day', day('2026-10-14'));
	// Nothing on the 17th, so the next with something.
	expect(items[scheduleRowFor(items, day('2026-10-17'))]).toHaveProperty('day', day('2026-10-31'));
	expect(scheduleRowFor(items, day('2030-01-01'))).toBe(items.length - 1);
});

test('which month most of the days are in', () => {
	for (const [first, top, weeks, now, then] of cases.dominant) {
		const periods = new CalendarPeriods(first);
		const month = dominantMonth(periods, periods.weekOf(day(top)), weeks, periods.indexOf(parseIsoDate(now)!, 'month'));
		expect(isoDate(periods.startOf(month, 'month')), `${weeks} weeks from ${top}`).toBe(then);
	}
});

test('what a schedule says of when an event is', () => {
	const flight = event(['flight', '2026-10-21T22:00', '2026-10-23T06:00']);
	expect([21, 22, 23].map((it) => scheduledOn(flight, day(`2026-10-${it}`)))).toEqual(['times', 'allDay', 'until']);
	const toMidnight = event(['late', '2026-10-21T22:00', '2026-10-23T00:00']);
	expect(scheduledOn(toMidnight, day('2026-10-22'))).toBe('allDay');
});

test('an all-day event by its days runs to the midnight after the last', () => {
	const date = (on: number) => ({ year: 2026, month: 10, day: on });
	expect(allDayEvent({ id: 1, title: 'Trip', startDate: date(14), endDate: date(16) })).toMatchObject({ allDay: true, end: { ...date(17), hour: 0, minute: 0 } });
	expect(allDayEvent({ id: 1, title: 'Holiday', startDate: date(31) }).end).toEqual({ year: 2026, month: 11, day: 1, hour: 0, minute: 0 });
});

test('an event that ends before it starts is refused by name', () => {
	expect(() => event(['Backwards', '2026-10-14T10:00', '2026-10-14T09:00'])).toThrow(/"Backwards" ends before it starts/);
});

test('minutes go back over midnight, and before 1970', () => {
	expect(said(minute('2026-10-14T00:00') - 15)).toBe('2026-10-13T23:45');
	expect(said(minute('1969-12-31T23:59'))).toBe('1969-12-31T23:59');
	expect(floorTo(-1, 15)).toBe(-15);
	expect([roundTo(8, 15), roundTo(7, 15), roundTo(-8, 15)]).toEqual([15, 0, -15]);
});

test('a view that is not offered gives way to the nearest that is', () => {
	expect(offered('month', ['week', 'year'])).toBe('week');
	expect(offered('year', ['day', 'schedule'])).toBe('schedule');
	expect(offered('day', ['day'])).toBe('day');
	expect(offered('threeDays', ['year'])).toBeUndefined();
});

const sizes = { viewport: 720, date: 24, line: 14, pad: 2 };

test("a month's rows, and the lines its events have in them", () => {
	expect(rowHeight(sizes, 6)).toBe(120);
	expect(eventLines(120, sizes)).toBe(2);
	expect(eventLines(240, sizes)).toBe(3);
	expect(eventLines(60, sizes)).toBe(1);
	// Between two whole numbers of weeks, between their two heights.
	expect(eventHeight(sizes, 6, 6)).toBe(32);
	expect(eventHeight(sizes, 3, 6)).toBe(46);
	const between = eventHeight(sizes, 4.5, 6);
	expect(between).toBeGreaterThanOrEqual(eventHeight(sizes, 5, 6));
	expect(between).toBeLessThanOrEqual(eventHeight(sizes, 4, 6));
	expect([18, 32, 45.9, 46].map((height) => linesIn(height, sizes))).toEqual([1, 2, 2, 3]);
	// A short box has fewer weeks rather than ones that hold nothing.
	expect(mostWeeksIn({ ...sizes, viewport: 200 })).toBe(4);
	expect(mostWeeksIn({ ...sizes, viewport: 90 })).toBe(3);
});

test('what the fingers were over is still under them', () => {
	const top = zoomAnchor(100, 200, 200, 100, 150);
	expect(top + 200 / 150).toBeCloseTo(102);
	const panned = zoomAnchor(100, 200, 260, 100, 150);
	expect(panned + 260 / 150).toBeCloseTo(102);
	expect(zoomAnchor(100, 200, 200, 0, 150)).toBe(100);
});

test("a month's first week is at the top, unless the date's own would be off the bottom", () => {
	const periods = new CalendarPeriods('monday');
	const start = (week: number) => isoDate(dateOfDay(periods.startOfWeek(week)));
	expect(start(weekForMonth(periods, { year: 2026, month: 10, day: 28 }, 6))).toBe('2026-09-28');
	expect(start(weekForMonth(periods, { year: 2026, month: 10, day: 28 }, 3))).toBe('2026-10-12');
});

test('three days come to rest on any of them', () => {
	const flick = 1;
	expect(threeDaysLanding(0.4, 0.4, 0, flick, 3)).toBe(0);
	expect(threeDaysLanding(1.6, 1.6, 0, flick, 3)).toBe(2);
	expect(threeDaysLanding(0.2, 0.2, 1.1, flick, 3)).toBe(1);
	expect(threeDaysLanding(0.2, 0.2, 40, flick, 3)).toBe(3);
	expect(threeDaysLanding(-0.2, -0.2, -40, flick, 3)).toBe(-3);
	// Thrown back the other way from where it was dragged to.
	expect(threeDaysLanding(1.5, -0.1, -2, flick, 3)).toBe(1);
});
