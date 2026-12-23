import { englishFormats, type DayOfWeek, type LocalDate } from '@kontour-labs/ui';
import { describe, expect, test } from 'vitest';
import fixture from '../../../../../design/fixtures/charts.json' with { type: 'json' };
import { ChartAxis } from './axis.ts';
import { boxOf } from './box-statistics.ts';
import { chartTable } from './data-table.ts';
import { dayOfDate } from './days.ts';
import { chartSummary, placeDescriptions } from './description.ts';
import { englishChartStrings } from './generated/strings.ts';
import { area, band, bar, box, cell, line, point, stem, type ChartInterpolation, type ChartMark, type ChartStacking } from './marks.ts';
import { ChartRecorder } from './model.ts';
import { linePath } from './paths.ts';
import { resolveChart, type ResolvedAxis } from './resolve.ts';
import { alignedTicks, dateTicks, instantTicks, niceTicks, trendOf, type Ticks } from './ticks.ts';

const formats = englishFormats();

/** As the fixture writes a number: to six places, and nothing for one that is missing. */
const six = (value: number | undefined) => (value === undefined || Number.isNaN(value) ? null : Math.round(value * 1e6) / 1e6 || 0);
const all = (values: readonly number[] | undefined) => values?.map(six) ?? null;
const dated = (text: string): LocalDate => {
	const [year, month, day] = text.split('-').map(Number) as [number, number, number];
	return { year, month, day };
};
const ticked = ({ values, low, high, fractionDigits }: Ticks) => ({ values: all(values), low: six(low), high: six(high), fractionDigits });

type Row = readonly [unknown, string, ...unknown[]];
interface Written {
	kind: string;
	stacking?: string;
	rows: readonly (readonly unknown[])[];
}
interface Axis {
	kind: string;
	title?: string;
}

const axisOf = ({ kind, title }: Axis) => (kind === 'number' ? ChartAxis.number({ title }) : kind === 'date' ? ChartAxis.date({ title }) : ChartAxis.category<string>({ title })) as ChartAxis<unknown>;

function markOf({ kind, stacking, rows: written }: Written): ChartMark<unknown, unknown> {
	const rows = written as readonly Row[];
	const x = ([at]: Row) => (typeof at === 'string' && /^\d{4}-/.test(at) ? dated(at) : at);
	const y = ([, , value]: Row) => value;
	const series = ([, name]: Row) => ({ name });
	const ends = { x, series, yStart: y, yEnd: ([, , , end]: Row) => end };
	const stacked = stacking as ChartStacking | undefined;
	switch (kind) {
		case 'line': return line(rows, { x, y, series });
		case 'area': return area(rows, { x, y, series, stacking: stacked });
		case 'bar': return bar(rows, { x, y, series, stacking: stacked });
		case 'lying': return bar(rows, { x: y, y: x, series, stacking: stacked });
		case 'range': return bar(rows, ends);
		case 'point': return point(rows, { x, y, series });
		case 'stem': return stem(rows, ends);
		case 'band': return band(rows, ends);
		case 'box': return box(rows, { x, samples: ([, , samples]) => samples as unknown[], series });
		case 'cell': return cell(rows, { x, y: ([, row]) => row, value: ([, , value]) => value as number });
		default: throw new Error(kind);
	}
}

function workOut(it: { x: Axis; y: Axis; marks: readonly Written[] }) {
	const [x, y] = [axisOf(it.x), axisOf(it.y)];
	const recorder = new ChartRecorder(x, y);
	for (const mark of it.marks) markOf(mark)(recorder);
	const chart = resolveChart(recorder.build(), x, y, formats);
	const table = chartTable(chart, englishChartStrings, formats);
	const axis = ({ low, high, ticks, tickLabels }: ResolvedAxis) => ({ low: six(low), high: six(high), ticks: all(ticks), labels: tickLabels });
	return {
		x: axis(chart.x),
		y: axis(chart.y),
		layers: chart.layers.map((layer) => ({
			series: layer.series.name,
			across: all(layer.across),
			up: all(layer.up),
			base: all(layer.base),
			values: all(layer.values),
			width: six(layer.groupWidth),
			offset: six(layer.groupOffset),
		})),
		summary: chartSummary(chart, englishChartStrings, formats, (parts) => parts.join('. ')),
		places: placeDescriptions(chart, englishChartStrings, formats).map((place) => place.text),
		table: [[table.placeTitle, ...table.columns], ...table.rows.map((row) => [row.label, ...row.cells])],
	};
}

const numbersIn = (path: string) => path.match(/-?[\d.]+/g)?.map(Number) ?? [];

const work = {
	numbers: (it: { low: number; high: number; count: number }) => ticked(niceTicks(it.low, it.high, it.count)),
	aligned: (it: { low: number; high: number; intervals: number }) => ticked(alignedTicks(it.low, it.high, it.intervals)),
	dates: (it: { low: string; high: string; count: number; firstDayOfWeek: string }) => {
		const ticks = dateTicks(dayOfDate(dated(it.low)), dayOfDate(dated(it.high)), it.count, it.firstDayOfWeek as DayOfWeek);
		return { ...ticked(ticks), unit: ticks.unit };
	},
	moments: (it: { low: string; high: string; count: number; zone: string; firstDayOfWeek: string }) =>
		ticked(instantTicks(Date.parse(it.low), Date.parse(it.high), it.count, it.zone, it.firstDayOfWeek as DayOfWeek)),
	boxes: (it: { samples: readonly (number | null)[] }) => {
		const found = boxOf(it.samples.map((sample) => sample ?? NaN));
		return found ? [found.low, found.lowerQuartile, found.median, found.upperQuartile, found.high, found.outliers].map((value) => (Array.isArray(value) ? all(value) : six(value as number))) : null;
	},
	trends: (it: { values: readonly (number | null)[] }) => trendOf(it.values.map((value) => value ?? NaN)),
	/** The numbers of each line and curve, in order, with a move's before them. */
	curves: (it: { interpolation: string; points: readonly (readonly number[] | null)[] }) =>
		numbersIn(linePath(it.points.map((at) => (at ? { x: at[0]!, y: at[1]! } : undefined)), it.interpolation as ChartInterpolation)),
	charts: workOut,
};

for (const [section, working] of Object.entries(work)) {
	describe(section, () => {
		for (const { expected, ...given } of fixture[section as keyof typeof work] as { expected: unknown; name?: string }[]) {
			test(given.name ?? JSON.stringify(given), () => {
				expect(working(given as never)).toEqual(expected);
			});
		}
	});
}
