/** What goes in one place of a `Pagination` row: a page, counted from 0, or `…` for the ones left out. */
export type PaginationSlot = { type: 'page'; index: number } | { type: 'gap' };

/**
 * Which pages to show of `pageCount`, with `window` either side of `page`, and
 * always the first and the last.
 *
 * A range that fits is shown whole, and a gap that would stand for one page is
 * that page: `1 2 … 5` is as wide as `1 2 3 4 5`, and says less.
 */
export function paginationSlots(page: number, pageCount: number, window = 1): PaginationSlot[] {
	const at = (index: number): PaginationSlot => ({ type: 'page', index });
	if (pageCount <= 0) return [];
	if (pageCount <= 2 * window + 5) return Array.from({ length: pageCount }, (_, index) => at(index));

	const shown = new Set([0, pageCount - 1]);
	for (let index = page - window; index <= page + window; index++) if (index >= 0 && index < pageCount) shown.add(index);

	const slots: PaginationSlot[] = [];
	let previous: number | undefined;
	for (const index of [...shown].sort((one, other) => one - other)) {
		if (previous !== undefined && index === previous + 2) slots.push(at(index - 1));
		else if (previous !== undefined && index > previous + 1) slots.push({ type: 'gap' });
		slots.push(at(index));
		previous = index;
	}
	return slots;
}

/** The square a page's number is in, before any room for a finger round it. */
export const pageButtonSize = 36;
/** What a gap takes, whether it can be pressed or not. */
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
 * The most pages either side, up to `requested`, whose row fits. One number too
 * few costs little, and one too many puts the last page off the screen.
 */
export function widestWindow(page: number, pageCount: number, requested: number, { available, button, arrow, gap }: RowMeasurements): number {
	for (let window = requested; window > 0; window--) {
		const slots = paginationSlots(page, pageCount, window);
		const gaps = slots.filter((slot) => slot.type === 'gap').length;
		if (2 * arrow + button * (slots.length - gaps) + gapWidth * gaps + gap * (slots.length + 1) <= available) return window;
	}
	return 0;
}
