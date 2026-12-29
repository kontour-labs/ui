import type { ChartSeries, SeriesStyle } from './series.ts';

/** One part of a `SectorChart`'s whole. */
export interface Sector {
	/** What it is, which gives it its colour and its name in the legend. */
	series: ChartSeries;
	/** How much of the whole it is, in units of your own. */
	value: number;
	/** How it is drawn, over its series' own look. */
	style?: SeriesStyle;
}

/** What the sectors of a `SectorChart` are made from. */
export interface SectorOptions<T> {
	/** How much of the whole each is. One of zero or less draws nothing, and is said as 0%. */
	value: (item: T) => number;
	/** What each is, which gives it its colour. */
	series: (item: T) => ChartSeries;
	/** How every sector is drawn, over its series' own look. */
	style?: SeriesStyle;
}

/**
 * A sector for each item, for a `SectorChart`: its share is its value over the sum of every value in the chart.
 *
 * @param items The parts of the whole.
 */
export const sectors = <T>(items: readonly T[], { value, series, style }: SectorOptions<T>): Sector[] =>
	items.map((item) => ({ series: series(item), value: value(item), style }));
