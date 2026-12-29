import type { IconSource, Tone } from '@kontour-labs/ui';
import { boxOf, type BoxNumbers } from './box-statistics.ts';
import type { ChartRecorder, Mark, MarkKind } from './model.ts';
import { unnamedSeries, type ChartSeries, type PointSymbol, type SeriesStyle } from './series.ts';

/**
 * How the series of an `area` or a `bar` share one place.
 *
 * - `'none'`: each from zero, over each other. Bars are side by side.
 * - `'stacked'`: one on the next, so the whole is the sum. Negative values stack down from zero.
 * - `'grouped'`: side by side, each from zero. Areas overlap.
 * - `'normalised'`: stacked, and each place scaled to the same whole, so the axis
 *   is shares of it, and so is anything else on that axis. One series on its own
 *   is shared out over its places instead.
 * - `'centred'`: areas stacked about the middle and not on zero, a streamgraph,
 *   where only how thick each is matters. Bars take it as `'stacked'`.
 */
export type ChartStacking = 'none' | 'stacked' | 'grouped' | 'normalised' | 'centred';

/**
 * How a line or an area goes from one point to the next.
 *
 * - `'linear'`: straight.
 * - `'monotone'`: curved, through every point and never past one.
 * - `'stepStart'`: flat from each point until the next.
 * - `'stepCentre'`: flat from halfway before each point to halfway after it.
 * - `'stepEnd'`: flat to each point from the one before.
 */
export type ChartInterpolation = 'linear' | 'monotone' | 'stepStart' | 'stepCentre' | 'stepEnd';

declare const values: unique symbol;

/** One thing a chart draws, made by `line`, `bar` and the rest. A chart's `marks` are drawn in their order, a later one over an earlier. */
export type ChartMark<X = unknown, Y = unknown> = ((recorder: ChartRecorder) => void) & { readonly [values]?: readonly [X, Y] };

/** What a value up can be read as: `null` for one that is missing. */
type Read<T, V> = (item: T) => V;
type Gap = null | undefined;

interface MarkOptions<T> {
	/** Which series each item is in. */
	series?: (item: T) => ChartSeries;
	/** How every series of this mark is drawn, over its own look. */
	style?: SeriesStyle;
}

export interface LineOptions<T, X, Y> extends MarkOptions<T> {
	/** Where the point is across. */
	x: Read<T, X>;
	/** `null` for a value that is missing, which leaves a gap in the line. */
	y: Read<T, Y | Gap>;
	/** How the line goes from one point to the next. */
	interpolation?: ChartInterpolation;
	/** Whether each point has its series' symbol. A chart of several series with patterns on draws them whatever this says. */
	showPoints?: boolean;
}

/**
 * A line through the items, in the order of their `x`, one for each series.
 *
 * @param items The data, one item for each mark or point.
 */
export function line<T, X, Y>(items: readonly T[], { interpolation = 'linear', showPoints = false, ...options }: LineOptions<T, X, Y>): ChartMark<X, Y> {
	return points('line', items, options, { interpolation, showPoints, stacking: 'none' });
}

export interface AreaOptions<T, X, Y> extends MarkOptions<T> {
	/** Where the point is across. */
	x: Read<T, X>;
	/** How high it is. `null` for a value that is missing. */
	y: Read<T, Y | Gap>;
	/** How several series share a place. */
	stacking?: ChartStacking;
	/** How its edge goes from one point to the next. */
	interpolation?: ChartInterpolation;
}

/**
 * The area under a line through the items, down to zero, or to the series below where they are stacked.
 *
 * @param items The data, one item for each mark or point.
 */
export function area<T, X, Y>(items: readonly T[], { stacking = 'none', interpolation = 'linear', ...options }: AreaOptions<T, X, Y>): ChartMark<X, Y> {
	return points('area', items, options, { interpolation, stacking });
}

export interface BarOptions<T, X, Y> extends MarkOptions<T> {
	/** Which place the bar is at, or where it goes to from zero on a chart whose bars run across. */
	x: Read<T, X>;
	/** Where the bar goes to from zero, or which place it is at on a chart whose bars run across. */
	y: Read<T, Y | Gap>;
	/** How the bars of several series at one place share it. */
	stacking?: ChartStacking;
}

export interface RangeOptions<T, X, Y> extends MarkOptions<T> {
	/** Which place the range is at. */
	x: Read<T, X>;
	/** One end of the range. Which is the higher doesn't matter. */
	yStart: Read<T, Y | Gap>;
	/** The other end. */
	yEnd: Read<T, Y | Gap>;
}

/**
 * A bar for each item, from zero to its value along whichever axis is the number.
 *
 * With `yStart` and `yEnd` for `y`, a bar from the one to the other: a day's
 * coldest and warmest, a shift's start and end. It is rounded at both ends, several
 * series stand side by side, and a reader hears each as its range.
 *
 * @param items The data, one item for each mark or point.
 */
