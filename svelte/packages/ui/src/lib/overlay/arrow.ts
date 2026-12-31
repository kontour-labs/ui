import { isVertical, type AnchoredPlacement, type Point, type Rect, type Size } from './anchoring.ts';

/** The pointer between a panel and its anchor. */
export interface Arrow {
	/** Of its base, where it meets the panel. */
	width: number;
	/** From the panel's edge to its tip. */
	height: number;
	/** How far the base is buried in the panel, so that no seam shows between the two while they scale. */
	overlap: number;
	/** How far its middle is kept from the panel's ends. `arrowInset` works it out. */
	inset: number;
}

/** How far a flank goes across for each pixel it goes down. */
const slopeOf = ({ width, height, overlap }: Pick<Arrow, 'width' | 'height' | 'overlap'>) => width / 2 / (height + overlap);

/** The radius a panel's corner is drawn at, which is no more than half its shorter side. */
const drawnRadius = (radius: number, content: Size) => Math.min(radius, Math.min(content.width, content.height) / 2);

/**
 * How far an arrow's middle is kept from the ends of a panel: as near as its outer
 * flank still comes in on the curve of the corner, and a hair more. Any nearer, and
 * the side has curved away faster than the flank goes in, and the arrow floats off it.
 * `radius` is the largest of the panel's corners, or `undefined` for none to speak of.
 *
 * Until 0.6.5 it was kept past the whole of the curve, so it missed a small button by
 * the edge of the window: 49px in, for one whose middle was at 22.
 */
export function arrowInset(radius: number | undefined, content: Size, arrow: Pick<Arrow, 'width' | 'height' | 'overlap'>): number {
	if (radius === undefined) return arrow.width;
	const slope = slopeOf(arrow);
	const touching = drawnRadius(radius, content) * (1 + slope - Math.hypot(1, slope)) + slope * arrow.height;
	return Math.max(arrow.width, touching + arrow.overlap);
}

/**
 * How far into a panel its arrow's flanks are carried, to be inside the corner's curve
 * wherever `arrowInset` lets them meet it: as deep as the curve is where it has the flanks' slope.
 */
export function arrowDepth(radius: number | undefined, content: Size, arrow: Pick<Arrow, 'width' | 'height' | 'overlap'>): number {
	if (radius === undefined) return arrow.overlap;
	const slope = slopeOf(arrow);
	return Math.max(arrow.overlap, drawnRadius(radius, content) * (1 - slope / Math.hypot(1, slope)));
}

/**
 * The arrow's three corners, the tip first, in the coordinates the placement is in.
 * `bury` carries the flanks further into the panel at the same slope.
 */
export function arrowTriangle(placement: AnchoredPlacement, content: Size, anchor: Rect, arrow: Arrow, bury = arrow.overlap): Point[] {
	const { tip, middle, half, inward, point } = arrowGeometry(placement, content, anchor, arrow, bury);
	const base = tip + inward * (arrow.height + bury);
	return [point(middle, tip), point(middle + half, base), point(middle - half, base)];
}

/** The line round an arrow: from where one flank meets the panel's edge, by the tip, to where the other does. */
export function arrowFlanks(placement: AnchoredPlacement, content: Size, anchor: Rect, arrow: Arrow, radius = 0): Point[] {
	const { tip, middle, half, inward, point, start, length } = arrowGeometry(placement, content, anchor, arrow, arrow.overlap);
	const slope = slopeOf(arrow);
	const corner = drawnRadius(radius, content);
	const end = (way: 1 | -1) => {
		// Along the side, from the end of the panel this flank is nearer to.
		const from = way < 0 ? middle - start : start + length - middle;
		const past = corner - (from - slope * arrow.height);
		const square = 1 + slope * slope;
		const along = corner - slope * past;
		const depth = past <= 0 ? 0 : (along - Math.sqrt(Math.max(0, along * along - square * past * past))) / square;
		return point(middle + way * (half + slope * depth), tip + inward * (arrow.height + arrow.overlap + depth));
	};
	return [end(-1), point(middle, tip), end(1)];
}

function arrowGeometry(placement: AnchoredPlacement, content: Size, anchor: Rect, arrow: Arrow, bury: number) {
	const { side } = placement;
	const vertical = isVertical(side);
	const start = vertical ? placement.x : placement.y;
	const length = vertical ? content.width : content.height;
	const target = vertical ? (anchor.left + anchor.right) / 2 : (anchor.top + anchor.bottom) / 2;
	const least = start + arrow.inset;
	const most = start + length - arrow.inset;
	// Below and to the right, the anchor is before the panel, and into the panel is onwards.
	const inward = side === 'below' || side === 'right' ? 1 : -1;
	const edge = (vertical ? placement.y : placement.x) + (inward > 0 ? 0 : vertical ? content.height : content.width);
	return {
		start,
		length,
		inward,
		tip: edge - inward * arrow.height,
		middle: most < least ? (least + most) / 2 : Math.min(most, Math.max(least, target)),
		half: ((arrow.width / 2) * (arrow.height + bury)) / (arrow.height + arrow.overlap),
		point: (across: number, along: number): Point => (vertical ? { x: across, y: along } : { x: along, y: across }),
	};
}
