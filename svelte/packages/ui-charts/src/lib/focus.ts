import type { Mapper } from './frame.ts';
import type { Rect } from './paths.ts';
import { placeAxis, type ResolvedChart } from './resolve.ts';
import { cellBand } from './bars.ts';

/** A range that a reader has marked, in the chart's own units. */
export interface MarkedRange {
	from: number;
	to: number;
	/** Of a box. */
	upFrom?: number;
	upTo?: number;
	/** Whether it is drawn out to the whole of the places at its ends, as one set by its values is among bars and categories. A drag's is drawn where the drag was. */
	whole?: boolean;
}

/** Whether it is wider than a line and, for a box, taller. One that isn't is a hold just taken: it is a line where it starts, fades nothing and reports nothing. */
export const isOpened = ({ whole, from, to, upFrom, upTo }: MarkedRange): boolean =>
	!!whole || (from !== to && (upFrom === undefined || upTo === undefined || upFrom !== upTo));

/**
 * How far past an edge is still on it. A range of whole places ends exactly where
 * the next band begins, and each is worked out by other sums that land a hair apart.
 */
export const edgeSlack = 0.5;

/** A mark outside a marked range is still there, to read the range against. It fades less at high contrast, where a palette that is at 4.5:1 would fall below 3:1. */
const outside = { standard: 0.6, high: 0.8 };

/**
 * Where a marked range has the marks at full strength, in pixels. A line, an area
 * or a band is cut at its edges. A point, a stem or a dumbbell's end is in it where
 * it stands. A bar, a box, a cell or a rectangle is large, and is in it where the
 * range reaches into its band at all.
 */
export class MarkFocus {
	readonly rect: Rect;
	/** Whether it has an extent up as well. */
	readonly boxed: boolean;
	/** How strongly what is outside is drawn. */
	readonly faded: number;

	constructor(rect: Rect, boxed: boolean, faded: number) {
		this.rect = rect;
		this.boxed = boxed;
		this.faded = faded;
	}

	holds(x: number, y: number): boolean {
		return x >= this.rect.left - edgeSlack && x <= this.rect.right + edgeSlack && this.holdsUp(y);
	}

	holdsUp(y: number): boolean {
		return !this.boxed || (y >= this.rect.top - edgeSlack && y <= this.rect.bottom + edgeSlack);
	}

	reachesAcross(from: number, to: number): boolean {
		return Math.max(from, to) > this.rect.left + edgeSlack && Math.min(from, to) < this.rect.right - edgeSlack;
	}

	reachesUp(from: number, to: number): boolean {
		return !this.boxed || (Math.max(from, to) > this.rect.top + edgeSlack && Math.min(from, to) < this.rect.bottom - edgeSlack);
	}
}

/** `focusing` is how far the marks outside have faded, from 0 to 1. */
export function focusOn(range: MarkedRange | undefined, focusing: number, chart: ResolvedChart, m: Mapper, highContrast: boolean): MarkFocus | undefined {
	if (!range || focusing <= 0 || chart.horizontal) return undefined;
	const { rect, boxed } = rangeRect(range, chart, m);
	const faded = highContrast ? outside.high : outside.standard;
	return new MarkFocus(rect, boxed, 1 - (1 - faded) * Math.min(1, focusing));
}

/** Where a marked range is, before it is held to the plot. */
export function rangeRect({ from, to, upFrom, upTo, whole }: MarkedRange, chart: ResolvedChart, m: Mapper): { rect: Rect; boxed: boolean } {
	const { plot } = m.frame;
	const half = whole ? cellBand(placeAxis(chart), chart.step, m.unitX) / 2 : 0;
	const [a, b] = [m.px(from), m.px(to)];
	const boxed = upFrom !== undefined && upTo !== undefined;
	const [c, d] = boxed ? [m.py(upFrom), m.py(upTo)] : [plot.top, plot.bottom];
	return { rect: { left: Math.min(a, b) - half, right: Math.max(a, b) + half, top: Math.min(c, d), bottom: Math.max(c, d) }, boxed };
}
