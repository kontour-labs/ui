import type { ChartSeries, SeriesStyle } from './series.ts';

/** One part of a `SectorChart`'s whole. */
export interface Sector {
	series: ChartSeries;
	value: number;
	style?: SeriesStyle;
}

export interface SectorOptions<T> {
	/** How much of the whole each is. One of zero or less draws nothing, and is said as 0%. */
	value: (item: T) => number;
	/** What each is, which gives it its colour. */
	series: (item: T) => ChartSeries;
	style?: SeriesStyle;
}

/** A sector for each item, for a `SectorChart`: its share is its value over the sum of every value in the chart. */
export const sectors = <T>(items: readonly T[], { value, series, style }: SectorOptions<T>): Sector[] =>
	items.map((item) => ({ series: series(item), value: value(item), style }));
