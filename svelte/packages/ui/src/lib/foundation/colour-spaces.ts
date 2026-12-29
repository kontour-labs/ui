/**
 * A colour as hue, saturation and value: the three a colour picker is built on.
 *
 * Its square is saturation against value at one hue, and dragging in it has to
 * leave the hue alone. So a picker keeps one of these and makes a colour from it,
 * rather than reading the hue back out of the colour: white, black and grey have
 * no hue left in them, and a slider that asked would jump to red.
 */
export interface Hsv {
	/** In degrees. 360 is 0 again. */
	hue: number;
	/** From 0, grey, to 1, the whole hue. */
	saturation: number;
	/** From 0, black, to 1, as bright as the hue goes. */
	value: number;
}

/**
 * A colour as hue, saturation and lightness, which is how CSS's `hsl()` has it.
 * Not `Hsv` by another name: here the whole hue is at a lightness of 0.5, and 1
 * is white.
 */
export interface Hsl {
	/** In degrees. 360 is 0 again. */
	hue: number;
	/** From 0 to 1. */
	saturation: number;
	/** From 0, black, through the hue at 0.5, to 1, white. */
	lightness: number;
}

/** Each from 0 to 255, and the alpha from 0 to 1. */
export type Channels = [red: number, green: number, blue: number, alpha: number];

/**
 * What a `#hex`, `rgb()` or `rgba()` colour is made of, or `undefined` for
 * anything else: a theme's `var(--k-colour-…)` has no value until the browser
 * gives it one.
 */
export function readChannels(colour: string): Channels | undefined {
	const text = colour.trim().toLowerCase();
	const hex = /^#([\da-f]{3,4}|[\da-f]{6}|[\da-f]{8})$/.exec(text)?.[1];
	if (hex) {
		const full = hex.length < 6 ? hex.replace(/./g, '$&$&') : hex;
		const at = (index: number) => parseInt(full.slice(index, index + 2), 16);
		return [at(0), at(2), at(4), full.length === 8 ? at(6) / 255 : 1];
	}
	const parts = /^rgba?\(([^()]*)\)$/.exec(text)?.[1]?.split(/[\s,/]+/).filter(Boolean);
	if (parts?.length !== 3 && parts?.length !== 4) return undefined;
	const amount = (part: string, whole: number) => (part.endsWith('%') ? (parseFloat(part) / 100) * whole : Number(part));
	const [red, green, blue] = parts.map((part) => clamp(amount(part, 255), 255)) as [number, number, number];
	const alpha = parts[3] === undefined ? 1 : clamp(amount(parts[3], 1));
	return [red, green, blue, alpha].some(Number.isNaN) ? undefined : [red, green, blue, alpha];
}

const clamp = (value: number, most = 1) => Math.min(most, Math.max(0, value));

/** From 0 to 1 each. */
function parts(colour: string): Channels {
	const channels = readChannels(colour);
	if (!channels) throw new Error(`Only a #hex or an rgb() colour can be taken apart, and "${colour}" is neither.`);
	return [channels[0] / 255, channels[1] / 255, channels[2] / 255, channels[3]];
}

/**
 * A colour's hue, saturation and value. A grey's hue is 0, having none. `colour` is `#hex` or `rgb()`.
 *
 * @param colour The colour to take apart. How opaque it is makes no difference.
 */
export function toHsv(colour: string): Hsv {
	const [red, green, blue] = parts(colour);
	const top = Math.max(red, green, blue);
	const chroma = top - Math.min(red, green, blue);
	return { hue: hueOf(red, green, blue, top, chroma), saturation: top && chroma / top, value: top };
}

/**
 * A colour's hue, saturation and lightness. A grey's hue is 0, having none. `colour` is `#hex` or `rgb()`.
 *
 * @param colour The colour to take apart. How opaque it is makes no difference.
 */
export function toHsl(colour: string): Hsl {
	const [red, green, blue] = parts(colour);
	const top = Math.max(red, green, blue);
	const bottom = Math.min(red, green, blue);
	const chroma = top - bottom;
	const lightness = (top + bottom) / 2;
	const room = 1 - Math.abs(2 * lightness - 1);
	return { hue: hueOf(red, green, blue, top, chroma), saturation: room && clamp(chroma / room), lightness };
}

/**
 * The colour, as `#RRGGBB`, or `#RRGGBBAA` where `alpha` is less than 1.
 *
 * @param hsv The hue, saturation and value to turn into a colour.
 * @param alpha How opaque it is, from 0 to 1.
 */
export function hsvToColour(hsv: Hsv, alpha = 1): string {
	const value = clamp(hsv.value);
	const chroma = value * clamp(hsv.saturation);
	return colourOf(hsv.hue, chroma, value - chroma, alpha);
}

/**
 * The colour, as `#RRGGBB`, or `#RRGGBBAA` where `alpha` is less than 1.
 *
 * @param hsl The hue, saturation and lightness to turn into a colour.
 * @param alpha How opaque it is, from 0 to 1.
 */
export function hslToColour(hsl: Hsl, alpha = 1): string {
	const lightness = clamp(hsl.lightness);
	const chroma = (1 - Math.abs(2 * lightness - 1)) * clamp(hsl.saturation);
	return colourOf(hsl.hue, chroma, lightness - chroma / 2, alpha);
}

/**
 * A colour as `#RRGGBB`, or `#RRGGBBAA` with its alpha. `colour` is `#hex` or `rgb()`.
 *
 * @param colour The colour to write out.
 * @param includeAlpha Whether to write how opaque it is as well, as two more digits at the end.
 */
export function toHex(colour: string, includeAlpha = false): string {
	const all = parts(colour);
	return `#${(includeAlpha ? all : all.slice(0, 3)).map(byte).join('')}`;
}

/**
 * The colour somebody has typed, written out in full, or `undefined` if it isn't
 * one: `#RGB`, `#RGBA`, `#RRGGBB` or `#RRGGBBAA`, in either case, with or without
 * the hash.
 *
 * `undefined` rather than an error, because `#33` in a field is a colour that
 * isn't finished.
 *
 * @param text What was typed.
 */
export function colourFromHex(text: string): string | undefined {
	const hex = `#${text.trim().replace(/^#/, '')}`;
	const channels = readChannels(hex);
	return channels && toHex(hex, hex.length === 5 || hex.length === 9);
}

const byte = (channel: number) =>
	Math.round(clamp(channel) * 255)
		.toString(16)
		.toUpperCase()
		.padStart(2, '0');

/** Which sixth of the wheel it is in is which channel is most, and how far along is the other two. */
function hueOf(red: number, green: number, blue: number, top: number, chroma: number): number {
	if (chroma <= 0) return 0;
	const sixth = top === red ? (green - blue) / chroma : top === green ? 2 + (blue - red) / chroma : 4 + (red - green) / chroma;
	// Just anticlockwise of red is 359, and not -1.
	return ((sixth + 6) % 6) * 60;
}

/** A hue at a chroma, with every channel lifted by `floor`: HSV and HSL differ only in what they make those. */
function colourOf(hue: number, chroma: number, floor: number, alpha: number): string {
	const sixth = (((hue % 360) + 360) % 360) / 60;
	const second = chroma * (1 - Math.abs((sixth % 2) - 1));
	const around = [
		[chroma, second, 0],
		[second, chroma, 0],
		[0, chroma, second],
		[0, second, chroma],
		[second, 0, chroma],
		[chroma, 0, second],
	][Math.floor(sixth)]!;
	return `#${around.map((channel) => byte(channel + floor)).join('')}${alpha < 1 ? byte(alpha) : ''}`;
}