export function bar<T, X, Y>(items: readonly T[], options: BarOptions<T, X, Y>): ChartMark<X, Y>;
/**
 * A bar for each item, from its `yStart` to its `yEnd`.
 *
 * @param items The data, one item for each mark or point.
 */
export function bar<T, X, Y>(items: readonly T[], options: RangeOptions<T, X, Y>): ChartMark<X, Y>;
export function bar<T, X, Y>(items: readonly T[], options: BarOptions<T, X, Y> | RangeOptions<T, X, Y>): ChartMark<X, Y> {
	// Side by side: a range isn't a part of a whole.
	if ('yStart' in options) return ranges('bar', items, options, { floating: true, stacking: 'grouped' });
	return points('bar', items, options, { stacking: options.stacking ?? 'stacked' });
}

export interface PointOptions<T, X, Y> extends MarkOptions<T> {
	/** Where the symbol is across. */
	x: Read<T, X>;
	/** How high it is. `null` for one that is missing. */
	y: Read<T, Y | Gap>;
	/** The symbol of every series of this mark. Each has its own, a circle unless patterns are on, where it is left out. */
	symbol?: PointSymbol;
}

/**
 * A symbol at each item: a scatter chart, or the points on a line.
 *
 * @param items The data, one item for each mark or point.
 */
export function point<T, X, Y>(items: readonly T[], options: PointOptions<T, X, Y>): ChartMark<X, Y> {
	return points('point', items, options, { showPoints: true, symbol: options.symbol });
}

export interface RectangleOptions<T, X, Y> extends MarkOptions<T> {
	/** One side of it. Which is the lower doesn't matter. */
	xStart: Read<T, X>;
	/** The other side. */
	xEnd: Read<T, X>;
	/** Its top or its bottom. */
	yStart: Read<T, Y>;
	/** The other of the two. */
	yEnd: Read<T, Y>;
}

/**
 * A rectangle for each item, from one corner to the other.
 *
 * @param items The data, one item for each mark or point.
 */
export function rectangle<T, X, Y>(items: readonly T[], options: RectangleOptions<T, X, Y>): ChartMark<X, Y> {
	return (to) => {
		const found = to.bySeries(items, options.series, (item) => {
			const corners = [to.x(options.xStart(item)), to.x(options.xEnd(item)), to.y(options.yStart(item)), to.y(options.yEnd(item))] as const;
			return corners.some(Number.isNaN) ? undefined : corners;
		});
		const runs = found.map(([series, all]) => ({ series, xs: all.map((it) => it[0]), xEnds: all.map((it) => it[1]), ys: all.map((it) => it[2]), yEnds: all.map((it) => it[3]) }));
		to.mark(markOf('rectangle', runs, options));
	};
}

export interface BandOptions<T, X, Y> extends RangeOptions<T, X, Y> {
	/** How its edges go from one place to the next. */
	interpolation?: ChartInterpolation;
}

/**
 * A light band between two values at each item, one for each series: a forecast's
 * likely range, a reading and its margin of error. A `line` after it in the same
 * series reads as the value, and the band as how far it might go.
 *
 * @param items The data, one item for each mark or point.
 */
export function band<T, X, Y>(items: readonly T[], { interpolation = 'linear', ...options }: BandOptions<T, X, Y>): ChartMark<X, Y> {
	return ranges('band', items, options, { interpolation });
}

/**
 * A thin line from one value to another at each item. With a `point` at each end
 * it is a dumbbell, from zero with one at its top a lollipop, and over a bar its
 * margin of error. It is said only where no other mark at its place says its ends.
 *
 * @param items The data, one item for each mark or point.
 */
export function stem<T, X, Y>(items: readonly T[], options: RangeOptions<T, X, Y>): ChartMark<X, Y> {
	return ranges('stem', items, options, {});
}

export interface BoxOptions<T, X, Y> extends MarkOptions<T> {
	/** Which place the box is at. */
	x: Read<T, X>;
	/** The end of the lower whisker. */
	low: Read<T, Y>;
	/** The bottom of the box, which a quarter of the values are under. */
	lowerQuartile: Read<T, Y>;
	/** The line across the box, which half the values are under. */
	median: Read<T, Y>;
	/** The top of the box, which a quarter of the values are over. */
	upperQuartile: Read<T, Y>;
	/** The end of the upper whisker. */
	high: Read<T, Y>;
	/** What is past the whiskers, a point each. */
	outliers?: Read<T, readonly Y[]>;
}

export interface SampleBoxOptions<T, X, Y> extends MarkOptions<T> {
	/** Which place the box is at. */
	x: Read<T, X>;
	/** Every value there. The five numbers are worked out from them, with whiskers to the furthest within one and a half box lengths of the box. */
	samples: Read<T, readonly Y[]>;
}

