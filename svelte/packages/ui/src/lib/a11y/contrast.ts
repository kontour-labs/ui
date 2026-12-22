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

type Channels = [red: number, green: number, blue: number, alpha: number];

/**
 * A `#hex`, `rgb()` or `rgba()` colour's channels, each from 0 to 255, and its
 * alpha from 0 to 1.
 *
 * It throws at anything else. A theme's `var(--k-colour-…)` has no value until
 * the browser gives it one, and a wrong guess at it would be worse than an error.
 */
function channels(colour: string): Channels {
	const text = colour.trim().toLowerCase();
	const hex = /^#([\da-f]{3,4}|[\da-f]{6}|[\da-f]{8})$/.exec(text)?.[1];
	if (hex) {
		const full = hex.length < 6 ? hex.replace(/./g, '$&$&') : hex;
		const at = (index: number) => parseInt(full.slice(index, index + 2), 16);
		return [at(0), at(2), at(4), full.length === 8 ? at(6) / 255 : 1];
	}
	const parts = /^rgba?\(([^()]*)\)$/.exec(text)?.[1]?.split(/[\s,/]+/).filter(Boolean);
	if (parts?.length === 3 || parts?.length === 4) {
		const amount = (part: string, whole: number) => (part.endsWith('%') ? (parseFloat(part) / 100) * whole : Number(part));
		const [red, green, blue] = parts.map((part) => Math.min(255, Math.max(0, amount(part, 255)))) as [number, number, number];
		const alpha = parts[3] === undefined ? 1 : Math.min(1, Math.max(0, amount(parts[3], 1)));
		if (![red, green, blue, alpha].some(Number.isNaN)) return [red, green, blue, alpha];
	}
	throw new Error(`Contrast can be measured between #hex and rgb() colours, and "${colour}" is neither.`);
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

/** Whether `foreground` on `background` clears `threshold`: body text's, unless another is given. */
export function meetsContrast(foreground: string, background: string, threshold: number = ContrastThreshold.BodyText): boolean {
	return contrastRatio(foreground, background) >= threshold;
}

/**
 * Whichever of `light` and `dark` reads better on `background`.
 *
 * For a colour the design system does not control, such as a route's straight
 * out of a timetable or an accent somebody picked, where the label has to stay
 * legible whatever arrives.
 */
export function contentColourFor(background: string, light = '#ffffff', dark = '#121212'): string {
	return contrastRatio(light, background) >= contrastRatio(dark, background) ? light : dark;
}
