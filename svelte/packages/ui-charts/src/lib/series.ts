import type { Colour, FillPattern } from '@kontour-labs/ui';

/**
 * One series of a chart: what a legend and a screen reader call it, and what
 * tells its marks from the others'.
 *
 * ```ts
 * line(readings, { x: (it) => it.day, y: (it) => it.level, series: (it) => ({ name: it.station }) });
 * ```
 *
 * Two are the same series when their keys are equal, or their names where they
 * have no key. That keeps a series on its colour as the data changes: the third
 * station to appear has the third colour while it is there, wherever in the list
 * it comes.
 */
export interface ChartSeries {
	/** What it is called, in the reader's language: on the legend, in the tooltip, and to a screen reader. */
	name: string;
	/** What makes it the same series from one set of data to the next, where two could share a name. */
	key?: string | number;
	/** What to draw it with, over what its place in the order gives it. */
	style?: SeriesStyle;
}

/** How a line is stroked, as a second cue beside its colour. With patterns on, series take these in this order. */
export type LinePattern = 'solid' | 'dashed' | 'dotted' | 'dashDot' | 'longDash';

/** The mark at each point, as a second cue beside its colour. With patterns on, series take these in this order, and without them every one is a circle. */
export type PointSymbol = 'circle' | 'square' | 'triangle' | 'diamond' | 'invertedTriangle' | 'cross' | 'plus';

/** How one series is drawn, over what its place in the order gives it: `{ line: 'dashed' }`. */
export interface SeriesStyle {
	/** In place of the palette's. Choose one with at least 3:1 against what the chart is on, as the palette's have. */
	colour?: Colour;
	/** How a line is stroked. */
	line?: LinePattern;
	/** The mark at each point, where points are drawn. */
	symbol?: PointSymbol;
	/** The hatching over the colour of a bar, an area, a rectangle or a sector. */
	pattern?: FillPattern;
}

/** The series of a chart that has only one, and nothing to name. A legend leaves it out, and a screen reader says its values with no name before each. */
export const unnamedSeries: ChartSeries = { name: '' };

/** What tells a series from another. */
export const seriesKey = (series: ChartSeries): string | number => series.key ?? series.name;
export const sameSeries = (a: ChartSeries, b: ChartSeries): boolean => seriesKey(a) === seriesKey(b);
export const isUnnamed = (series: ChartSeries): boolean => seriesKey(series) === '';

export const linePatterns: readonly LinePattern[] = ['solid', 'dashed', 'dotted', 'dashDot', 'longDash'];
export const pointSymbols: readonly PointSymbol[] = ['circle', 'square', 'triangle', 'diamond', 'invertedTriangle', 'cross', 'plus'];
