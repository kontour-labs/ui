import { clamp } from '../../interaction/clamp.ts';

/** A strip's own sizes, in pixels. Compose has them as `ThumbnailStripDefaults`. */
export const stripSizes = {
	/** How tall it is, and so each thumbnail: a finger's room. */
	height: 48,
	/** How wide each thumbnail beside the current one is. */
	narrow: 28,
	/** How wide the current one grows. */
	wide: 64,
	/** The most it grows for a wide picture: about a 7:3 panorama. */
	widest: 112,
	gap: 2,
};

/** How wide a page's thumbnail is with the strip at `position`: `wide` in the middle, down to `narrow` a page away. */
export const thumbWidth = (page: number, position: number, narrow: number, wide: number): number =>
	narrow + (wide - narrow) * clamp(1 - Math.abs(page - position));

/** How wide a picture's thumbnail grows in the middle: its own shape at the strip's height, within reason. */
export const currentWidth = (ratio: number | null | undefined, { height, narrow, wide, widest } = stripSizes): number =>
	!ratio || !(ratio > 0) || !Number.isFinite(ratio) ? wide : clamp(ratio * height, narrow, widest);

/**
 * Where each of `count` thumbnails from `first` starts, in reading order, from the
 * middle of the strip. The one it is at is there, the rest are a gap apart either
 * side, and the one that is growing stays centred.
 *
 * `design/fixtures/carousel.json` holds it to Compose's.
 */
export function thumbStarts(first: number, count: number, position: number, wideOf: (page: number) => number, { narrow, gap } = stripSizes): number[] {
	const width = (page: number) => thumbWidth(page, position, narrow, wideOf(page));
	// The one it is at or just past, and how far toward the next.
	const anchor = Math.floor(position);
	const along = position - anchor;
	const start = -width(anchor) / 2 - along * (width(anchor) / 2 + gap + width(anchor + 1) / 2);
	const starts: number[] = [];
	for (let page = anchor, at = start; page >= first; at -= width(--page) + gap) starts[page - first] = at;
	for (let page = anchor, at = start; page < first + count; at += width(page++) + gap) starts[page - first] = at;
	return starts.slice(0, count);
}
