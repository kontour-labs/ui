import { describe, expect, it } from 'vitest';
import type { LocalDate } from '../../locale/date-time.ts';
import { dayOfWeek, isoDate, parseIsoDate } from '../../locale/date-maths.ts';
import { englishFormats, localeFormats } from '../../locale/locale-formats.ts';
import { shortDay } from '../../locale/short-days.ts';
import { englishStrings } from '../../theme/generated/strings.ts';
import { dayLabel, rangePosition, rangeTapped, shortenedDays, startingOn, toggled, writeDays } from './calendar-days.ts';
import { dayMove, landing } from './day-keys.ts';

const on = (date: string): LocalDate => parseIsoDate(date)!;
const english = englishFormats();

describe('a range', () => {
	const tapped = (...[day, start, end]: (string | null)[]) =>
		rangeTapped(on(day!), start ? on(start) : null, end ? on(end) : null).map((it) => it && isoDate(it));

	it('begins with one press and ends with the next', () => {
		expect(tapped('2026-06-10', null, null)).toEqual(['2026-06-10', null]);
		expect(tapped('2026-06-14', '2026-06-10', null)).toEqual(['2026-06-10', '2026-06-14']);
		expect(tapped('2026-06-10', '2026-06-10', null)).toEqual(['2026-06-10', '2026-06-10']);
	});
	it('begins again before its start, and once it is whole', () => {
		expect(tapped('2026-06-08', '2026-06-10', null)).toEqual(['2026-06-08', null]);
		expect(tapped('2026-06-12', '2026-06-10', '2026-06-14')).toEqual(['2026-06-12', null]);
	});
	it('says where each day is in it', () => {
		const at = (day: string) => rangePosition(on(day), on('2026-06-29'), on('2026-07-02'));
		expect(['2026-06-28', '2026-06-29', '2026-07-01', '2026-07-02', '2026-07-03'].map(at)).toEqual(['none', 'start', 'middle', 'end', 'none']);
		expect(rangePosition(on('2026-06-29'), on('2026-06-29'), null)).toBe('startAndEnd');
	});
});

describe('days written as a list', () => {
	const days = ['2026-12-14', '2026-12-15', '2027-01-02'].map(on);

	it('name a month once, where it changes', () => {
		expect(writeDays(['2026-12-14', '2026-12-15'].map(on), english)).toBe('Mon 14 and Tue 15 Dec');
		expect(writeDays(['2026-06-25', '2026-07-02'].map(on), english)).toBe('Thu 25 Jun and Thu 2 Jul');
	});
	it('get shorter a day at a time, and count the rest', () => {
		const written = shortenedDays(days, english, englishStrings);
		expect(written).toHaveLength(3);
		expect(written.at(-1)).toMatch(/^Mon 14 Dec.* and 2 more$/);
	});
	it('are the language’s own', () => {
		expect(shortDay(localeFormats('de'), on('2026-12-14'))).toMatch(/^Mo.*14\. Dez/);
		expect(shortDay(localeFormats('ja'), on('2026-12-14'), { month: false })).toContain('14日');
	});
});

it('a day is taken out by the press that would have put it in', () => {
	const days = [on('2026-06-10'), on('2026-06-12')];
	expect(toggled(days, on('2026-06-10')).map(isoDate)).toEqual(['2026-06-12']);
	expect(toggled(days, on('2026-06-11')).map(isoDate)).toContain('2026-06-11');
});

it('what is said of a day has its decoration, in words if it has them', () => {
	const said = (decoration: object) => dayLabel(on('2026-06-13'), 'middle', decoration, english, englishStrings);
	expect(said({ text: '$46' })).toBe('Saturday, 13 June 2026, In range, $46');
	expect(said({ text: '$46', contentDescription: '46 dollars' })).toBe('Saturday, 13 June 2026, In range, 46 dollars');
});

describe('keys', () => {
	const weeks = startingOn(english, 'sunday').conventions;
	const go = (key: string, from: string, allows = (_: LocalDate) => true, { shift = false, rtl = false } = {}) => {
		const to = landing(dayMove(key, shift, on(from), weeks, rtl)!, allows);
		return to && isoDate(to);
	};

	it('go to the ends of the week the calendar shows', () => {
		expect(go('Home', '2026-06-17')).toBe('2026-06-14');
		expect(go('End', '2026-06-17')).toBe('2026-06-20');
	});
	it('go to the last day of a month without the one they were on', () => {
		expect(go('PageDown', '2026-01-31')).toBe('2026-02-28');
		expect(go('PageUp', '2028-02-29', undefined, { shift: true })).toBe('2027-02-28');
	});
	it('keep to the weekday past days that can’t be chosen', () => {
		expect(go('ArrowDown', '2026-06-17', (day) => day.month === 8)).toBe('2026-08-05');
		expect(go('ArrowRight', '2026-06-19', (day) => !['saturday', 'sunday'].includes(dayOfWeek(day)))).toBe('2026-06-22');
	});
	it('come back towards where they were when a month has none, and stay when there is nowhere', () => {
		const until = (day: LocalDate) => isoDate(day) <= '2026-07-03';
		expect(go('PageDown', '2026-06-17', until)).toBe('2026-07-03');
		expect(go('ArrowRight', '2026-07-03', until)).toBeUndefined();
	});
	it('are turned right to left, and leave the rest alone', () => {
		expect(go('ArrowLeft', '2026-06-17', undefined, { rtl: true })).toBe('2026-06-18');
		expect(dayMove('a', false, on('2026-06-17'), weeks, false)).toBeUndefined();
	});
});
