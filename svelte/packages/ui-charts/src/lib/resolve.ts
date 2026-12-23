import type { DayOfWeek, LocalDate, LocaleFormats } from '@kontour-labs/ui';
import { decode, specOf, type AxisKind, type AxisSpec, type ChartAxis, type ChartAxisPosition } from './axis.ts';
import { localIn } from './clock.ts';
import { dateOfDay } from './days.ts';
import { slotOf, type BoxRun, type ChartModel, type Mark, type Region, type Rule } from './model.ts';
import { sameSeries, type ChartSeries } from './series.ts';
import { alignedTicks, dateTicks, extentOf, instantTicks, niceTicks, precisionOf, type DateUnit } from './ticks.ts';

/**
 * A chart ready to lay out: its axes' spans, ticks and labels, and every mark
 * stacked, still in the chart's own units so that it can move from one set of data
 * to the next.
 */
export interface ResolvedChart {
	model: ChartModel;
	/** Whether bars lie along the axis across, and the chart's places run up it. Never for a heat map, which is read a column at a time. */
	horizontal: boolean;
	x: ResolvedAxis;
	y: ResolvedAxis;
	/** The end axis, while there is anything on it. */
	yEnd?: ResolvedAxis;
	layers: Layer[];
	/** Those that are on the axes. */
	rules: Rule[];
	/** Cut to the axes. */
	regions: Region[];
	/** Every place a reader can go to, in order. */
	places: number[];
	/** What a heat map's shades run between. */
	cells?: CellScale;
	/**
	 * The least step between neighbouring places of the marks that stand in a band,
	 * which is how wide a bar's band is along a number or a date axis. The chart's and
	 * not each series', or one with a bar a week would draw them a week wide on a
	 * stack of daily ones.
	 */
	step: number;
}

/** The axis a value up is read on. */
export const upAxis = (chart: ResolvedChart, onEnd: boolean | undefined): ResolvedAxis => (onEnd ? (chart.yEnd ?? chart.y) : chart.y);
/** The axis places run along: across, or up for lying bars. */
export const placeAxis = (chart: ResolvedChart): ResolvedAxis => (chart.horizontal ? chart.y : chart.x);
export const valueAxis = (chart: ResolvedChart): ResolvedAxis => (chart.horizontal ? chart.x : chart.y);

/** A category axis is from -0.5 to its last index and a half, so that each is the middle of a band one wide. */
export interface ResolvedAxis {
	kind: AxisKind;
	low: number;
	high: number;
	ticks: number[];
	tickLabels: string[];
	title?: string;
	showGridlines: boolean;
	showLabels: boolean;
	position: ChartAxisPosition;
	/** Any value on it as a reader reads it: in the tooltip, and to a screen reader. */
	write: (value: number) => string;
	/** Whether a stream is stacked about its middle, where how high something is measures nothing. */
	centred?: boolean;
	/** Several values each to as many digits as the one that needs most, so that a column of them lines up. */
	writeAll?: (values: readonly number[]) => string[];
	/**
	 * A tick's label, written against the tick labelled before it, for one that says
	 * what has changed since: a date or a year. With no room for every label, those
	 * that are kept are written again against the one kept before.
	 */
	labelAfter?: (value: number, before: number | undefined) => string;
}

/** How far it runs, or 1 for one that is at a point. */
export const spanOf = (axis: Pick<ResolvedAxis, 'low' | 'high'>): number => (axis.high > axis.low ? axis.high - axis.low : 1);

/** Several values on it, for a column of them. */
export const writeColumn = (axis: ResolvedAxis, values: readonly number[]): string[] => axis.writeAll?.(values) ?? values.map(axis.write);

/**
 * One series of one mark, stacked. `across` and `up` are where each point is.
 * A bar or an area starts at `base` along the value axis, and `values` is each
 * item's own, whatever it is stacked on, which is what a reader is told.
 */
