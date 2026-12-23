import { clamp } from '../interaction/clamp.ts';

export interface Point {
	x: number;
	y: number;
}

/** What two or more fingers did between one report and the next. */
export interface TransformChange {
	zoom: number;
	/** In degrees, clockwise. */
	turn: number;
	pan: Point;
	/** The fingers' middle. */
	middle: Point;
	/** How far they are from it, as a mean: what makes a distance of a turn or a scale. */
	span: number;
}

const middleOf = (points: Point[]): Point => ({
	x: points.reduce((sum, it) => sum + it.x, 0) / points.length,
	y: points.reduce((sum, it) => sum + it.y, 0) / points.length,
});

/** From where the same fingers were to where they are, as Compose's `calculateZoom`, `calculateRotation` and `calculatePan` have it. */
export function transformChange(before: Point[], after: Point[]): TransformChange {
	const [from, to] = [middleOf(before), middleOf(after)];
	let [was, span, turned, weight] = [0, 0, 0, 0];
	before.forEach((point, i) => {
		const old = { x: point.x - from.x, y: point.y - from.y };
		const now = { x: after[i]!.x - to.x, y: after[i]!.y - to.y };
		const [far, near] = [Math.hypot(old.x, old.y), Math.hypot(now.x, now.y)];
		was += far / before.length;
		span += near / before.length;
		let angle = Math.atan2(now.y, now.x) - Math.atan2(old.y, old.x);
		// The short way round.
		if (angle > Math.PI) angle -= 2 * Math.PI;
		if (angle < -Math.PI) angle += 2 * Math.PI;
		// A finger by the middle swings a long way for a little, so it counts for less.
		const counts = (far + near) / 2;
		turned += angle * counts;
		weight += counts;
	});
	return {
		zoom: was > 0 && span > 0 ? span / was : 1,
		turn: weight > 0 ? ((turned / weight) * 180) / Math.PI : 0,
		pan: { x: to.x - from.x, y: to.y - from.y },
		middle: to,
		span,
	};
}

/** What a pixel of a trackpad's pinch scales by, as browsers and maps have it. */
const pixelZoom = 0.01;
/** The most one event does, which is a notch of a mouse's wheel: about a fifth. */
const notchZoom = 0.2;

/** What a scroll with Ctrl held scales by, down being out. `mode` is the event's `deltaMode`. */
export const wheelZoom = (delta: number, mode = 0): number =>
	Math.exp(-clamp(delta * (mode === 0 ? pixelZoom : mode === 1 ? notchZoom / 3 : notchZoom), -notchZoom, notchZoom));
