import { clamp } from '../../interaction/clamp.ts';
import type { ValueRange } from '../selection/value-range.ts';
import type { ColourStop } from './scale-colours.ts';
import './gauge.css';

/** What points at the value on a `Gauge` or a `Meter`, beside its fill. */
export type GaugeIndicator = 'none' | 'needle' | 'thumb' | 'needleAndThumb';

/** Which side of the scale its ticks are on: `inside` is towards what is written. */
export type GaugeTickPlacement = 'inside' | 'outside';

export type LineCap = 'round' | 'butt' | 'square';

// The rest is shared by Gauge and Meter, and is not the library's API.

export const tickGap = 4;
export const majorTick = 6;
export const minorTick = 3;
/** A thumb's radius, as a share of the scale's thickness: enough to stand out of it on both sides. */
export const thumbShare = 0.85;

export const hasNeedle = (indicator: GaugeIndicator): boolean => indicator === 'needle' || indicator === 'needleAndThumb';
export const hasThumb = (indicator: GaugeIndicator): boolean => indicator === 'thumb' || indicator === 'needleAndThumb';

/** Refuses a range whose ends are the wrong way round, as Compose does. */
export function checkRange(name: string, [least, most]: ValueRange): void {
	if (!(least <= most)) throw new Error(`${name} was given an inverted valueRange (${least} to ${most}).`);
}

/** How far along the range a value is. Not kept inside it, for what overshoots on its way. */
export const fractionOf = (value: number, [least, most]: ValueRange): number => (most > least ? (value - least) / (most - least) : 0);

export interface Tick {
	at: number;
	major: boolean;
}

/** Where the ticks go. Fewer than two major ones is none, because one marks nothing. */
export function ticksOf(majors: number, minors: number): Tick[] {
	if (majors < 2) return [];
	const between = Math.max(0, minors) + 1;
	const divisions = (majors - 1) * between;
	return Array.from({ length: divisions + 1 }, (_, index) => ({ at: index / divisions, major: index % between === 0 }));
}

/** What each major tick says. */
export function labelsOf(majors: number, [least, most]: ValueRange, label: ((value: number) => string) | undefined): string[] {
	if (majors < 2 || !label) return [];
	return Array.from({ length: majors }, (_, index) => label(least + ((most - least) * index) / (majors - 1)));
}

/** The colour a scale has at one place on it. */
export function colourAlong(stops: readonly ColourStop[], fraction: number): string {
	let index = 0;
	stops.forEach(([at], i) => {
		if (at <= fraction) index = i;
	});
	const [at, colour] = stops[index]!;
	const [next, nextColour] = stops[index + 1] ?? [at, colour];
	const share = next > at ? clamp((fraction - at) / (next - at)) : 0;
	return share === 0 || nextColour === colour ? colour : `color-mix(in srgb, ${nextColour} ${Math.round(share * 1000) / 10}%, ${colour})`;
}

export interface LabelSize {
	width: number;
	height: number;
}

/**
 * About how big a tick's words are, in the theme's own face at its own size.
 * The room for them has to be kept in the server's HTML, where nothing can be
 * measured. `measured` puts it right.
 */
export const labelSize = (words: string): LabelSize => ({
	width: [...words].reduce((sum, it) => sum + (/[.,:;'’ iIl|]/.test(it) ? 3 : /[%mwMW]/.test(it) ? 9 : 6.6), 0),
	height: 14,
});
