import type { ChartSeries } from './series.ts';

/**
 * Which place along a `Chart` is selected: the value across that a reader tapped,
 * dragged to, pointed at, or went to with the arrow keys.
 *
 * ```ts
 * const selection = new ChartSelectionState<LocalDate>();
 * ```
 *
 * ```svelte
 * <Chart {selection} xAxis={ChartAxis.date()} … />
 * <p>{selection.x ? theme.formats.date(selection.x) : 'Choose a day'}</p>
 * ```
 *
 * A place and not a point: every series' value there is selected with it, since
 * what a reader asks is what it was in March. A `SectorChart`'s is a
 * `ChartSelectionState<ChartSeries>`, the series of the sector chosen.
 */
export class ChartSelectionState<X = unknown> {
	#x = $state.raw<X | null>(null);

	constructor({ initialX = null }: { /** The place that is selected to begin with. None where it is left out. */ initialX?: X | null } = {}) {
		this.#x = initialX;
	}

	/** The value across that is selected, or `null` for none. */
	get x(): X | null {
		return this.#x;
	}

	/**
	 * Selects a place. One between two of the chart's selects the nearer.
	 *
	 * @param x The place to select.
	 */
	select(x: X): void {
		this.#x = x;
	}

	/** Selects nothing. */
	clear(): void {
		this.#x = null;
	}
}

/**
 * Whether a mouse resting over a `Chart` or a `SectorChart` selects what it is
 * over. A click does whatever this says, as a tap, the keys and a screen reader do.
 *
 * - `'always'`: it does, and goes on doing so with its button down marking a range.
 * - `'exceptWhileDragging'`: it does, but not from the press to the release on a
 *   chart that marks ranges, so that nothing is drawn over the range as it opens.
 * - `'never'`: moving over the chart selects nothing, and lets go of nothing.
 */
export type ChartHoverSelection = 'always' | 'exceptWhileDragging' | 'never';

/** What is at the selected place, for a chart's `tooltip`. */
export interface ChartSelection<X> {
	/** The value across that is selected. */
	x: X;
	/** The same, as the axis writes it. */
	label: string;
	/** Every series' value there, in the order the series first appear. */
	values: ChartSelectedValue[];
}

/** One series' value at the selected place. */
export interface ChartSelectedValue {
	/** Which series the value is of. */
	series: ChartSeries;
	/** In the units of the axis it is measured along. */
	value: number;
	/** The same, as that axis writes it. */
	label: string;
}
