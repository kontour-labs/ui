/** One of the tabs that isn't being carried: where it starts along the strip as it is drawn, and how long it is. */
export interface StripTab {
	start: number;
	size: number;
}

/** How much of a neighbour a carried tab covers before it takes its place. */
const edgeShare = 0.4;
/** How much of its own length it comes back before it gives the place up again. */
const backShare = 0.2;

/**
 * Which place a tab carried along its strip would take.
 *
 * It is kept between the strip's ends, so its middle never reaches the middle of
 * the first tab, and it is judged by its edges instead. Covering part of a
 * neighbour takes its place, and the neighbour then moves to the other side,
 * where more of it is covered than it took: so the place just left is given back
 * only once the tab has come back some way, or one crossing would trade the two
 * over and over.
 */
export class CarriedPlace {
	/** Counted without the carried tab itself, which is where it would be put. */
	index: number;
	#left: number | undefined;
	#leftAt = 0;

	constructor(index: number) {
		this.index = index;
	}

	/** With the carried tab from `start`, for `size`, over the `others` in order. Says whether its place changed. */
	move(start: number, size: number, others: readonly StripTab[]): boolean {
		const end = start + size;
		const gap = this.index;
		let index = gap;
		others.forEach((other, place) => {
			if (place < gap) {
				if (start < other.start + other.size * (1 - edgeShare)) index = Math.min(index, place);
			} else if (end > other.start + other.size * edgeShare) {
				index = Math.max(index, place + 1);
			}
		});
		index = Math.min(index, others.length);
		if (index === this.#left) {
			// Back toward the place it left, and not only away from where it traded.
			const returned = index < gap ? this.#leftAt - start : start - this.#leftAt;
			if (returned < size * backShare) index = gap;
		}
		if (index === gap) return false;
		this.#left = gap;
		this.#leftAt = start;
		this.index = index;
		return true;
	}
}
