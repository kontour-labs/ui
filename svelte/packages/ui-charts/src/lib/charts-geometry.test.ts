import { readFileSync } from 'node:fs';
import { englishFormats } from '@kontour-labs/ui';
import { describe, expect, test } from 'vitest';
import fixture from '../../../../../design/fixtures/charts.json' with { type: 'json' };
import { ChartAxis } from './axis.ts';
import { chartSummary, placeDescriptions } from './description.ts';
import { layOutFrame, Mapper, pinStart, placed, stackPins, thinned, type AxisLabel } from './frame.ts';
import { englishChartStrings } from './generated/strings.ts';
import { collapsed, interpolate, sampleAt } from './interpolate.ts';
import { bar, line, onEndAxis, point, rectangle, region, rule, type ChartMark } from './marks.ts';
import { ChartRecorder } from './model.ts';
import { drawChart } from './draw.ts';
import { drawnColours } from './looks.ts';
import type { SeriesStyle } from './series.ts';
import { decimate } from './paths.ts';
import { encodePlace, nearestPlace, placeExtent, selectionAt, takenIn, totalAt } from './places.ts';
import { groupPlaces, resolveChart, sameChart, type ResolvedChart } from './resolve.ts';
import { SectorGeometry, sectorPath } from './sector-geometry.ts';
import { ChartSeriesVisibilityState, withoutHidden } from './series-visibility.svelte.ts';
import { between, heightAt, heightsOf, sparklinePaths } from './sparkline-path.ts';

const formats = englishFormats();
const number = ChartAxis.number() as ChartAxis<unknown>;
const category = ChartAxis.category<string>() as ChartAxis<unknown>;

const model = (marks: readonly ChartMark<never, never>[], x = number, y = number, end?: ChartAxis<unknown>) => {
	const recorder = new ChartRecorder(x, y, end);
	for (const mark of marks) (mark as ChartMark<unknown, unknown>)(recorder);
	return recorder.build();
};
const chart = (marks: readonly ChartMark<never, never>[], x = number, y = number, end?: ChartAxis<unknown>): ResolvedChart => resolveChart(model(marks, x, y, end), x, y, formats, end);
const summary = (it: ResolvedChart) => chartSummary(it, englishChartStrings, formats, (parts) => parts.join('. '));

describe('a circle of a half, three tenths and a fifth', () => {
	const shares = [0.5, 0.3, 0.2];

	test('goes round clockwise from the top', () => {
		const pie = new SectorGeometry(shares, 0, 1);
		expect(pie.partAt({ x: 150, y: 100 }, 200, 200)).toBe(0);
		expect(pie.partAt({ x: 50, y: 120 }, 200, 200)).toBe(1);
		expect(pie.partAt({ x: 96, y: 50 }, 200, 200)).toBe(2);
	});

	test('and the other way, right to left', () => {
		const pie = new SectorGeometry(shares, 0, -1);
		expect(pie.partAt({ x: 150, y: 100 }, 200, 200)).toBe(1);
		expect(pie.partAt({ x: 50, y: 100 }, 200, 200)).toBe(0);
		expect(pie.partAt({ x: 104, y: 50 }, 200, 200)).toBe(2);
	});

	test('is in the middle of a wide box', () => {
		const pie = new SectorGeometry(shares, 0, 1);
		expect(pie.partAt({ x: 250, y: 100 }, 400, 200)).toBe(0);
		expect(pie.partAt({ x: 40, y: 100 }, 400, 200)).toBeUndefined();
	});

	test('has nothing in its hole', () => {
		const donut = new SectorGeometry(shares, 0.5, 1);
		expect(donut.partAt({ x: 100, y: 100 }, 200, 200)).toBeUndefined();
		expect(donut.partAt({ x: 180, y: 100 }, 200, 200)).toBe(0);
	});

	test.each([0, 50])('is drawn whole when one sector is all of it, round a hole of %i', (hole) => {
		for (const sweep of [360, -360]) {
			// To the far side, and then back: one arc to where it began would be drawn as nothing.
			expect(sectorPath({ x: 100, y: 100 }, 80, hole, -90, sweep)).toContain('A80 80 0 0 ' + (sweep > 0 ? 1 : 0) + ' 100 180');
		}
	});
});

