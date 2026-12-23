import { clamp } from '../../interaction/clamp.ts';

/**
 * `slide` is a strip that moves under the window. `hero` is boxes that wipe over
 * pictures holding still, with some of the next page beside the current one where
 * `peek` asks for it.
 */
export type CarouselStyle = 'slide' | 'hero';

/** How far into the next page a drag has to reach before letting go turns it, as a share of a page. */
export const snapThreshold = 0.25;
/** How fast a finger lets go of a page for it to be a flick, in pixels a second. */
export const flickSpeed = 400;

/**
 * The page a carousel goes to when it is let go at `position`, a page and a
 * fraction, having last moved forward or back. A flick goes the way it is going,
 * and anything slower has to have come far enough from where it started.
 *
 * `design/fixtures/carousel.json` holds it to Compose's.
 */
export function settledPage(position: number, forward: boolean, velocity = 0): number {
	const page = Math.floor(position);
	const past = position - page;
	if (past < 0.001) return page;
	if (past > 0.999) return page + 1;
	if (Math.abs(velocity) >= flickSpeed) return velocity > 0 ? page + 1 : page;
	const turned = (forward ? past : 1 - past) >= snapThreshold;
	return turned === forward ? page + 1 : page;
}

/** The nearest of `count` pages that there is. */
export const pageWithin = (page: number, count: number): number => clamp(page, 0, Math.max(0, count - 1));
