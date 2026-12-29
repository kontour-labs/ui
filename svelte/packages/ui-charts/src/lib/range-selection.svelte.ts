import type { MarkedRange } from './focus.ts';

/**
 * What a range marked on a chart is.
 *
 * - `'across'`: a stretch of the axis across, the whole height of the plot. Along
 *   categories it is read as the first and last it takes in: those whose bands it
 *   reaches into on a chart with bars, boxes, cells or rectangles, and those whose
 *   places are inside it on one of lines, areas and points, which can be none.
 * - `'box'`: across and up, for the points in a corner of a scatter plot. Only where
 *   both axes are numbers or times. It is `'across'` where either is of categories.
 */
export type ChartRangeMode = 'across' | 'box';

interface Marked<X, Y> {
	xStart: X | null;
	xEnd: X | null;
	yStart: Y | null;
	yEnd: Y | null;
	/** As a drag marked it, which is where it is drawn. Nothing for one set by its values. */
	drag?: MarkedRange;
}

const nothing: Marked<never, never> = { xStart: null, xEnd: null, yStart: null, yEnd: null };

/** Marks what a drag did. The library's own. */
export let markDrag: <X, Y>(state: ChartRangeSelectionState<X, Y>, marked: Partial<Marked<X, Y>> & { drag: MarkedRange }) => void;
export let dragOf: (state: ChartRangeSelectionState<never, never>) => MarkedRange | undefined;

/**
 * The range that a reader has marked on a `Chart`, across it or in a box. Each pair
 * is in order, and `null` for nothing marked.
 *
 * ```ts
 * const range = new ChartRangeSelectionState<LocalDate, number>();
 * ```
 *
 * ```svelte
 * <Chart rangeSelection={range} xAxis={ChartAxis.date()} yAxis={ChartAxis.number()} … />
 * <p>{range.xStart ? `From ${theme.formats.date(range.xStart)}` : 'Drag across the chart'}</p>
 * ```
 *
 * A mouse marks one by dragging, and a finger by holding and then dragging, since a
 * plain drag across moves the selected place. From the keyboard, Shift and the
 * arrows stretch one from the selected place. A press on the chart or anywhere else
 * lets go of it, as Escape does.
 *
 * It is a range of the axes and not of the data. The chart doesn't say which points
 * are in it: read `xStart` and `xEnd` against your own.
 */
export class ChartRangeSelectionState<X = unknown, Y = unknown> {
	/** Whether a range is a stretch across or a box. */
	readonly mode: ChartRangeMode;
	#marked = $state.raw<Marked<X, Y>>(nothing);

	static {
		markDrag = (state, marked) => (state.#marked = { ...nothing, ...marked });
		dragOf = (state) => state.#marked.drag;
	}

	constructor({ mode = 'across' }: { /** Whether a range is a stretch across or a box. A stretch where it is left out. */ mode?: ChartRangeMode } = {}) {
		this.mode = mode;
	}

	/** Where it starts across. */
	get xStart(): X | null {
		return this.#marked.xStart;
	}
	/** Where it ends across. */
	get xEnd(): X | null {
		return this.#marked.xEnd;
	}
	/** Where a box starts up. */
	get yStart(): Y | null {
		return this.#marked.yStart;
	}
	/** Where a box ends up. */
	get yEnd(): Y | null {
		return this.#marked.yEnd;
	}

	/** Whether nothing is marked. */
	get isEmpty(): boolean {
		return this.xStart === null;
	}

	/**
	 * Marks from one place to another across, and for a box from one value to another up. Give each pair in order.
	 *
	 * @param xStart Where the range starts across.
	 * @param xEnd Where the range ends across.
	 * @param yStart Where a box starts up. `null` for a stretch across.
	 * @param yEnd Where a box ends up. `null` for a stretch across.
	 */
	select(xStart: X, xEnd: X, yStart: Y | null = null, yEnd: Y | null = null): void {
		this.#marked = { xStart, xEnd, yStart, yEnd };
	}

	/** Marks nothing. */
	clear(): void {
		this.#marked = nothing;
	}
}