describe('between one chart and the next', () => {
	const axis = ChartAxis.number({ domain: [0, 20] }) as ChartAxis<unknown>;
	interface Span { from: number; to: number; low: number; high: number }
	const rectangles = (...spans: Span[]) =>
		chart([rectangle(spans, { xStart: (it) => it.from, xEnd: (it) => it.to, yStart: (it) => it.low, yEnd: (it) => it.high }) as never], axis, axis);
	const readings = (...at: [number, number][]) => point(at, { x: ([x]) => x, y: ([, y]) => y, series: () => ({ name: 'Readings' }) }) as never;

	test('a rectangle moves at both its corners', () => {
		const [half] = interpolate(rectangles({ from: 2, to: 4, low: 2, high: 4 }), rectangles({ from: 10, to: 12, low: 10, high: 12 }), 0.5).layers;
		expect([half!.across[0], half!.acrossEnd![0], half!.upEnd![0]]).toEqual([6, 8, 8]);
	});

	test('a rectangle whose far corner alone moved is a new chart', () => {
		expect(sameChart(rectangles({ from: 2, to: 4, low: 2, high: 4 }), rectangles({ from: 2, to: 6, low: 2, high: 7 }))).toBe(false);
	});

	test('points and rectangles fade in, having no baseline to rise from', () => {
		for (const it of [chart([readings([1, 2], [3, 4])], axis, axis), rectangles({ from: 2, to: 4, low: 2, high: 4 })]) {
			expect(interpolate(collapsed(it), it, 0.25).layers[0]!.opacity).toBeCloseTo(0.25);
			expect(interpolate(collapsed(it), it, 1).layers[0]!.opacity).toBe(1);
		}
	});

	test('a new series fades in beside the ones that move', () => {
		const forecast = point([[5, 5]], { x: ([x]) => x!, y: ([, y]) => y!, series: () => ({ name: 'Forecast' }) }) as never;
		const { layers } = interpolate(chart([readings([1, 2])], axis, axis), chart([readings([1, 2]), forecast], axis, axis), 0.5);
		expect(layers.map((it) => [it.series.name, it.opacity])).toEqual([['Readings', 1], ['Forecast', 0.5]]);
	});

	test('a rule keeps its icon and its tone', () => {
		const icon = (() => {}) as never;
		const rides = (by: number) => chart([line([1, 2, 3], { x: (it) => it, y: (it) => it * by }) as never, rule({ x: 2, label: 'Outage', icon, tone: 'warning' }) as never]);
		expect(interpolate(rides(10), rides(200), 0.5).rules[0]).toMatchObject({ icon, tone: 'warning' });
	});

	test('a line is read where it has no point of its own', () => {
		expect([sampleAt([0, 10], [0, 100], 2.5), sampleAt([0, 10], [0, 100], -5), sampleAt([0, 10], [0, 100], 12)]).toEqual([25, 0, 100]);
	});
});

describe('an axis down the end edge', () => {
	const week = [{ day: 1, riders: 640, fares: 2.8 }, { day: 2, riders: 720, fares: 3.1 }, { day: 3, riders: 1120, fares: 4.6 }, { day: 4, riders: 810, fares: 3.3 }];
	const [riders, fares] = [{ name: 'Riders' }, { name: 'Fares' }];
	const end = ChartAxis.number({ title: 'Fares', label: (it) => `$${formats.decimal(it, 2)}` }) as ChartAxis<unknown>;
	const bars = bar(week, { x: (it) => it.day, y: (it) => it.riders, series: () => riders }) as never;
	const lines = line(week, { x: (it) => it.day, y: (it) => it.fares, series: () => fares });
	const marks = [bars, onEndAxis([lines, rule({ y: 4, label: 'Peak fare' })] as never) as never];

	test('is measured by its own series, with its labels on the same gridlines', () => {
		const { y, yEnd } = chart(marks, number, number, end);
		expect(y.high).toBeGreaterThanOrEqual(1120);
		expect(yEnd!.high).toBeLessThan(20);
		expect(yEnd!.ticks).toHaveLength(y.ticks.length);
	});

	test('is said in its own units', () => {
		const said = summary(chart(marks, number, number, end));
		expect(said).toContain('Fares, $2.80 to $4.60');
		expect(said).toContain('Riders, 640 to 1,120');
		expect(said).toContain('Peak fare, $4.00');
	});

	test('goes when what is on it is hidden', () => {
		const shown = new ChartSeriesVisibilityState({ initialHidden: [fares] });
		const without = withoutHidden(model([bars, onEndAxis([lines] as never) as never], number, number, end), shown);
		expect(resolveChart(without, number, number, formats, end).yEnd).toBeUndefined();
	});

	test("is the start axis's, where there is none", () => {
		const { yEnd, layers } = chart(marks);
		expect(yEnd).toBeUndefined();
		expect(layers.map((it) => it.mark.onEnd ?? false)).toEqual([false, false]);
	});
});

