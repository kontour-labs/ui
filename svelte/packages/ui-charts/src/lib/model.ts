import type { IconSource, Tone } from '@kontour-labs/ui';
import { encode, specOf, type AxisSpec, type ChartAxis } from './axis.ts';
import type { ChartInterpolation, ChartStacking } from './marks.ts';
import { unnamedSeries, sameSeries, seriesKey, type ChartSeries, type PointSymbol, type SeriesStyle } from './series.ts';

export type MarkKind = 'line' | 'area' | 'bar' | 'point' | 'rectangle' | 'band' | 'stem' | 'box' | 'cell';

/** One mark, its items split into a run for each series. */
export interface Mark {
	kind: MarkKind;
	runs: Run[];
	stacking: ChartStacking;
	interpolation: ChartInterpolation;
	showPoints: boolean;
	symbol?: PointSymbol;
	style?: SeriesStyle;
	/** A bar from a start to an end, and not from zero: a day's range. */
	floating?: boolean;
	/** Measured against the end axis. */
	onEnd?: boolean;
}

/** One series' values in one mark, in the chart's own units, with `NaN` for one that is missing. */
export interface Run {
	series: ChartSeries;
	xs: number[];
	ys: number[];
	/** A rectangle's other corner across. */
	xEnds?: number[];
	/** A rectangle's other corner up, or the top of a band, a range's bar or a stem. */
	yEnds?: number[];
	box?: BoxRun;
	/** Each heat map cell's amount. */
	amounts?: number[];
}

/** A box's numbers beside the box itself, which is from `ys` to `yEnds`. */
export interface BoxRun {
	low: number[];
	median: number[];
	high: number[];
	outliers: number[][];
}

export interface Rule {
	x?: number;
	y?: number;
	label?: string;
	style?: SeriesStyle;
	onEnd?: boolean;
	/** In its pin in place of the label, which it is then said as. */
	icon?: IconSource;
	tone?: Tone;
}

/** Nothing for an end that runs to the edge. */
export interface Region {
	xStart?: number;
	xEnd?: number;
	yStart?: number;
	yEnd?: number;
	label?: string;
	style?: SeriesStyle;
	onEnd?: boolean;
}

/**
 * What a chart's marks are, in the chart's own units: a number is itself, a date
 * its day, and a category its index along its axis. Made when the marks change
 * and never for a frame.
 */
export interface ChartModel {
	marks: Mark[];
	rules: Rule[];
	regions: Region[];
	/** In the order they first appear, which gives each its colour. */
	series: ChartSeries[];
	xCategories: unknown[];
	yCategories: unknown[];
}

export const isEmptyModel = (model: ChartModel): boolean => model.marks.every((mark) => mark.runs.every((run) => !run.xs.length));

/** Where a series' colour and patterns come from. */
export const slotOf = (model: Pick<ChartModel, 'series'>, series: ChartSeries): number =>
	Math.max(0, model.series.findIndex((it) => sameSeries(it, series)));

/** Hears the marks one after another, and gives each category its index, so that two marks agree on where "March" is. */
export class ChartRecorder {
	readonly #marks: Mark[] = [];
	readonly #rules: Rule[] = [];
	readonly #regions: Region[] = [];
	readonly #series = new Map<string | number, ChartSeries>();
	readonly #x: AxisSpec;
	readonly #y: AxisSpec;
	readonly #endY: AxisSpec | undefined;
	readonly #xCategories: CategoryIndex;
	readonly #yCategories: CategoryIndex;
	/** What a value up is read on: the end axis inside `onEndAxis`. */
	#up: AxisSpec;

	constructor(xAxis: ChartAxis<unknown>, yAxis: ChartAxis<unknown>, endYAxis?: ChartAxis<unknown>) {
		this.#x = specOf(xAxis as ChartAxis<never>);
		this.#up = this.#y = specOf(yAxis as ChartAxis<never>);
		this.#endY = endYAxis && specOf(endYAxis as ChartAxis<never>);
		this.#xCategories = new CategoryIndex(this.#x.categories);
		this.#yCategories = new CategoryIndex(this.#y.categories);
	}

	build(): ChartModel {
		return {
			marks: this.#marks,
			rules: this.#rules,
			regions: this.#regions,
			series: [...this.#series.values()],
			xCategories: this.#x.kind === 'category' ? this.#xCategories.values : [],
			yCategories: this.#y.kind === 'category' ? this.#yCategories.values : [],
		};
	}

	/** `NaN` for a missing value, or a category that isn't on the axis. */
	x(value: unknown): number {
		if (value === null || value === undefined) return NaN;
		return this.#x.kind === 'category' ? this.#xCategories.indexOf(value) : encode(this.#x.kind, value);
	}

	y(value: unknown): number {
		if (value === null || value === undefined) return NaN;
		return this.#up.kind === 'category' ? this.#yCategories.indexOf(value) : encode(this.#up.kind, value);
	}

	mark(mark: Mark): void {
		this.#marks.push({ ...mark, onEnd: this.#onEnd });
	}

	rule(rule: Rule): void {
		this.#rules.push({ ...rule, onEnd: this.#onEnd });
	}

	region(region: Region): void {
		this.#regions.push({ ...region, onEnd: this.#onEnd });
	}

	get #onEnd(): boolean {
		return this.#up === this.#endY;
	}

	/**
	 * Only where a value axis is against another. Lying bars and a heat map have
	 * categories up, and two of those can't share a plot, so there, and with no end
	 * axis, the marks are drawn on the start one and not lost.
	 */
	onEndAxis(record: () => void): void {
		if (this.#endY && this.#endY.kind !== 'category' && this.#y.kind !== 'category') this.#up = this.#endY;
		record();
		this.#up = this.#y;
	}

	/** Items by their series, in the order those appear, each as the numbers `read` finds in it. One it finds nothing in is left out. */
	bySeries<T, R>(items: readonly T[], series: ((item: T) => ChartSeries) | undefined, read: (item: T) => R | undefined): [series: ChartSeries, found: R[]][] {
		const found = new Map<string | number, [ChartSeries, R[]]>();
		for (const item of items) {
			const numbers = read(item);
			if (numbers === undefined) continue;
			const owner = series?.(item) ?? unnamedSeries;
			const key = seriesKey(owner);
			if (!this.#series.has(key)) this.#series.set(key, owner);
			if (!found.has(key)) found.set(key, [owner, []]);
			found.get(key)![1].push(numbers);
		}
		return [...found.values()];
	}
}

/** Where each category goes along its axis: as the axis's own list has them, or as they first appear. */
class CategoryIndex {
	readonly values: unknown[] = [];
	readonly #indices = new Map<unknown, number>();
	readonly #fixed: boolean;

	constructor(fixed?: readonly unknown[]) {
		for (const value of fixed ?? []) this.indexOf(value);
		this.#fixed = fixed !== undefined;
	}

	indexOf(value: unknown): number {
		const key = keyOf(value);
		const index = this.#indices.get(key);
		if (index !== undefined) return index;
		if (this.#fixed) return NaN;
		this.#indices.set(key, this.values.length);
		return this.values.push(value) - 1;
	}
}

/** Two objects of the same fields are the same category, as two equal strings are: a `LocalDate` is made anew each time. */
const keyOf = (value: unknown): unknown => (typeof value === 'object' ? JSON.stringify(value) : value);
