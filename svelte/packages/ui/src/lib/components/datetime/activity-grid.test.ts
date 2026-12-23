import { readFileSync } from 'node:fs';
import { expect, test } from 'vitest';
import { isoDate, parseIsoDate } from '../../locale/date-maths.ts';
import type { DayOfWeek } from '../../locale/date-time.ts';
import { ActivityGrid, levelOf, quantileBounds } from './activity-grid.ts';

interface Range {
	end: string;
	weeks: number;
	start?: string;
	firstDayOfWeek: DayOfWeek;
}
interface Cases {
	grids: (Range & { firstShown: string; dates: [number, number, string | null][]; cells: [string, [number, number] | null][] })[];
	months: (Range & { columns: number; labels: [number, number][] })[];
	quantiles: { counts: number[]; levels: number; bounds: number[] }[];
	levels: { bounds: number[]; of: [number, number][] }[];
}
const cases = JSON.parse(readFileSync(new URL('../../../../../../../design/fixtures/activity-grid.json', import.meta.url), 'utf8')) as Cases;
const read = (text: string) => parseIsoDate(text)!;
const gridOf = ({ end, weeks, start, firstDayOfWeek }: Range) => new ActivityGrid(read(end), weeks, start ? read(start) : undefined, firstDayOfWeek);

test.each(cases.grids)('$weeks weeks from $firstDayOfWeek to $end', (each) => {
	const grid = gridOf(each);
	expect(isoDate(grid.firstShown)).toBe(each.firstShown);
	for (const [column, row, date] of each.dates) {
		const at = grid.dateAt(column, row);
		expect(at ? isoDate(at) : null, `${column}, ${row}`).toBe(date);
	}
	for (const [date, cell] of each.cells) expect(grid.cellOf(read(date)) ?? null, date).toEqual(cell);
});

test.each(cases.months)('$weeks weeks of months $columns columns wide', (each) => {
	expect(gridOf(each).monthLabels(() => each.columns)).toEqual(each.labels);
});

test.each(cases.quantiles)('$counts in $levels', ({ counts, levels, bounds }) => expect(quantileBounds(counts, levels)).toEqual(bounds));

test.each(cases.levels)('levels from $bounds', ({ bounds, of }) => {
	for (const [count, level] of of) expect(levelOf(count, bounds), String(count)).toBe(level);
});