describe('what is beside the data', () => {
	const rides = line([[1, 10], [9, 40]], { x: ([x]) => x!, y: ([, y]) => y! }) as never;

	test('a region is hatched and edged in its own colour, as its style says', () => {
		const drawn = (style?: SeriesStyle, patterns = false) => {
			const it = chart([rides, region({ xStart: 1, xEnd: 2, style }) as never]);
			const colours = drawnColours(undefined, ['blue']);
			const frame = layOutFrame(it, { width: 300, height: 200, measure: (text: string) => ({ width: text.length * 6, height: 12 }), gap: 4, rtl: false, writeCells: false } as never);
			const scene = drawChart(frame, it, { colours, patterns, highContrast: false, lineWidth: 2, hairline: 1, corner: 2, obstacles: (() => ({})) as never });
			const wash = scene.behind.findIndex(({ fill, opacity }) => fill !== undefined && opacity === 0.12);
			return scene.behind.slice(wash).filter(({ d }) => d === scene.behind[wash]!.d);
		};
		expect(drawn()).toHaveLength(1);
		expect(drawn({ symbol: 'square' })).toHaveLength(1);
		expect(drawn({ colour: 'red', pattern: 'diagonal' })[1]).toMatchObject({ pattern: 'diagonal', ink: 'red' });
		expect(drawn({ colour: 'red', line: 'dashed' })[1]).toMatchObject({ stroke: 'red', dash: expect.any(String) });
		expect(drawn({ line: 'solid' }, true)).toHaveLength(2);
	});

	test('a rule or a region at a category the axis has not got is not there', () => {
		const lines = ['Fremantle', 'Mandurah', 'Yanchep'];
		const it = chart(
			[
				bar(lines, { x: (it) => it, y: (it) => it.length }),
				region({ xStart: 'Airport', xEnd: 'Airport', label: 'Closed' }),
				region({ xStart: 'Mandurah', xEnd: 'Airport', label: 'Half closed' }),
				rule({ x: 'Airport', label: 'Works' }),
				rule({ y: NaN, label: 'Average' }),
				region({ xStart: 'Mandurah', label: 'Late' }),
				rule({ x: 'Yanchep', label: 'New' }),
			] as never,
			ChartAxis.category<string>({ categories: lines }) as ChartAxis<unknown>,
		);
		expect(it.regions).toMatchObject([{ label: 'Late', xStart: 1, xEnd: undefined }]);
		expect(it.rules.map(({ label }) => label)).toEqual(['New']);
		expect(summary(it)).not.toMatch(/Closed|Half closed|Works|Average/);
	});

	test('a region widens the axis, and is said with its span', () => {
		const it = chart([rides, region({ yStart: 50, yEnd: 80, label: 'Busy' }) as never]);
		expect(it.y.high).toBeGreaterThanOrEqual(80);
		expect(summary(it)).toContain('Busy, 50 to 80');
	});

	test('pins that would touch stand one on another', () => {
		expect(stackPins([[0, 40], [30, 70], undefined, [80, 120], [44, 60]], 4)).toEqual([0, 1, -1, 0, 0]);
	});

	test('a pin is kept inside the chart', () => {
		expect([pinStart(20, 60, 30, 300), pinStart(150, 60, 30, 300), pinStart(295, 60, 30, 300)]).toEqual([30, 120, 240]);
	});
});

describe('where things are', () => {
	const measure = (text: string) => ({ width: text.length * 7, height: 14 });
	const it = chart([line([[0, 0], [10, 100]], { x: ([x]) => x!, y: ([, y]) => y! }) as never]);

	test.each([false, true])('a place on the plot reads back as itself, right to left %s', (rtl) => {
		const frame = layOutFrame(it, { width: 400, height: 200, measure, gap: 8, rtl });
		const m = new Mapper(frame, it.x, it.y);
		expect(m.xAt({ x: m.px(3), y: 0 })).toBeCloseTo(3);
		expect(m.yAt({ x: 0, y: m.py(40) })).toBeCloseTo(40);
		expect(m.px(3) < m.px(4)).toBe(!rtl);
	});

	test('categories go down and numbers go up', () => {
		const lying = chart([bar([['a', 1], ['b', 2]], { x: ([, x]) => x as number, y: ([y]) => y as string }) as never], number, category);
		const m = new Mapper(layOutFrame(lying, { width: 400, height: 200, measure, gap: 8, rtl: false }), lying.x, lying.y);
		expect(m.py(0)).toBeLessThan(m.py(1));
	});

	test('labels that would touch are thinned evenly, and the first is always kept', () => {
		const labels: AxisLabel[] = Array.from({ length: 7 }, (_, i) => ({ value: i, text: 'x', width: 30, height: 14, cut: false }));
		const extent = ({ value, width }: AxisLabel) => [value * 20, value * 20 + width] as const;
		expect(thinned(labels, 4, extent).map((it) => it.value)).toEqual([0, 2, 4, 6]);
		expect(thinned(labels, 400, extent).map((it) => it.value)).toEqual([0]);
	});

	test('a place is in pixels in a gutter, and a share of what is left on the plot', () => {
		expect(placed(30, 40, 380, 400)).toBe('30px');
		expect(placed(390, 40, 380, 400)).toBe('calc(100% - 10px)');
		expect(placed(210, 40, 380, 400)).toBe('calc(10px + 50%)');
	});
});