/**
 * A box plot at each item: a box over the middle half of its values with a line at
 * the median, whiskers out to the rest, and a point for each far past them. From
 * its `samples`, or from five numbers worked out already.
 *
 * @param items The data, one item for each mark or point.
 */
export function box<T, X, Y>(items: readonly T[], options: SampleBoxOptions<T, X, Y>): ChartMark<X, Y>;
/**
 * A box plot at each item, from five numbers worked out already.
 *
 * @param items The data, one item for each mark or point.
 */
export function box<T, X, Y>(items: readonly T[], options: BoxOptions<T, X, Y>): ChartMark<X, Y>;
export function box<T, X, Y>(items: readonly T[], options: SampleBoxOptions<T, X, Y> | BoxOptions<T, X, Y>): ChartMark<X, Y> {
	return (to) => {
		const numbers = (item: T): BoxNumbers | undefined => {
			if ('samples' in options) return boxOf(options.samples(item).map((it) => to.y(it)));
			const { low, lowerQuartile, median, upperQuartile, high, outliers } = options;
			return {
				low: to.y(low(item)),
				lowerQuartile: to.y(lowerQuartile(item)),
				median: to.y(median(item)),
				upperQuartile: to.y(upperQuartile(item)),
				high: to.y(high(item)),
				outliers: (outliers?.(item) ?? []).map((it) => to.y(it)).filter((it) => !Number.isNaN(it)),
			};
		};
		const found = to.bySeries(items, options.series, (item) => {
			const x = to.x(options.x(item));
			const it = Number.isNaN(x) ? undefined : numbers(item);
			if (!it || Number.isNaN(it.lowerQuartile + it.median + it.upperQuartile)) return undefined;
			const [from, until] = [Math.min(it.lowerQuartile, it.upperQuartile), Math.max(it.lowerQuartile, it.upperQuartile)];
			// A whisker given as nothing ends at the box.
			return { ...it, x, from, until, low: Number.isNaN(it.low) ? from : it.low, high: Number.isNaN(it.high) ? until : it.high };
		});
		const runs = found.map(([series, boxes]) => {
			boxes.sort((a, b) => a.x - b.x);
			return {
				series,
				xs: boxes.map((it) => it.x),
				ys: boxes.map((it) => it.from),
				yEnds: boxes.map((it) => it.until),
				box: { low: boxes.map((it) => it.low), median: boxes.map((it) => it.median), high: boxes.map((it) => it.high), outliers: boxes.map((it) => it.outliers) },
			};
		});
		to.mark(markOf('box', runs, options, { stacking: 'grouped' }));
	};
}

export interface CellOptions<T, X, Y> {
	/** Which column the cell is in. */
	x: Read<T, X>;
	/** Which row the cell is in. */
	y: Read<T, Y>;
	/** What it is shaded by. `null` leaves it empty. */
	value: Read<T, number | Gap>;
}

/**
 * A heat map's cell at each item, shaded by its value along the chart's `ramp`, with
 * a scale under the plot. With patterns on, its value is written in it as well.
 *
 * @param items The data, one item for each mark or point.
 */
export function cell<T, X, Y>(items: readonly T[], options: CellOptions<T, X, Y>): ChartMark<X, Y> {
	return (to) => {
		const found = to.bySeries(items, undefined, (item) => {
			const [x, y] = [to.x(options.x(item)), to.y(options.y(item))];
			return Number.isNaN(x) || Number.isNaN(y) ? undefined : ([x, y, options.value(item) ?? NaN] as const);
		});
		const cells = found[0]?.[1] ?? [];
		to.mark(markOf('cell', [{ series: unnamedSeries, xs: cells.map((it) => it[0]), ys: cells.map((it) => it[1]), amounts: cells.map((it) => it[2]) }], {}));
	};
}

export interface RuleOptions<X, Y> {
	/** Up the plot here: an event, today. */
	x?: X;
	/** Across the plot here: a target, an average. */
	y?: Y;
	/** In a pin above the plot, or at the end of a rule across it. A screen reader hears it, and where it is, after the chart's summary. */
	label?: string;
	/** What the pin of a rule up the plot shows in place of the label, which is still what a screen reader hears. */
	icon?: IconSource;
	/** How the line is drawn, over the theme's own look for one. */
	style?: SeriesStyle;
	/** The status colour of its line and its pin. */
	tone?: Tone;
}

/**
 * A line right across the plot at `y`, or right up it at `x`. A reference and not
 * data: it is in no legend. On a normalised chart the value axis is shares, so
 * `rule({ y: 0.5 })` is the halfway line. One past the end of an axis, or at a
 * category the axis hasn't got, isn't drawn or said.
 */
