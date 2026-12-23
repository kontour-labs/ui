import { clamp } from '../../interaction/clamp.ts';

export interface ScrollbarView {
	/** The scroller's own length, what is in it, and how far it has been scrolled, which past an end is under 0 or over what there is. */
	viewport: number;
	content: number;
	offset: number;
	/** How long the track is. */
	track: number;
	shortest: number;
	/** How much of the scroller's far end is out of sight, below the foot of the window its sheet runs past. */
	hidden?: number;
}

export interface ScrollbarThumb {
	length: number;
	/** How far along the track it starts. */
	at: number;
	/** How far the content goes for each pixel that the thumb does. */
	ratio: number;
}

/** The most of itself a thumb gives up to a pull past the end. */
const mostGiven = 0.5;

/**
 * Where the thumb is, or `undefined` where there is nothing to scroll.
 *
 * With some of the scroller out of sight it is as long a share of what shows, and it
 * stops short of the foot of the track: the last rows are behind the window's edge,
 * and a thumb at the end would say that there was nothing more. Pulled past an end,
 * it stays there and gives up as much of its length as the content has moved.
 */
export function scrollbarThumb({ viewport, content, offset, track, shortest, hidden = 0 }: ScrollbarView): ScrollbarThumb | undefined {
	const most = content - viewport;
	// Half a pixel over is a rounding, and not something to scroll to.
	if (most <= 1 || track <= 0 || viewport <= 0) return undefined;
	const whole = Math.min(track, Math.max(shortest, (track * (viewport - hidden)) / content));
	const ratio = track > whole ? (most + hidden) / (track - whole) : 0;
	const [before, after] = [Math.max(0, -offset), Math.max(0, offset - most)];
	const length = whole * (1 - Math.min(mostGiven, (before + after) / viewport));
	const at = ratio ? clamp(offset, 0, most) / ratio : 0;
	return { length, at: after ? at + whole - length : at, ratio };
}
