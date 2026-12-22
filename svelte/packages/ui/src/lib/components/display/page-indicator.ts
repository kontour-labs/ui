/**
 * The row's own sums, in the two lengths it is made of rather than in pixels, so
 * that CSS can finish them and the server's HTML has the pill in its place.
 *
 * `steps` is how many times a small dot and the space after it, and `widths` how
 * many times what a wide dot has over a small one.
 */
export interface DotEdge {
	steps: number;
	widths: number;
}

const mix = (a: DotEdge, b: DotEdge, by: number): DotEdge => ({
	steps: a.steps + (b.steps - a.steps) * by,
	widths: a.widths + (b.widths - a.widths) * by,
});

/** Where dot `page` starts, where each has `wide` of its extra width, from 0 to 1. */
export function dotStart(wide: readonly number[], page: number): DotEdge {
	let widths = 0;
	for (let before = 0; before < page; before++) widths += wide[before]!;
	return { steps: page, widths };
}

/** Where dot `page` ends, short of the width of a small one. */
export function dotEnd(wide: readonly number[], page: number): DotEdge {
	const { steps, widths } = dotStart(wide, page);
	return { steps, widths: widths + wide[page]! };
}

/**
 * The two ends of the pill at `position`, which is a fraction between two pages.
 * Its front goes in the first half of the way and its back in the second, so it
 * stretches over both dots and never leaves the row.
 */
export function pillEnds(wide: readonly number[], position: number): { start: DotEdge; end: DotEdge } {
	const last = wide.length - 1;
	const at = Math.min(Math.max(position, 0), last);
	const from = Math.floor(at);
	const to = Math.min(from + 1, last);
	const along = at - from;
	return {
		start: mix(dotStart(wide, from), dotStart(wide, to), Math.max(0, along * 2 - 1)),
		end: mix(dotEnd(wide, from), dotEnd(wide, to), Math.min(1, along * 2)),
	};
}

/** The page a key asks for, or nothing where the key isn't one of the row's. */
export function pageForKey(key: string, current: number, count: number, vertical: boolean, rtl: boolean): number | undefined {
	const forward = rtl ? -1 : 1;
	const target = (
		{
			...(vertical ? { ArrowDown: current + 1, ArrowUp: current - 1 } : { ArrowRight: current + forward, ArrowLeft: current - forward }),
			Home: 0,
			End: count - 1,
		} as Record<string, number>
	)[key];
	return target === undefined ? undefined : Math.min(Math.max(target, 0), count - 1);
}
