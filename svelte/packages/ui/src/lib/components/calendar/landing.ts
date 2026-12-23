import { throwFriction, throwLength } from '../selection/velocity.ts';

/** How much of a page a swipe has to go to turn it. */
export const swipeCommit = 1 / 3;
/** How fast it has to be let go of to turn it whatever it went, in pixels a second. */
export const flick = 400;

/**
 * Where a swipe over three days comes to rest, in days from the one it counted
 * from: the nearest, or with a flick, as far as it would have gone, a day at the
 * least and a page at the most. A reader looking at Thursday to Saturday who wants
 * Sunday as well wants one day more, and not a page of Sunday to Tuesday.
 *
 * All of it is in days: how far it has `moved` from the day it counted from, how
 * far in this hold alone, its speed a second and what counts as a flick.
 */
export function threeDaysLanding(moved: number, held: number, speed: number, flick: number, reach: number): number {
	const thrown = Math.round(moved + throwLength(speed, throwFriction));
	const between = (low: number, high: number) => Math.min(Math.max(thrown, low), high);
	if (speed > flick && held > 0) return between(Math.floor(moved) + 1, Math.floor(moved + reach));
	if (speed < -flick && held < 0) return between(Math.ceil(moved - reach), Math.ceil(moved) - 1);
	return Math.round(moved);
}
