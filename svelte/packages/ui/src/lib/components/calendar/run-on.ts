import type { WeekPack, WeekPlacement } from './week-packing.ts';

/** The piece of an event on a line of a page beside, if it is there. */
const pieceOf = ({ item, row }: WeekPlacement, pack: WeekPack | undefined) => pack?.placed.find((it) => it.row === row && it.item.at === item.at)?.item;

/**
 * How far along itself a bar's title is, as a share of the piece of it on a page,
 * where it runs on into the page beside on the same line.
 *
 * The two pages' pieces have one title between them, which stays where it is on
 * screen as they slide under it. Each draws it, cut to itself, so that the halves
 * meet where the pages do. The bar's own end takes it along once it gets there.
 * `seen` is where the screen starts, in days from the start of this page.
 */
export function runOf(placement: WeekPlacement, days: number, seen: number, before: WeekPack | undefined, after: WeekPack | undefined): number {
	const { from, to, continuesBefore, continuesAfter } = placement.item;
	const [earlier, later] = [continuesBefore ? pieceOf(placement, before) : undefined, continuesAfter ? pieceOf(placement, after) : undefined];
	if (!earlier && !later) return 0;
	const first = earlier ? earlier.from - days : from;
	const last = later ? later.to + days + 1 : to + 1;
	// A day of it at least, for the title to be in.
	const place = Math.max(first, Math.min(Math.max(first, seen), last - 1));
	return (place - from) / (to + 1 - from);
}