export interface Layer {
	markIndex: number;
	mark: Mark;
	series: ChartSeries;
	slot: number;
	across: number[];
	up: number[];
	base?: number[];
	acrossEnd?: number[];
	upEnd?: number[];
	values: number[];
	box?: BoxRun;
	/** Less than whole only while a hidden series leaves. */
	opacity: number;
	/** How wide a bar is, as a share of the room its place gives its group, and how far its middle is from the place's. Between two while a chart moves from bars side by side to a stack. */
	groupWidth: number;
	groupOffset: number;
}

/** Whether each value is a range, from `values` to `upEnd`. */
export const spans = ({ mark }: Pick<Layer, 'mark'>): boolean => mark.kind === 'band' || mark.kind === 'stem' || !!mark.floating;

/** Where a range runs to, and nothing for a value. */
export function endAt(layer: Layer, index: number): number | undefined {
	const end = spans(layer) ? layer.upEnd?.[index] : undefined;
	return end === undefined || Number.isNaN(end) ? undefined : end;
}

const present = (value: number) => !Number.isNaN(value);

export function resolveChart(model: ChartModel, xAxis: ChartAxis<unknown>, yAxis: ChartAxis<unknown>, formats: LocaleFormats, endYAxis?: ChartAxis<unknown>): ResolvedChart {
	const [xSpec, ySpec, endSpec] = [xAxis, yAxis, endYAxis].map((axis) => axis && specOf(axis as ChartAxis<never>)) as [AxisSpec, AxisSpec, AxisSpec | undefined];
	// Only bars lie down. A heat map's cells stand at a place each way.
	const horizontal = ySpec.kind === 'category' && xSpec.kind !== 'category' && !model.marks.some((mark) => mark.kind === 'cell');
	const layers = model.marks.flatMap((mark, index) => layersOf(index, mark, model, horizontal));

	// The value axis of a normalised chart is shares, so only the stacks measure it.
	// A rule at 700 riders would make it run to 70,000%. What is on the end axis is
	// in its own units, on its own scale.
	const normalised = layers.some(({ mark }) => !mark.onEnd && mark.stacking === 'normalised');
	const [xs, ys, endYs]: number[][] = [[], [], []] as [number[], number[], number[]];
	for (const { mark, across, up, acrossEnd, upEnd, base, box } of layers) {
		const upward = mark.onEnd ? endYs! : ys!;
		const measures = mark.onEnd || !normalised || mark.stacking === 'normalised';
		if (measures || !horizontal) xs!.push(...extentOf(across), ...extentOf(acrossEnd ?? []));
		if (measures || horizontal) upward.push(...extentOf(up), ...extentOf(upEnd ?? []));
		// A box reaches past itself, to its whiskers and its outliers.
		if (measures) (horizontal ? xs! : upward).push(...extentOf(base ?? []), ...extentOf(box ? [...box.low, ...box.high, ...box.outliers.flat()] : []));
	}
	for (const { x, y, onEnd } of model.rules) {
		const shares = normalised && !onEnd;
		if (!shares || !horizontal) xs!.push(x ?? NaN);
		if (!shares || horizontal) (onEnd ? endYs! : ys!).push(y ?? NaN);
	}
	// A region widens the axes to take it in, as a rule does: a forecast's shading
	// goes on past the last day of data.
	for (const { xStart, xEnd, yStart, yEnd, onEnd } of model.regions) {
		const shares = normalised && !onEnd;
		if (!shares || !horizontal) xs!.push(xStart ?? NaN, xEnd ?? NaN);
		if (!shares || horizontal) (onEnd ? endYs! : ys!).push(yStart ?? NaN, yEnd ?? NaN);
	}
	const fromZero = ({ mark }: Layer) => (mark.kind === 'bar' && !mark.floating) || mark.kind === 'area';
	if (layers.some((layer) => !layer.mark.onEnd && fromZero(layer))) (horizontal ? xs! : ys!).push(0);
	if (layers.some((layer) => layer.mark.onEnd && fromZero(layer))) endYs!.push(0);

	// A bar across a number or a date axis stands on its value, so half of one either
	// side of the first and the last is part of the axis.
	const banded = layers.filter(({ mark }) => mark.kind === 'bar' || mark.kind === 'box' || mark.kind === 'cell');
	const step = smallestGap(banded.length ? banded : layers);
	const padding = !horizontal && xSpec.kind !== 'category' && banded.length ? step / 2 : 0;
	const centred = !horizontal && layers.some(({ mark }) => !mark.onEnd && mark.kind === 'area' && mark.stacking === 'centred');

	const x = resolveAxis(xSpec, extentOf(xs!), model.xCategories, formats, { padding, percent: normalised && horizontal });
	const y = resolveAxis(ySpec, extentOf(ys!), model.yCategories, formats, { percent: normalised && !horizontal, centred });

	// Only while something is on it, so that hiding it from the legend takes the axis
	// too. It has as many ticks as the start axis, where that runs from its first to
	// its last, so that its labels are on the same gridlines.
	const onEnd = model.marks.some((mark) => mark.onEnd && mark.runs.length) || model.rules.some((it) => it.onEnd) || model.regions.some((it) => it.onEnd);
	let yEnd: ResolvedAxis | undefined;
	if (endSpec && onEnd && !horizontal) {
		const give = spanOf(y) * 1e-9;
		const whole = y.ticks.length > 1 && Math.abs(y.ticks[0]! - y.low) <= give && Math.abs(y.ticks.at(-1)! - y.high) <= give;
		const aligned = whole && y.kind === 'number' && endSpec.kind === 'number' && !endSpec.domain && !y.centred;
		yEnd = resolveAxis(endSpec, extentOf(endYs!), [], formats, { intervals: aligned ? y.ticks.length - 1 : undefined });
	}

	const bands = horizontal ? model.yCategories : xSpec.kind === 'category' ? model.xCategories : undefined;
	return {
		model,
		horizontal,
		x,
		y,
		yEnd,
		layers,
		rules: model.rules.filter((rule) => within(rule.x, x) && within(rule.y, rule.onEnd ? (yEnd ?? y) : y)),
		regions: model.regions.flatMap((region) => cutTo(region, x, region.onEnd ? (yEnd ?? y) : y) ?? []),
		places: bands ? bands.map((_, index) => index) : placesOf(layers),
		cells: cellScaleOf(layers, formats),
		step,
	};
}

