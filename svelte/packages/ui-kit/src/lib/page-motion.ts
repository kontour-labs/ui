/** How a page gives way to the next: `ui`'s `PageMotion`, `fade` for a change of subject, or a cut. */
export type PageMotionKind = 'push' | 'pop' | 'fade' | 'none';

/**
 * How to go from one page to another, from where they are in the app. Each is its
 * path, and then those of the pages above it, up to one with none.
 *
 * Further in is a push, and further out a pop, whichever way the reader went
 * about it. Under different pages, as a bar's destinations are, neither is
 * further along, so it fades. Side by side, it is the way through the history.
 *
 * @param delta The steps through the history, where it was back or forward.
 */
export function pageMotionFor(from: readonly string[], to: readonly string[], delta = 1): PageMotionKind {
	const [here, there] = [from[0]!, to[0]!];
	if (here === there) return 'none';
	if (to.includes(here)) return 'push';
	if (from.includes(there)) return 'pop';
	if (from.at(-1) !== to.at(-1)) return 'fade';
	return delta < 0 ? 'pop' : 'push';
}
