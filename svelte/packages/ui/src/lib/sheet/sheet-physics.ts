/** Where a sheet rests, by the distance of its top edge from its container's, in pixels. A smaller one shows more of it. */
export interface SheetAnchor {
	id: string;
	at: number;
}

/** Which detent is where, by the ids of the detents. Two at the same height are one, under the first's name. */
export function resolveAnchors(detents: readonly { id: string; at: number }[]): SheetAnchor[] {
	const anchors: SheetAnchor[] = [];
	for (const { id, at } of detents) if (!anchors.some((each) => Math.abs(each.at - at) < 0.5)) anchors.push({ id, at });
	return anchors;
}

/** A release slower than this, in pixels a second, is not a flick: the sheet goes to the nearest detent. */
export const flickVelocity = 300;
/** Nor is one whose last run in one direction was shorter than this, which is a finger rolling off the glass. */
export const minThrow = 48;
/** A flick stops at the next detent unless it is at least this fast. */
export const skipVelocity = 5000;
/** How much longer, in seconds, a throw is taken to go on for. */
const projection = 0.2;

/** The detent nearest to `from`. */
export function nearestAnchor(anchors: readonly SheetAnchor[], from: number): SheetAnchor | undefined {
	let nearest: SheetAnchor | undefined;
	for (const anchor of anchors) if (!nearest || Math.abs(anchor.at - from) < Math.abs(nearest.at - from)) nearest = anchor;
	return nearest;
}

/**
 * Where a sheet let go of at `from` comes to rest, thrown at `velocity` pixels a
 * second, down being positive: Compose's `detentAimedAt`.
 */
export function aimedAnchor(anchors: readonly SheetAnchor[], from: number, velocity: number): SheetAnchor | undefined {
	if (Math.abs(velocity) < flickVelocity) return nearestAnchor(anchors, from);
	const aimed = nearestAnchor(anchors, from + velocity * projection);
	const way = Math.sign(velocity);
	const next = nearestAnchor(
		anchors.filter(({ at }) => (at - from) * way > 1),
		from,
	);
	if (next && aimed && Math.abs(velocity) < skipVelocity && (aimed.at - next.at) * way > 0) return next;
	return aimed;
}

/** A finger still this long before it lifted, in milliseconds, had stopped, and threw nothing. */
const stopped = 40;
/** How much of the finger's path a throw is read from. */
const window = 100;

/** Follows a finger, for how fast it was going when it let go. */
export class FingerTrack {
	#path: { time: number; at: number }[] = [];
	#at = 0;
	#run = 0;

	constructor(time: number) {
		this.#path.push({ time, at: 0 });
	}

	move(time: number, by: number): void {
		if (by === 0) return;
		this.#at += by;
		// Starts again where the finger turns.
		this.#run = this.#run > 0 === by > 0 ? this.#run + by : by;
		this.#path.push({ time, at: this.#at });
		if (this.#path.length > 32) this.#path.shift();
	}

	/** Pixels a second, or nothing for a finger that had stopped. */
	velocity(time: number): number {
		const last = this.#path.at(-1)!;
		if (time - last.time > stopped) return 0;
		const first = this.#path.find((each) => last.time - each.time <= window)!;
		return last.time > first.time ? ((last.at - first.at) * 1000) / (last.time - first.time) : 0;
	}

	/** `velocity`, for a sheet: nothing for a finger that only rolled off. */
	throw(time: number): number {
		return Math.abs(this.#run) < minThrow ? 0 : this.velocity(time);
	}
}

/**
 * How far a list thrown at `velocity` pixels a second has gone after `elapsed`
 * milliseconds. A list the browser scrolls does this by itself; this is for one
 * that a drag of the sheet has carried on into, which the browser won't take over.
 */
export function coast(velocity: number, elapsed: number): { distance: number; velocity: number } {
	// What `UIScrollView` keeps of its speed each millisecond.
	const kept = 0.998;
	const left = kept ** elapsed;
	return { distance: (velocity / 1000) * ((left - 1) / Math.log(kept)), velocity: velocity * left };
}
