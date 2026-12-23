/** Somewhere in the window, in pixels. */
export interface Point {
	x: number;
	y: number;
}

/** An edge box of the window's: what `getBoundingClientRect` answers. */
export interface Box {
	left: number;
	top: number;
	right: number;
	bottom: number;
}

/** One thing in a list, by where it starts along it. */
export interface Along {
	/** Where it is among the others, not counting what is being carried. */
	place: number;
	start: number;
	size: number;
}

export const within = (box: Box, { x, y }: Point): boolean => x >= box.left && x < box.right && y >= box.top && y < box.bottom;
export const areaOf = (box: Box): number => (box.right - box.left) * (box.bottom - box.top);

/** How far outside a stretch something is, with which side it is on. */
export const beyond = (at: number, start: number, end: number): number => (at < start ? at - start : at > end ? at - end : 0);

/** How near an end a drag has to be to scroll, in pixels. */
export const scrollEdge = 64;
/** As fast as it scrolls, at the very end, a second. */
export const scrollSpeed = 1600;
/** How long it takes to get up to speed, in milliseconds. */
export const scrollRamp = 400;

/** How deep into an end's zone a point is: 0 in neither, up to 1 at the end, and down to -1 at the start. */
export function edgeDepth(at: number, start: number, end: number): number {
	// Or a short list would be nothing but its two ends.
	const zone = Math.min(scrollEdge, (end - start) / 3);
	if (zone <= 0) return 0;
	if (end - at < zone) return Math.min(1, (zone - (end - at)) / zone);
	if (at - start < zone) return -Math.min(1, (zone - (at - start)) / zone);
	return 0;
}

/** How far to scroll in `frame` milliseconds, at such a depth, having been there for `since`. */
export function scrollStep(depth: number, since: number, frame: number): number {
	const ramp = Math.min(1, Math.max(0.05, since / scrollRamp));
	return (Math.sign(depth) * depth * depth * scrollSpeed * ramp * frame) / 1000;
}

/**
 * Where something carried would go among `others`, by its middle: before the
 * first whose own middle is past it. They are measured with the gap where it is
 * now, which is what holds it still between two places.
 */
export function placeAt(centre: number, others: readonly Along[], last: number, now = 0): number {
	const before = others.find((each) => centre < each.start + each.size / 2);
	const end = others.at(-1);
	return Math.min(last, Math.max(0, before?.place ?? (end ? end.place + 1 : now)));
}

/** Whether a row carried with its middle at `centre` has reached far enough into another to change places with it. */
export function crosses(centre: number, held: { start: number; size: number }, other: { start: number; size: number }): boolean {
	if (centre < other.start || centre > other.start + other.size) return false;
	// Once they have changed places, a taller one may be under the middle again.
	// It has to be clear of that, or the two trade for ever.
	return other.start > held.start ? centre > held.start + other.size : centre < held.start + held.size - other.size;
}

/** Past this far outside its strip a carried tab begins to lean, in pixels. */
const leanAfter = 8;
const leanMost = 6;
const leanResistance = 0.35;

/** How far a thing riding along its list leans after a pointer that has gone `outside` it. */
export function lean(outside: number): number {
	const past = Math.max(0, Math.abs(outside) - leanAfter);
	return past && Math.sign(outside) * leanMost * (1 - Math.exp((-past * leanResistance) / leanMost));
}

/** How strongly a list pulls at what comes near it: 1 from where it takes hold, and 0 its own depth further out. */
export function pull(across: number, capture: number, depth: number): number {
	const near = Math.min(1, Math.max(0, (capture + depth - across) / depth));
	return near * near * (3 - 2 * near);
}

export type KeyStep = 'back' | 'forward' | 'previousTarget' | 'nextTarget' | 'first' | 'last';

/** What a key does to what is being carried, in a list that runs one way or the other. */
export function keyStep(key: string, vertical: boolean, rtl: boolean): KeyStep | undefined {
	switch (key) {
		case 'ArrowUp':
			return vertical ? 'back' : 'previousTarget';
		case 'ArrowDown':
			return vertical ? 'forward' : 'nextTarget';
		case 'ArrowLeft':
		case 'ArrowRight': {
			const on = (key === 'ArrowRight') !== rtl;
			if (vertical) return on ? 'nextTarget' : 'previousTarget';
			return on ? 'forward' : 'back';
		}
		case 'Home':
			return 'first';
		case 'End':
			return 'last';
		default:
			return undefined;
	}
}

/** Two that start within this of each other are in one row, in pixels. */
const rowBand = 48;

/** For sorting: down the page, and along each row of it as it is read. */
export function readingOrder(a: Box, b: Box, rtl: boolean): number {
	const rows = Math.floor(a.top / rowBand) - Math.floor(b.top / rowBand);
	return rows || (rtl ? b.right - a.right : a.left - b.left);
}
