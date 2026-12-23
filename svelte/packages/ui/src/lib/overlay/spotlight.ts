import type { Point, Rect } from './anchoring.ts';

/** About a fingertip's dot: the ball a mark shrinks into between two steps. */
export const ballRadius = 12;
/** How far past the ball the dimming is cleared, fading to nothing. */
export const ballHalo = 14;
/**
 * The share of its shrinking that a mark's words take to fade, and of its growing
 * that the next one's take to come: they are there only while it is a mark's shape.
 */
const handover = 0.3;

const clamp = (value: number, least = 0, most = 1) => Math.min(most, Math.max(least, value));
const between = (from: number, to: number, at: number) => from + (to - from) * at;

export const centreOf = ({ left, top, right, bottom }: Rect): Point => ({ x: (left + right) / 2, y: (top + bottom) / 2 });
export const inflated = ({ left, top, right, bottom }: Rect, by: number): Rect => ({ left: left - by, top: top - by, right: right + by, bottom: bottom + by });
export const ballAt = ({ x, y }: Point): Rect => ({ left: x - ballRadius, top: y - ballRadius, right: x + ballRadius, bottom: y + ballRadius });
export const pointBetween = (from: Point, to: Point, at: number): Point => ({ x: between(from.x, to.x, at), y: between(from.y, to.y, at) });
export const rectBetween = (from: Rect, to: Rect, at: number): Rect => ({
	left: between(from.left, to.left, at),
	top: between(from.top, to.top, at),
	right: between(from.right, to.right, at),
	bottom: between(from.bottom, to.bottom, at),
});

/** About its own middle, and no larger than it is. */
export function scaledBy(rect: Rect, scale: number): Rect {
	if (scale >= 1) return rect;
	const { x, y } = centreOf(rect);
	return rectBetween({ left: x, top: y, right: x, bottom: y }, rect, Math.max(0, scale));
}

/** Slow at both ends: `cubic-bezier(0.4, 0, 0.2, 1)`. */
export function eased(fraction: number): number {
	const x = clamp(fraction);
	if (x === 0 || x === 1) return x;
	const curve = (a: number, b: number, t: number) => 3 * a * (1 - t) ** 2 * t + 3 * b * (1 - t) * t ** 2 + t ** 3;
	let [low, high] = [0, 1];
	for (let i = 0; i < 24; i++) {
		const middle = (low + high) / 2;
		if (curve(0.4, 0.2, middle) < x) low = middle;
		else high = middle;
	}
	return curve(0, 1, (low + high) / 2);
}

/**
 * Where a step's ball is: just inside its bubble on the side nearest its control,
 * which is where the arrow is, and in the middle of a card that points at nothing.
 */
export function tipOf(bubble: Rect, hole: Rect | undefined): Point {
	if (!hole) return centreOf(bubble);
	const [wide, high] = [bubble.right - bubble.left, bubble.bottom - bubble.top];
	const inset = Math.min(wide, high) / 2;
	const { x, y } = centreOf(hole);
	return { x: clamp(x, bubble.left + inset, bubble.right - inset), y: clamp(y, bubble.top, bubble.bottom) };
}

/** How strong a mark's words are, from how far it has gone, or how far it and its ball have come. */
export const goingAlpha = (out: number, morphs: boolean): number => (morphs ? 1 - clamp(out / handover) : 1 - clamp(out));
export const comingAlpha = (arrival: number, zip: number, morphs: boolean): number =>
	!morphs ? clamp(arrival) : zip < 1 ? 0 : clamp((arrival - (1 - handover)) / handover);

/** The corners of a shape as a browser has worked them out: across and down, from the top left round. And their curve, 2 for a circle's. */
export interface Corners {
	radii: readonly [number, number, number, number];
	exponent: number;
}

/** Points along a corner's curve. A polyline this fine is a curve at the size of a control's corner. */
const steps = 12;

/** The outline of a hole, its corners no more than what there is room for. */
export function holePath({ left, top, right, bottom }: Rect, { radii, exponent }: Corners): string {
	const [wide, high] = [right - left, bottom - top];
	if (wide <= 0.5 || high <= 0.5) return '';
	const [a, b, c, d] = radii;
	const fits = Math.min(1, wide / Math.max(a + b, c + d, 1e-6), high / Math.max(a + d, b + c, 1e-6));
	// Each corner's own, with which way is into the shape, and whether it is come to along the side it is on or down it.
	const each: [number, number, number, number, number, boolean][] = [
		[left, top, 1, 1, a, false],
		[right, top, -1, 1, b, true],
		[right, bottom, -1, -1, c, false],
		[left, bottom, 1, -1, d, true],
	];
	const points = each.flatMap(([x, y, across, down, radius, along]) => {
		const size = radius * fits;
		if (size < 0.01) return [`${round(x)} ${round(y)}`];
		return Array.from({ length: steps + 1 }, (_, at) => {
			const angle = ((along ? at : steps - at) / steps) * (Math.PI / 2);
			// From the corner's inner end, out along the superellipse.
			const [cos, sin] = [Math.max(0, Math.cos(angle)) ** (2 / exponent), Math.max(0, Math.sin(angle)) ** (2 / exponent)];
			return `${round(x + across * size * (1 - sin))} ${round(y + down * size * (1 - cos))}`;
		});
	});
	return `M${points.join('L')}Z`;
}

const round = (value: number) => Math.round(value * 100) / 100;

/** `corner-shape: superellipse(k)` as the power in the curve's equation. A browser without it draws circles. */
export function exponentOf(cornerShape: string | undefined): number {
	const k = /superellipse\(\s*([\d.]+)\s*\)/.exec(cornerShape ?? '')?.[1];
	return k === undefined ? (cornerShape === 'squircle' ? 4 : 2) : 2 ** Number(k);
}
