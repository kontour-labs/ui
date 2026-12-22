import { banded } from '../interaction/rubber-band.svelte.ts';

export interface Point {
	x: number;
	y: number;
}

/** How far a toast has to be dragged before letting go sends it away, as a share of its height. */
const swipeAway = 0.33;
/** How far back inside that a finger has to come, in pixels, before it no longer would: more than a tremble. */
const swipeHysteresis = 8;
/** What a pull the wrong way approaches, as a share of its height. */
const wrongWay = 0.35;
/** How much of the front one's pull those behind it take: enough to answer it, and still be where they were. */
export const pillLean = 1 / 7;

/**
 * Whether a drag is aimed back into the screen, which is the one way that a
 * toast doesn't go. Towards its edge and to either side do, each with 45 degrees
 * round it, and that leaves this quarter.
 */
export function refusesToLeave({ x, y }: Point, atBottom: boolean): boolean {
	return (atBottom ? -y : y) > Math.abs(x);
}

/** Whether letting go now would send it away. `already` is what this last answered, which it holds on to for a little. */
export function passesTheLine(pull: Point, height: number, atBottom: boolean, already: boolean): boolean {
	const line = height * swipeAway;
	return !refusesToLeave(pull, atBottom) && Math.hypot(pull.x, pull.y) >= (already ? line - swipeHysteresis : line);
}

/** Where a toast is drawn for how far it has been pulled: with the finger, except back into the screen, where it resists. */
export function toastTravel({ x, y }: Point, height: number, atBottom: boolean): Point {
	const back = atBottom ? -y : y;
	if (back <= 0 || height <= 0) return { x, y };
	const given = banded(back, height * wrongWay);
	return { x, y: atBottom ? -given : given };
}

/**
 * How far back each of `shown` sits, oldest first: 0 is the front.
 *
 * While a stack is gathered it is one pill, so one that stays counts all of the
 * gathered as a single place. The gathered keep places of their own.
 */
export function depths<T>(shown: readonly T[], gathered: (each: T) => boolean): number[] {
	return shown.map((each, index) => {
		const after = shown.slice(index + 1);
		if (gathered(each)) return after.length;
		const loose = after.filter((other) => !gathered(other)).length;
		return loose + (loose < after.length ? 1 : 0);
	});
}