/**
 * Whether two charts draw the same. One made again for something else that changed
 * is a new object and the same chart, and isn't moved to.
 */
export function sameChart(a: ResolvedChart, b: ResolvedChart): boolean {
	const axis = (one: ResolvedAxis | undefined, other: ResolvedAxis | undefined) => one?.low === other?.low && one?.high === other?.high;
	const list = (one: readonly number[] | undefined, other: readonly number[] | undefined) =>
		one === other || (!!one && one.length === other?.length && one.every((value, index) => Object.is(value, other[index])));
	return (
		a.horizontal === b.horizontal &&
		axis(a.x, b.x) &&
		axis(a.y, b.y) &&
		axis(a.yEnd, b.yEnd) &&
		list(a.places, b.places) &&
		a.layers.length === b.layers.length &&
		a.layers.every((one, index) => {
			const other = b.layers[index]!;
			return (
				sameSeries(one.series, other.series) &&
				one.mark.kind === other.mark.kind &&
				(['across', 'up', 'base', 'acrossEnd', 'upEnd', 'values'] as const).every((field) => list(one[field], other[field])) &&
				list(one.box?.low, other.box?.low) &&
				list(one.box?.high, other.box?.high)
			);
		})
	);
}

/** What a heat map's shades run between, and how one is written. */
export interface CellScale {
	low: number;
	high: number;
	write: (value: number) => string;
}

/** How far along the ramp a value is. */
export const shadeOf = ({ low, high }: Pick<CellScale, 'low' | 'high'>, value: number): number =>
	high <= low ? 1 : Math.min(1, Math.max(0, (value - low) / (high - low)));

