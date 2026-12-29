import type { LocalDate } from '@kontour-labs/ui';
import { dateOfDay, dayOfDate } from './days.ts';

/**
 * Which edge of the plot an axis is along. `'auto'` is the bottom for the axis
 * across, and the start edge for the axis up. `'start'` is the top or the start
 * edge, and `'end'` the bottom or the end edge.
 */
export type ChartAxisPosition = 'auto' | 'start' | 'end';

export type AxisKind = 'number' | 'date' | 'instant' | 'category';

/** What an axis was asked for, in the chart's own units. */
export interface AxisSpec {
	kind: AxisKind;
	title?: string;
	position: ChartAxisPosition;
	showGridlines: boolean;
	showLabels: boolean;
	tickCount: number;
	domain?: readonly [low: number, high: number];
	includeZero: boolean;
	categories?: readonly unknown[];
	/** The app's own writing of a value on it. */
	label?: (value: never) => string;
	timeZone?: string;
}

/** What every kind of axis can be given. */
export interface AxisOptions {
	/** What the axis measures: "Riders", "Temperature (°C)". Drawn along it, and said first in what a screen reader hears of it. */
	title?: string;
	/** Which edge of the plot it is along. */
	position?: ChartAxisPosition;
	/** Whether a line runs across the plot from each tick. */
	showGridlines?: boolean;
	/** Whether its ticks are written out. */
	showLabels?: boolean;
}

/** What `ChartAxis.number` can be given. */
export interface NumberAxisOptions extends AxisOptions {
	/** What it spans. The data's, out to the nearest round steps, where it is left out, and to zero for bars and areas, whose length is the value. */
	domain?: readonly [low: number, high: number];
	/** How a tick, and any value on it, is written. The theme's formats write it, to the precision of the ticks, where it is left out. */
	label?: (value: number) => string;
	/** About how many ticks. The steps are round, so it is a target and not a promise. */
	tickCount?: number;
	/** Whether zero is always on it, as it is for a bar or an area whatever this says. */
	includeZero?: boolean;
}

/** What `ChartAxis.date` can be given. */
export interface DateAxisOptions extends AxisOptions {
	/** The first and the last day it spans: the data's, where it is left out. */
	domain?: readonly [first: LocalDate, last: LocalDate];
	/** How a tick, and any date on it, is written: in the unit the ticks are in, where it is left out. */
	label?: (value: LocalDate) => string;
	/** About how many ticks. */
	tickCount?: number;
}

/** What `ChartAxis.instant` can be given. */
export interface InstantAxisOptions extends AxisOptions {
	/**
	 * Whose clock the ticks are read off, by its IANA name: `'Australia/Perth'`. The
	 * browser's, where it is left out. Give it for a page that a server draws, whose
	 * own clock is not the reader's.
	 */
	timeZone?: string;
	/** The first and the last moment it spans: the data's, where it is left out. */
	domain?: readonly [first: Date, last: Date];
	/** How a tick, and any moment on it, is written: the time, with the date where that changes, where it is left out. */
	label?: (value: Date) => string;
	/** About how many ticks. */
	tickCount?: number;
}

/** What `ChartAxis.category` can be given. */
export interface CategoryAxisOptions<C> extends AxisOptions {
	/** The bands, in order: the values the marks use, as they first appear, where it is left out. Given, it also says which appear at all. */
	categories?: readonly C[];
	/** How a category is written. A string is its own label. */
	label?: (value: C) => string;
}

/** What an axis was made with. The library's own. */
export let specOf: (axis: ChartAxis<never>) => AxisSpec;

/**
 * One axis of a `Chart`: what its values are, and how they are labelled.
 *
 * ```svelte
 * <Chart xAxis={ChartAxis.date()} yAxis={ChartAxis.number({ title: 'Riders' })} … />
 * ```
 *
 * | | Values | Ticks and labels |
 * |---|---|---|
 * | `number` | numbers | round steps, 1, 2, 2.5 or 5 of a power of ten, in the reader's digits |
 * | `date` | `LocalDate` | days, weeks, months or years, whichever fits, in the reader's words |
 * | `instant` | `Date` | seconds, minutes or hours on the clock of a time zone, then as `date`'s |
 * | `category` | anything | one band each, in order |
 *
 * A bar runs along whichever axis is the number. With a category axis across and
 * a number up, bars stand. The other way round they lie on their side, which is
 * better for long names.
 */
export class ChartAxis<out V> {
	#spec!: AxisSpec;
	// What makes an axis of dates a different type from one of numbers.
	declare private readonly values: V;

	private constructor() {}

	static {
		specOf = (axis) => axis.#spec;
	}

	static #of<V>(kind: AxisKind, rest: Omit<AxisSpec, 'kind' | 'tickCount' | 'includeZero'> & Partial<AxisSpec>): ChartAxis<V> {
		const axis = new ChartAxis<V>();
		axis.#spec = { kind, tickCount: 5, includeZero: false, ...rest };
		return axis;
	}

	// About five ticks, so that a chart as tall as a card has room between its
	// gridlines for a label at 200% text.

	/** An axis of numbers, with round steps between its ticks. */
	static number({ title, domain, label, position = 'auto', showGridlines = true, showLabels = true, tickCount = 5, includeZero = false }: NumberAxisOptions = {}): ChartAxis<number> {
		return ChartAxis.#of('number', { title, domain, label, position, showGridlines, showLabels, tickCount, includeZero });
	}

	/** An axis of days, ticked by whichever unit of the calendar fits: days, weeks from the reader's first day, months or years. */
	static date({ title, domain, label, position = 'auto', showGridlines = true, showLabels = true, tickCount = 5 }: DateAxisOptions = {}): ChartAxis<LocalDate> {
		return ChartAxis.#of('date', { title, domain: domain && [dayOfDate(domain[0]), dayOfDate(domain[1])], label, position, showGridlines, showLabels, tickCount });
	}

	/**
	 * An axis of moments, ticked on the clock of a time zone for a span of a day or
	 * less, and by the calendar, as `date` is, for a longer one. A tick at three on
	 * the day the clocks go forward is two hours after the one at midnight, as
	 * somebody who was there would say.
	 */
	static instant({ title, timeZone, domain, label, position = 'auto', showGridlines = true, showLabels = true, tickCount = 5 }: InstantAxisOptions = {}): ChartAxis<Date> {
		return ChartAxis.#of('instant', { title, timeZone, domain: domain && [domain[0].getTime(), domain[1].getTime()], label, position, showGridlines, showLabels, tickCount });
	}

	/** An axis of categories, a band each. */
	// eslint-disable-next-line @typescript-eslint/no-explicit-any -- With nothing to say what they are, they are whatever the marks use.
	static category<C = any>({ title, categories, label, position = 'auto', showGridlines = false, showLabels = true }: CategoryAxisOptions<C> = {}): ChartAxis<C> {
		return ChartAxis.#of('category', { title, categories, label, position, showGridlines, showLabels });
	}
}

/** A value as a number in the chart's own units: itself, a day since 1970, or a millisecond since then. A category is placed by its index. */
export function encode(kind: AxisKind, value: unknown): number {
	if (kind === 'date') return dayOfDate(value as LocalDate);
	return kind === 'instant' ? (value as Date).getTime() : Number(value);
}

/** The value at a place that isn't a category's. */
export function decode(kind: AxisKind, position: number): unknown {
	if (kind === 'date') return dateOfDay(position);
	return kind === 'instant' ? new Date(Math.round(position)) : position;
}
