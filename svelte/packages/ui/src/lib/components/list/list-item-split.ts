/** One half's share of a split row: a part of its width, or a square as wide as the row is tall. */
type Share = number | 'square';

/**
 * How a `SplitListItem`'s width is shared between its halves.
 *
 * - `halves`: evenly.
 * - `autoSquare`: a square at the end, for the one thing to do with the row beside it.
 * - `squareAuto`: the same, with the square at the start.
 * - `twoToOne` and `oneToTwo`: two thirds and a third.
 * - `{ start: 3, end: 1 }`: any other two shares, each over 0.
 */
export type ListItemSplit = 'halves' | 'autoSquare' | 'squareAuto' | 'twoToOne' | 'oneToTwo' | { start: number; end: number };

const presets: Record<Extract<ListItemSplit, string>, [Share, Share]> = {
	halves: [1, 1],
	autoSquare: [1, 'square'],
	squareAuto: ['square', 1],
	twoToOne: [2, 1],
	oneToTwo: [1, 2],
};

/** The two halves' shares, and which is square if one is. */
export function splitShares(split: ListItemSplit): { columns: string; square?: 'start' | 'end' } {
	const [start, end] = typeof split === 'string' ? presets[split] : [split.start, split.end];
	if ([start, end].some((it) => it !== 'square' && !(it > 0))) throw new Error(`A SplitListItem's halves both need a share over 0, and not ${start} and ${end}`);
	const column = (share: Share) => (share === 'square' ? 'min(var(--_square), calc((100% - var(--k-list-item-spacing)) / 2))' : `minmax(0, ${share}fr)`);
	return { columns: `${column(start)} ${column(end)}`, square: start === 'square' ? 'start' : end === 'square' ? 'end' : undefined };
}