function cellScaleOf(layers: readonly Layer[], formats: LocaleFormats): CellScale | undefined {
	const [low, high] = extentOf(layers.flatMap(({ mark, values }) => (mark.kind === 'cell' ? values : [])));
	if (Number.isNaN(low)) return undefined;
	const digits = niceTicks(low, high, 5).fractionDigits;
	return { low, high, write: (value) => formats.decimal(value, precisionOf(value, digits)) };
}

/** Whether a reference here is on the axis: a share over 100%, or a value past a domain an app fixed, isn't drawn or said. */
function within(value: number | undefined, { kind, low, high }: ResolvedAxis): boolean {
	const give = 1e-9 * (high - low);
	return value === undefined || kind === 'category' || (value >= low - give && value <= high + give);
}

function cutTo(region: Region, x: ResolvedAxis, y: ResolvedAxis): Region | undefined {
	const cut = (start: number | undefined, end: number | undefined, { kind, low, high }: ResolvedAxis) => {
		if (kind === 'category') return [start, end];
		const [from, to] = [start ?? low, end ?? high];
		if (Math.max(from, to) < low || Math.min(from, to) > high) return undefined;
		return [start, end].map((it) => (it === undefined ? undefined : Math.min(high, Math.max(low, it))));
	};
	const across = cut(region.xStart, region.xEnd, x);
	const up = cut(region.yStart, region.yEnd, y);
	return across && up && { ...region, xStart: across[0], xEnd: across[1], yStart: up[0], yEnd: up[1] };
}

/** `[1, 2, 2, 5]` for every place that any of them has one at. */
const placesOf = (layers: readonly Layer[]): number[] => [...new Set(layers.flatMap(({ across }) => across.filter(present)))].sort((a, b) => a - b);

function smallestGap(layers: readonly Layer[]): number {
	const places = placesOf(layers);
	let gap = Infinity;
	for (let i = 1; i < places.length; i++) gap = Math.min(gap, places[i]! - places[i - 1]!);
	return gap === Infinity ? 1 : gap;
}

/** A stack of shares that comes to a hair over one is one, or the axis would go on to 120%. */
const snapped = (share: number) => (Math.abs(Math.abs(share) - 1) < 1e-9 ? Math.sign(share) : share);

