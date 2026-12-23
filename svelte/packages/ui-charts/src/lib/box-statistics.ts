/** A box plot's five numbers and what is past its whiskers, in the chart's own units. */
export interface BoxNumbers {
	low: number;
	lowerQuartile: number;
	median: number;
	upperQuartile: number;
	high: number;
	outliers: number[];
}

/** How far past the box a whisker reaches, in box lengths: Tukey's. */
const whiskerReach = 1.5;

/**
 * The box plot of some samples, or nothing where there are none.
 *
 * The quartiles are Hyndman and Fan's seventh method, which R, NumPy and a
 * spreadsheet's `QUARTILE` use, so a chart agrees with the sheet beside it. The
 * whiskers go out to the furthest sample within one and a half box lengths, and
 * every sample past that is an outlier. For whiskers to the least and the most,
 * give `box` the five numbers.
 */
export function boxOf(samples: readonly number[]): BoxNumbers | undefined {
	const sorted = samples.filter((it) => !Number.isNaN(it)).sort((a, b) => a - b);
	if (!sorted.length) return undefined;
	const [lowerQuartile, median, upperQuartile] = [0.25, 0.5, 0.75].map((p) => quantile(sorted, p)) as [number, number, number];
	const reach = whiskerReach * (upperQuartile - lowerQuartile);
	const [lowFence, highFence] = [lowerQuartile - reach, upperQuartile + reach];
	const inside = sorted.filter((it) => it >= lowFence && it <= highFence);
	return {
		low: inside[0] ?? lowerQuartile,
		lowerQuartile,
		median,
		upperQuartile,
		high: inside.at(-1) ?? upperQuartile,
		outliers: sorted.filter((it) => it < lowFence || it > highFence),
	};
}

/** `(n - 1) * p` along the sorted samples, between neighbours. */
export function quantile(sorted: readonly number[], p: number): number {
	const at = (sorted.length - 1) * p;
	const below = Math.floor(at);
	const above = Math.min(below + 1, sorted.length - 1);
	return sorted[below]! + (sorted[above]! - sorted[below]!) * (at - below);
}