describe('choosing', () => {
	test('is of the nearest place', () => {
		expect([nearestPlace([1, 4, 9], 6), nearestPlace([1, 4, 9], 7), nearestPlace([], 3), nearestPlace([1], NaN)]).toEqual([4, 9, undefined, undefined]);
	});

	test('a category by what it is', () => {
		const drawn = model([bar([{ year: 2026, month: 10, day: 12 }], { x: (it) => it, y: () => 1 }) as never], category);
		expect(encodePlace({ year: 2026, month: 10, day: 12 }, category, drawn)).toBe(0);
		expect(encodePlace('Mon', category, drawn)).toBeNaN();
	});

	test('a range of bands is those it reaches into, and of places those inside it', () => {
		expect(takenIn(0.6, 1.9, 4, true, 0)).toEqual([1, 2]);
		expect(takenIn(0.6, 1.9, 4, false, 0)).toEqual([1, 1]);
		expect(takenIn(1.2, 1.8, 4, false, 0)).toBeUndefined();
		expect(takenIn(-3, 9, 4, true, 0)).toEqual([0, 4]);
	});

	test('each value is written to as many digits as the one that needs most', () => {
		const fuel = chart([line([['a', 2], ['b', 2.42]], { x: () => 1, y: ([, y]) => y as number, series: ([name]) => ({ name: name as string }) }) as never]);
		expect(selectionAt(fuel, 1, 1, englishChartStrings, formats).values.map((it) => it.label)).toEqual(['2.00', '2.42']);
	});

	test('a stack has a total, and bars side by side have none', () => {
		const rows = [['a', 40], ['b', 10]] as const;
		const bars = (stacking: 'stacked' | 'grouped') => chart([bar(rows, { x: () => 1, y: ([, y]) => y, series: ([name]) => ({ name }), stacking }) as never]);
		expect(totalAt(bars('stacked'), 1)).toBe('50');
		expect(totalAt(bars('grouped'), 1)).toBeUndefined();
	});

	test('more than sixty places are read in groups', () => {
		const long = chart([line(Array.from({ length: 200 }, (_, i) => i), { x: (it) => it, y: (it) => it }) as never]);
		const said = placeDescriptions(long, englishChartStrings, formats);
		expect(said.length).toBeLessThanOrEqual(60);
		expect(groupPlaces(long.places, 60).flat()).toEqual(long.places);
		expect(placeExtent([0, 1, 2, 3], [1, 2])).toEqual([0.5, 2.5]);
	});
});

test("the colours are Compose's", () => {
	const css = readFileSync(new URL('./series-colours.css', import.meta.url), 'utf8');
	const [usual, asked, high] = css.split(/--k-series-1/).slice(1).map((part) => [...`--k-series-1${part}`.matchAll(/--k-series-\d: light-dark\((#\w+), (#\w+)\)/g)]);
	const { light, dark, highContrastLight, highContrastDark } = fixture.palettes;
	expect(usual!.map((it) => it[1])).toEqual(light);
	expect(usual!.map((it) => it[2])).toEqual(dark);
	for (const tier of [asked!, high!]) {
		expect(tier.map((it) => it[1])).toEqual(highContrastLight);
		expect(tier.map((it) => it[2])).toEqual(highContrastDark);
	}
});

describe('a sparkline', () => {
	test('fills its height, and one that never changes lies along its foot', () => {
		expect(heightsOf([10, 30, NaN, 20])).toEqual([0, 1, undefined, 0.5]);
		expect(heightsOf([5, 5])).toEqual([0, 0]);
	});

	test('moves from where the old line was', () => {
		expect(heightAt([0, 1], 0.25)).toBe(0.25);
		expect(between([0, 1], [1, 1, 1], 0.5)).toEqual([0.5, 0.75, 1]);
		expect(between([0, 1], [1, 0], 1)).toEqual([1, 0]);
	});

	test('has a gap where a value is missing, and a dot for one alone', () => {
		const { line: drawn, area } = sparklinePaths([0, undefined, 1, 0]);
		expect(drawn.match(/M/g)).toHaveLength(2);
		expect(drawn).toMatch(/^M0 1000L0 1000M/);
		expect(area.match(/M/g)).toHaveLength(1);
	});
});

test('a line of more points than pixels keeps its highest and its lowest', () => {
	const points = Array.from({ length: 5000 }, (_, i) => ({ x: i / 10, y: i === 2503 ? 900 : i === 2507 ? -900 : Math.sin(i) }));
	const kept = decimate(points, 500);
	expect(kept.length).toBeLessThan(points.length);
	expect(kept.map((it) => it?.y)).toEqual(expect.arrayContaining([900, -900]));
});