function layersOf(markIndex: number, mark: Mark, model: ChartModel, horizontal: boolean): Layer[] {
	const { kind, runs, stacking } = mark;
	const lying = horizontal && kind === 'bar';
	const stacks = (kind === 'bar' || kind === 'area') && (stacking === 'stacked' || stacking === 'normalised' || stacking === 'centred');
	const count = (kind === 'bar' || kind === 'box') && !stacks ? runs.length : 1;
	const layer = (index: number, rest: Omit<Layer, 'markIndex' | 'mark' | 'series' | 'slot' | 'opacity' | 'groupWidth' | 'groupOffset'>): Layer => {
		const at = count > 1 ? index : 0;
		const { series } = runs[index]!;
		return { markIndex, mark, series, slot: slotOf(model, series), opacity: 1, groupWidth: 1 / count, groupOffset: (at - (count - 1) / 2) / count, ...rest };
	};

	// Each has its foot as its base, so that it rises as the others do. A box is read by its median.
	if (kind === 'band' || kind === 'stem' || kind === 'box' || mark.floating) {
		return runs.map((run, index) => layer(index, { across: run.xs, up: run.yEnds ?? run.ys, base: run.ys, upEnd: run.yEnds ?? run.ys, values: run.box?.median ?? run.ys, box: run.box }));
	}
	if (kind === 'cell') return runs.map((run, index) => layer(index, { across: run.xs, up: run.ys, values: run.amounts ?? run.xs.map(() => NaN) }));

	const normalised = stacks && stacking === 'normalised';
	// A stream. Each place's stack starts half its whole below the middle.
	const centred = kind === 'area' && stacking === 'centred';
	const placesIn = (run: (typeof runs)[number]) => (lying ? run.ys : run.xs);
	const valuesIn = (run: (typeof runs)[number]) => (lying ? run.xs : run.ys);

	/** Each place's whole, and how far up and down from zero it is stacked so far. */
	const whole = new Map<number, number>();
	const above = new Map<number, number>();
	const below = new Map<number, number>();
	if (normalised || centred) {
		for (const run of runs) {
			valuesIn(run).forEach((value, index) => {
				const place = placesIn(run)[index]!;
				// A negative value has no thickness in a stream. It is still said as itself.
				if (present(value)) whole.set(place, (whole.get(place) ?? 0) + (centred ? Math.max(value, 0) : Math.abs(value)));
			});
		}
	}
	if (normalised && runs.length === 1) {
		// One series is the whole of every place, and every bar would be full. Its whole
		// is the series', and each place is its share of that, as a sector is.
		const total = [...whole.values()].reduce((sum, it) => sum + it, 0);
		for (const place of whole.keys()) whole.set(place, total);
	}
	if (centred) for (const [place, total] of whole) above.set(place, -total / 2);

	return runs.map((run, index) => {
		const places = placesIn(run);
		// What is said, as well as drawn: a share, on an axis of them.
		const values = normalised
			? valuesIn(run).map((value, i) => (present(value) ? (whole.get(places[i]!) ? value / whole.get(places[i]!)! : 0) : NaN))
			: valuesIn(run);
		const base = kind === 'bar' || kind === 'area' ? values.map(() => 0) : undefined;
		const tops = [...values];
		if (stacks) {
			values.forEach((own, i) => {
				const value = centred ? Math.max(own, 0) : own;
				if (Number.isNaN(value)) return;
				const totals = value >= 0 ? above : below;
				const start = totals.get(places[i]!) ?? 0;
				tops[i] = normalised ? snapped(start + value) : start + value;
				base![i] = start;
				totals.set(places[i]!, tops[i]!);
			});
		}
		return layer(index, { across: lying ? tops : run.xs, up: lying ? run.ys : tops, base, acrossEnd: run.xEnds, upEnd: run.yEnds, values });
	});
}

interface AxisAsked {
	/** Half a bar. */
	padding?: number;
	/** Whether it is of shares. */
	percent?: boolean;
	centred?: boolean;
	/** For an end axis, exactly this many steps between its ticks. */
	intervals?: number;
}

