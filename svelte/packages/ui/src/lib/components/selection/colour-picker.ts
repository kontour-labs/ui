import { clamp } from '../../interaction/clamp.ts';
import { hslToColour, hsvToColour, readChannels, toHex, toHsl, toHsv, type Hsv } from '../../foundation/colour-spaces.ts';
import type { ColourChannel, ColourFormat } from '../../theme/generated/strings.ts';

/** `spectrum` is a square to drag in, and `palette` a grid of its colours to choose from. */
export type ColourPickerMode = 'spectrum' | 'palette';

export const colourPickerModes: readonly ColourPickerMode[] = ['spectrum', 'palette'];
export const colourFormats: readonly ColourFormat[] = ['hex', 'rgb', 'hsv', 'hsl'];

export const defaultSwatches: readonly string[] = ['#E53935', '#F4511E', '#FFB300', '#43A047', '#00897B', '#1E88E5', '#3949AB', '#8E24AA'];

export const paletteColumns = 8;
export const paletteRows = 5;

/** Two colours that would be drawn the same, however each is written. */
export const sameColour = (a: string, b: string): boolean => toHex(a, true) === toHex(b, true);

/** One step of a channel, and a little: nearer to none than this, there is no hue to read. */
const channelStep = 1 / 255 + 1e-5;

/** A colour that was chosen whole. A grey has no hue, so it leaves the one that was there. */
export function pickedHsv(colour: string, hue: number): Hsv {
	const next = toHsv(colour);
	return next.saturation <= channelStep || next.value <= channelStep ? { ...next, hue } : next;
}

/** The colour of a cell of the palette, and the cell a colour is nearest to. */
export const cellColour = (hue: number, column: number, row: number): Hsv => ({
	hue,
	saturation: (column + 1) / paletteColumns,
	value: 1 - row / paletteRows,
});
export const cellOf = ({ saturation, value }: Hsv): [column: number, row: number] => [
	clamp(Math.round(clamp(saturation) * paletteColumns - 1), 0, paletteColumns - 1),
	clamp(Math.round((1 - clamp(value)) * paletteRows), 0, paletteRows - 1),
];

/** One of the fields a colour is written in: a whole number, and the colour with another in its place. */
export interface ChannelField {
	channel: ColourChannel;
	value: number;
	most: number;
	with: (value: number) => string;
}

export function channelFields(colour: string, format: Exclude<ColourFormat, 'hex'>, withAlpha: boolean): ChannelField[] {
	const all = readChannels(colour)!;
	const alpha = all[3];
	const share = (part: number) => Math.round(part * 100);
	const field = (channel: ColourChannel, value: number, most: number, change: (value: number) => string): ChannelField => ({ channel, value, most, with: change });
	const alphaField = field('alpha', share(alpha), 100, (to) => written([all[0], all[1], all[2], to / 100]));
	const fields = () => {
		if (format === 'rgb') {
			return (['red', 'green', 'blue'] as const).map((channel, i) => field(channel, Math.round(all[i]!), 255, (to) => written(all.with(i, to))));
		}
		if (format === 'hsv') {
			const hsv = toHsv(colour);
			return [
				field('hue', Math.round(hsv.hue), 360, (hue) => hsvToColour({ ...hsv, hue }, alpha)),
				field('saturation', share(hsv.saturation), 100, (to) => hsvToColour({ ...hsv, saturation: to / 100 }, alpha)),
				field('value', share(hsv.value), 100, (to) => hsvToColour({ ...hsv, value: to / 100 }, alpha)),
			];
		}
		const hsl = toHsl(colour);
		return [
			field('hue', Math.round(hsl.hue), 360, (hue) => hslToColour({ ...hsl, hue }, alpha)),
			field('saturation', share(hsl.saturation), 100, (to) => hslToColour({ ...hsl, saturation: to / 100 }, alpha)),
			field('lightness', share(hsl.lightness), 100, (to) => hslToColour({ ...hsl, lightness: to / 100 }, alpha)),
		];
	};
	return withAlpha ? [...fields(), alphaField] : fields();
}

const written = ([red, green, blue, alpha]: number[]) => {
	const colour = `rgb(${red} ${green} ${blue} / ${alpha})`;
	return toHex(colour, alpha! < 1);
};

/** The number that has been typed, or `undefined` while it isn't one this channel has. */
export function readChannel(text: string, most: number): number | undefined {
	const typed = text.trim();
	return /^\+?\d+$/.test(typed) && Number(typed) <= most ? Number(typed) : undefined;
}

