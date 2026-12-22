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

/** How far either side of its middle an arrow may reach, in halves of its width. Meeting a one-letter bubble takes 1.15. */
const band = 1.3;

/**
 * How far an arrow's middle is kept from the ends of a panel: past the whole curve
 * of its corner, and half the arrow again. `radius` is the largest of the panel's
 * corners, or `undefined` for a panel with none to speak of. A squircle's
 * `smoothing` carries its curve further along the side than a circle's.
 */
export function arrowInset(radius: number | undefined, content: Size, width: number, smoothing = 0): number {
	if (radius === undefined) return width;
	const reach = Math.min(radius, Math.min(content.width, content.height) / 2) * (1 + smoothing);
	return Math.max(width, reach + width / 2);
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

/**
 * The arrow to draw behind a panel of its own colour. Its flanks run on inside, as
 * far again as it is high, so it meets a curved side on the curve and not on the
 * box round it. Cut to a band, or one near a corner would show past the corner.
 */
export function arrowBehindPanel(placement: AnchoredPlacement, content: Size, anchor: Rect, arrow: Arrow): Point[] {
	const { tip, middle, half, inward, point } = arrowGeometry(placement, content, anchor, arrow, arrow.height);
	const reach = (arrow.width / 2) * band;
	if (half <= reach) return arrowTriangle(placement, content, anchor, arrow, arrow.height);
	const base = tip + inward * arrow.height * 2;
	const cut = tip + (inward * arrow.height * 2 * reach) / half;
	return [
		point(middle, tip),
		point(middle + reach, cut),
		point(middle + reach, base),
		point(middle - reach, base),
		point(middle - reach, cut),
	];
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
		inward,
		tip: edge - inward * arrow.height,
		middle: most < least ? (least + most) / 2 : Math.min(most, Math.max(least, target)),
		half: ((arrow.width / 2) * (arrow.height + bury)) / (arrow.height + arrow.overlap),
		point: (across: number, along: number): Point => (vertical ? { x: across, y: along } : { x: along, y: across }),
	};
}
