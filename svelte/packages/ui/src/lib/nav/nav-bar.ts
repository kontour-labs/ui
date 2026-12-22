import type { Length, Shape } from '../theme/css.ts';

/**
 * How a bar sits on the page: `floating`, a capsule clear of every edge, or
 * `docked`, a strip along the foot of the window.
 */
export type NavBarStyle = 'floating' | 'docked';

/** How wide a destination is: all the same, up to 168px, or each as wide as what is in it. */
export type NavBarItemWidth = 'natural' | 'equal';

/**
 * What the marker behind the current destination is:
 *
 * - `'destination'`: all of the destination, in the bar's own shape.
 *   `{ around: 'destination', shape, inset }` has another shape, or is drawn in.
 * - `'glyph'`: a circle round the glyph alone, with the name under it on the bar.
 *   `{ around: 'glyph', width, height, shape }` is one of another size, in pixels.
 */
export type NavBarMarker =
	| 'destination'
	| 'glyph'
	| { around: 'destination'; shape?: Shape; inset?: number }
	| { around: 'glyph'; width?: number; height?: number; shape?: Shape };

/**
 * How the destinations share out a bar's width when they don't fill it: one of
 * CSS's words for it, or a set space between each and the next.
 */
export type NavBarArrangement = 'start' | 'centre' | 'end' | 'spaceBetween' | 'spaceAround' | 'spaceEvenly' | { gap: Length; align?: 'start' | 'centre' | 'end' };

const justified = {
	start: 'flex-start',
	centre: 'center',
	end: 'flex-end',
	spaceBetween: 'space-between',
	spaceAround: 'space-around',
	spaceEvenly: 'space-evenly',
} as const;

/** The same in CSS. */
export function arranged(arrangement: NavBarArrangement): { justify: string; gap: Length } {
	if (typeof arrangement === 'string') return { justify: justified[arrangement], gap: 0 };
	return { justify: justified[arrangement.align ?? 'centre'], gap: arrangement.gap };
}

/** Each part of a marker, whichever way it was written. */
export function markerParts(marker: NavBarMarker): { covers: boolean; shape?: Shape; inset: number; width?: number; height?: number } {
	if (typeof marker === 'string') return { covers: marker === 'destination', inset: 0 };
	if (marker.around === 'destination') return { covers: true, shape: marker.shape, inset: marker.inset ?? 0 };
	return { covers: false, shape: marker.shape, inset: 0, width: marker.width, height: marker.height };
}