export function rule<X = never, Y = never>(options: RuleOptions<X, Y>): ChartMark<X, Y> {
	return (to) => {
		const { x, y, ...rest } = options;
		const at = { x: place(x, to.x(x)), y: place(y, to.y(y)) };
		if (!isNowhere(at)) to.rule({ ...rest, ...at });
	};
}

export interface RegionOptions<X, Y> {
	/** Where it starts across, or the edge of the plot. */
	xStart?: X;
	/** Where it ends across, or the edge of the plot. */
	xEnd?: X;
	/** Where it starts up, or the edge of the plot. */
	yStart?: Y;
	/** Where it ends up, or the edge of the plot. */
	yEnd?: Y;
	/** Inside its top corner. A screen reader hears it and its span. */
	label?: string;
	/** What it is shaded with: its colour, its pattern as hatching in that colour, and its line as an edge round it. A region has no points, so a symbol does nothing. */
	style?: SeriesStyle;
}

/**
 * A shaded span of the plot, behind every mark: a fortnight of holidays, the
 * forecast after today, a comfortable range. An end left out runs to the edge, and
 * on a category axis it takes in the whole of each category it names. One that names
 * a category the axis hasn't got isn't drawn or said.
 */
export function region<X = never, Y = never>(options: RegionOptions<X, Y>): ChartMark<X, Y> {
	return (to) => {
		const { xStart, xEnd, yStart, yEnd, label, style } = options;
		const ends = { xStart: place(xStart, to.x(xStart)), xEnd: place(xEnd, to.x(xEnd)), yStart: place(yStart, to.y(yStart)), yEnd: place(yEnd, to.y(yEnd)) };
		if (!isNowhere(ends)) to.region({ ...ends, label, style });
	};
}

/**
 * Marks read against the chart's `endYAxis`: a second series in other units, with
 * its own scale down the end edge of the plot.
 *
 * ```ts
 * marks={[bar(week, { x: day, y: (it) => it.riders }), onEndAxis([line(week, { x: day, y: (it) => it.fares })])]}
 * ```
 *
 * With no `endYAxis`, or where the axis up is a category one, they are drawn
 * against the start axis as any other.
 *
 * @param marks The marks to read against that axis.
 */
export function onEndAxis<X, Y>(marks: readonly ChartMark<X, Y>[]): ChartMark<X, Y> {
	return (to) => to.onEndAxis(() => marks.forEach((mark) => mark(to)));
}

/** Nothing for an end that was left out, which runs to the edge of the plot. */
const place = (given: unknown, at: number) => (given === undefined || given === null ? undefined : at);

/** Whether any of these was given and is nowhere: a category the axis hasn't got. Taken for one left out, it shaded the whole plot. */
const isNowhere = (places: Record<string, number | undefined>) => Object.values(places).some(Number.isNaN);

const markOf = (kind: MarkKind, runs: Mark['runs'], { style }: { style?: SeriesStyle }, rest: Partial<Mark> = {}): Mark => ({
	kind,
	runs,
	stacking: 'none',
	interpolation: 'linear',
	showPoints: false,
	style,
	...rest,
});

function points<T, X, Y>(kind: MarkKind, items: readonly T[], options: MarkOptions<T> & { x: Read<T, X>; y: Read<T, Y | Gap> }, rest: Partial<Mark>): ChartMark<X, Y> {
	return (to) => {
		const found = to.bySeries(items, options.series, (item) => {
			const x = to.x(options.x(item));
			return Number.isNaN(x) ? undefined : ([x, to.y(options.y(item))] as const);
		});
		const runs = found.map(([series, all]) => {
			if (kind === 'line' || kind === 'area') all.sort((a, b) => a[0] - b[0]);
			return { series, xs: all.map((it) => it[0]), ys: all.map((it) => it[1]) };
		});
		to.mark(markOf(kind, runs, options, rest));
	};
}

/** Each from its lower end to its higher, by place. Either end missing is a gap. */
function ranges<T, X, Y>(kind: MarkKind, items: readonly T[], options: RangeOptions<T, X, Y>, rest: Partial<Mark>): ChartMark<X, Y> {
	return (to) => {
		const found = to.bySeries(items, options.series, (item) => {
			const x = to.x(options.x(item));
			if (Number.isNaN(x)) return undefined;
			const [start, end] = [to.y(options.yStart(item)), to.y(options.yEnd(item))];
			// `Math.min` of anything and `NaN` is `NaN`.
			return [x, Math.min(start, end), Math.max(start, end)] as const;
		});
		const runs = found.map(([series, all]) => {
			all.sort((a, b) => a[0] - b[0]);
			return { series, xs: all.map((it) => it[0]), ys: all.map((it) => it[1]), yEnds: all.map((it) => it[2]) };
		});
		to.mark(markOf(kind, runs, options, rest));
	};
}