function resolveAxis(spec: AxisSpec, [least, most]: readonly [number, number], categories: readonly unknown[], formats: LocaleFormats, asked: AxisAsked): ResolvedAxis {
	const { kind, title, showGridlines, showLabels, position, domain } = spec;
	const { padding = 0, percent = false, centred = false, intervals } = asked;
	const own = spec.label as ((value: unknown) => string) | undefined;
	const shared = { kind, title, showGridlines, showLabels, position };

	if (kind === 'category') {
		const write = (at: number) => {
			const value = Number.isFinite(at) ? categories[Math.round(at)] : undefined;
			return value === undefined ? '' : own ? own(value) : String(value);
		};
		const ticks = categories.map((_, index) => index);
		return { ...shared, low: -0.5, high: Math.max(categories.length, 1) - 0.5, ticks, tickLabels: ticks.map(write), write };
	}
	if (kind === 'number' && centred && !domain) return centredAxis(spec, Math.max(Math.abs(least) || 0, Math.abs(most) || 0) || 1, formats);

	let [low, high] = domain ?? [least, most];
	if (!domain && (spec.includeZero || percent)) [low, high] = [Math.min(low, 0), Math.max(high, percent ? 1 : 0)];
	low -= padding;
	high += padding;
	const ticks =
		kind === 'date'
			? dateTicks(low, high, spec.tickCount, firstDay(formats))
			: kind === 'instant'
				? instantTicks(low, high, spec.tickCount, spec.timeZone, firstDay(formats))
				: intervals
					? alignedTicks(low, high, intervals)
					: niceTicks(low, high, spec.tickCount);
	// Bars end half a bar out from the first and the last. Anything else ends on a tick.
	const fixed = domain !== undefined || padding > 0;
	const from = fixed ? low : kind === 'number' ? ticks.low : lesser(low, ticks.low);
	const to = fixed ? high : kind === 'number' ? ticks.high : greater(high, ticks.high);
	const shown = ticks.values.filter((it) => it >= from - 1e-9 && it <= to + 1e-9);
	const axis = { ...shared, low: from, high: to, ticks: shown };

	if (own) {
		const write = (value: number) => own(decode(kind, value));
		return { ...axis, tickLabels: shown.map(write), write };
	}
	if (kind === 'number') {
		const digits = ticks.fractionDigits;
		// 80% is that whatever the ticks are stepped in, and a third is 33.3%.
		const precision = (value: number) => (percent ? Math.min(precisionOf(value * 100, 0), 1) : precisionOf(value, digits));
		const writeTo = (value: number, places: number) => (percent ? formats.percent(value, places) : formats.decimal(value, places));
		const write = (value: number) => writeTo(value, precision(value));
		return {
			...axis,
			tickLabels: shown.map((value) => writeTo(value, percent ? Math.max(0, digits - 2) : digits)),
			write,
			writeAll: (values) => {
				const places = Math.max(0, ...values.filter(present).map(precision));
				return values.map((value) => (present(value) ? writeTo(value, places) : write(value)));
			},
		};
	}

	const dates = kind === 'date' ? dateOfDay : (at: number) => localIn(at, spec.timeZone);
	const labelAfter = (value: number, before: number | undefined) => {
		const [at, last] = [dates(value), before === undefined ? undefined : dates(before)];
		if (!ticks.clock) return dateLabel(at, ticks.unit ?? 'day', last, formats);
		const time = localIn(value, spec.timeZone);
		// With the date where that has changed, so that a reader of a night's chart knows
		// which side of midnight they are on.
		return last && last.year === at.year && last.month === at.month && last.day === at.day ? formats.time(time) : formats.dateTime(at, time);
	};
	return {
		...axis,
		tickLabels: shown.map((value, index) => labelAfter(value, shown[index - 1])),
		write: (value) => (kind === 'date' ? formats.date(dateOfDay(value), 'medium') : formats.dateTime(dates(value), localIn(value, spec.timeZone))),
		labelAfter,
	};
}

const firstDay = (formats: LocaleFormats): DayOfWeek => formats.conventions.firstDayOfWeek;
/** The lesser, or the one there is. */
const lesser = (a: number, b: number) => (Number.isNaN(a) ? b : Math.min(a, b));
const greater = (a: number, b: number) => (Number.isNaN(a) ? b : Math.max(a, b));

/**
 * A tick in the unit its ticks are in. A month has its year at the first and
 * wherever that changes from the tick labelled before it. Were it January that
 * said it, a chart with room for every other month might never say it.
 */
function dateLabel(date: LocalDate, unit: DateUnit, before: LocalDate | undefined, formats: LocaleFormats): string {
	if (unit === 'year') return formats.digits(date.year);
	if (unit !== 'month') return formats.date(date, 'short');
	return before?.year === date.year ? formats.monthName(date.month, 'abbreviated') : formats.monthAndYear(date);
}

/** A stream's value axis: as far below the middle as above, with no ticks, since where a stream is measures nothing. */
function centredAxis({ kind, title, position, tickCount, label }: AxisSpec, reach: number, formats: LocaleFormats): ResolvedAxis {
	const digits = niceTicks(0, reach, tickCount).fractionDigits;
	const write = (label as ((value: number) => string) | undefined) ?? ((value: number) => formats.decimal(value, precisionOf(value, digits)));
	return { kind, title, position, low: -reach, high: reach, ticks: [], tickLabels: [], showGridlines: false, showLabels: false, write, centred: true };
}

/** Places in at most so many groups of neighbours, for what a screen reader goes through. */
export function groupPlaces(places: readonly number[], limit: number): number[][] {
	const size = Math.max(1, Math.ceil(places.length / limit));
	return Array.from({ length: Math.ceil(places.length / size) }, (_, index) => places.slice(index * size, (index + 1) * size));
}
