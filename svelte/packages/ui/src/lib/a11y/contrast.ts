import { readChannels, type Channels } from '../foundation/colour-spaces.ts';

/**
 * The contrast the design system holds itself to, from WCAG 2.1's success
 * criteria 1.4.3 (Contrast Minimum), 1.4.6 (Enhanced) and 1.4.11 (Non-text).
 */
export const ContrastThreshold = {
	/** AA body text, and any text below 18pt, or 14pt bold. */
	BodyText: 4.5,
	/** AA large text: 18pt and up, or 14pt bold and up. */
	LargeText: 3,
	/** AA non-text: the boundary of a control, a focus ring, an icon. */
	NonText: 3,
	/** AAA body text, which the high contrast tier aims for. */
	BodyTextEnhanced: 7,
	/** AAA large text. */
	LargeTextEnhanced: 4.5,
} as const;

/**
 * It throws at what it can't read, because a wrong guess at what a theme's
 * variable will be is worse than an error.
 */
function channels(colour: string): Channels {
	const read = readChannels(colour);
	if (!read) throw new Error(`Contrast can be measured between #hex and rgb() colours, and "${colour}" is neither.`);
	return read;
}

function luminance([red, green, blue]: Channels): number {
	const linear = (channel: number) => {
		const c = channel / 255;
		return c <= 0.04045 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4;
	};
	return 0.2126 * linear(red) + 0.7152 * linear(green) + 0.0722 * linear(blue);
}

/**
 * The WCAG contrast ratio between two colours, from 1, identical, to 21, black
 * on white. Colours are `#hex` or `rgb()`.
 *
 * A translucent `foreground` is blended over `background` first, because the
 * blend is what the eye sees. `background` is taken to be opaque: if it is not,
 * blend it over its own ground before calling.
 *
 * @param foreground The colour drawn on top: the text or the glyph.
 * @param background The colour behind it, which has to be opaque.
 */
export function contrastRatio(foreground: string, background: string): number {
	const ground = channels(background);
	const [red, green, blue, alpha] = channels(foreground);
	// To whole channels, as a screen has them.
	const over = (top: number, under: number) => Math.round(top * alpha + under * (1 - alpha));
	const a = luminance([over(red, ground[0]), over(green, ground[1]), over(blue, ground[2]), 1]);
	const b = luminance(ground);
	return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
}

/**
 * Whether `foreground` on `background` clears `threshold`: body text's, unless another is given.
 *
 * @param foreground The colour drawn on top: the text or the glyph.
 * @param background The opaque colour behind it.
 * @param threshold The ratio to reach: one of `ContrastThreshold`'s, usually.
 */
export function meetsContrast(foreground: string, background: string, threshold: number = ContrastThreshold.BodyText): boolean {
	return contrastRatio(foreground, background) >= threshold;
}

/**
 * Whichever of `light` and `dark` reads better on `background`.
 *
 * For a colour the design system does not control, such as a route's straight
 * out of a timetable or an accent somebody picked, where the label has to stay
 * legible whatever arrives.
 *
 * @param background The colour the words or the glyph will sit on.
 * @param light The one of the pair to use on a dark ground, and where the two read equally well.
 * @param dark The one of the pair to use on a light ground.
 */
export function contentColourFor(background: string, light = '#ffffff', dark = '#121212'): string {
	return contrastRatio(light, background) >= contrastRatio(dark, background) ? light : dark;
}
