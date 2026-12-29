/** What goes in one place of a `Pagination` row: a page, counted from 0, or `…` for the ones left out. */
export type PaginationSlot = { type: 'page'; index: number } | { type: 'gap' };

const gap: PaginationSlot = { type: 'gap' };
/** From one page up to another, and that one too. */
const pages = (from: number, to: number): PaginationSlot[] => Array.from({ length: to - from + 1 }, (_, at) => ({ type: 'page', index: from + at }));

/**
 * Which pages to show of `pageCount`, with `window` either side of `page`, and
 * always the first and the last.
 *
 * A range that fits is shown whole, and one that doesn't has as many places on
 * every page of it: near an end there is one gap and not two, and more pages
 * beside that end. A gap never stands for one page alone.
 *
 * @param page The page the reader is on, counted from 0.
 * @param pageCount How many pages there are.
 * @param window How many pages to show on each side of the current one.
 */
export function paginationSlots(page: number, pageCount: number, window = 1): PaginationSlot[] {
	if (pageCount <= 0) return [];
	const last = pageCount - 1;
	if (pageCount <= 2 * window + 5) return pages(0, last);
	const beside = 2 * window + 3;
	if (page < window + 3) return [...pages(0, beside - 1), gap, ...pages(last, last)];
	if (page > last - window - 3) return [...pages(0, 0), gap, ...pages(pageCount - beside, last)];
	return [...pages(0, 0), gap, ...pages(page - window, page + window), gap, ...pages(last, last)];
}

/** What `widestWindow` answers where not even a window of none fits. */
export const compactWindow = -1;

/**
 * The least a row can be: the first page, this one and the last. Four are
 * listed, being no wider than three and a gap.
 */
export function compactSlots(page: number, pageCount: number): PaginationSlot[] {
	const last = pageCount - 1;
	if (pageCount <= 4) return pages(0, last);
	if (page <= 1) return [...pages(0, 1), gap, ...pages(last, last)];
	if (page >= last - 1) return [...pages(0, 0), gap, ...pages(last - 1, last)];
	return [...pages(0, 0), gap, ...pages(page, page), gap, ...pages(last, last)];
}

/** The square a page's number is in, before any room for a finger round it. */
export const pageButtonSize = 36;
/** The least a gap takes, whether it can be pressed or not. The stylesheet has what two of them share. */
export const gapWidth = 24;

export interface RowMeasurements {
	/** The room there is. */
	available: number;
	/** A page, with its room for a finger. */
	button: number;
	/** The arrow at either end, with its own. */
	arrow: number;
	/** Between each two. */
	gap: number;
}

/**
 * The most pages either side, up to `requested`, whose row fits, whichever page
 * it is on. One number too few costs little, and one too many puts the last page
 * off the screen.
 */
export function widestWindow(pageCount: number, requested: number, { available, button, arrow, gap }: RowMeasurements): number {
	for (let window = requested; window >= 0; window--) {
		const slots = Math.min(pageCount, 2 * window + 5);
		const numbers = pageCount > slots ? button * (slots - 1) + gapWidth : button * slots;
		if (2 * arrow + numbers + gap * (slots + 1) <= available) return window;
	}
	return compactWindow;
}
