import type { Colour } from '../../theme/css.ts';
import { colourValue } from '../../theme/css.ts';
import { clamp } from '../../interaction/clamp.ts';

/** One stretch of a scale in a colour of its own. */
export interface ColourBand {
	/** Where it begins, in the scale's own units. */
	from: number;
	/** Where it ends: at the next band, or the end of the scale, unless it is given. */
	until?: number;
	/** What the scale is painted with there. */
	colour: Colour;
}

/**
 * What the filled part of a scale is painted with:
 *
 * - a colour: the whole of it;
 * - a list of them: a gradient along the scale, whatever part of it is filled;
 * - `{ bands }`: each stretch in a colour of its own, meeting in a line, or with
 *   `smoothing` above 0 in a blend that takes up to so much of the shorter one.
 */
export type ScaleColours = Colour | readonly Colour[] | { bands: readonly ColourBand[]; smoothing?: number };

/** A colour, and how far along the scale it is. */
export type ColourStop = readonly [at: number, colour: string];

/** What isn't in any band is in the theme's `primary`. */
export function colourStops(colours: ScaleColours, [low, high]: readonly [number, number]): ColourStop[] {
	const css = (colour: Colour) => colourValue(colour)!;
	if (typeof colours === 'string') return [[0, css(colours)]];
	if (!('bands' in colours)) {
		if (!colours.length) throw new Error('A gradient needs at least one colour.');
		return colours.map((colour, i) => [colours.length === 1 ? 0 : i / (colours.length - 1), css(colour)] as const);
	}
	const along = (value: number) => (high > low ? clamp((value - low) / (high - low)) : 0);
	const sorted = [...colours.bands].sort((a, b) => a.from - b.from);
	const runs: [from: number, to: number, colour: string][] = [];
	let reached = 0;
	sorted.forEach((band, i) => {
		const start = along(band.from);
		const stop = Math.min(band.until ?? Infinity, sorted[i + 1]?.from ?? Infinity);
		const end = stop === Infinity ? 1 : along(stop);
		if (end <= start) return;
		if (start > reached) runs.push([reached, start, css('primary')]);
		runs.push([start, end, css(band.colour)]);
		reached = end;
	});
	if (reached < 1) runs.push([reached, 1, css('primary')]);
	const share = clamp(colours.smoothing ?? 0);
	const stops: ColourStop[] = [[0, runs[0]![2]]];
	runs.slice(1).forEach(([edge, to, next], i) => {
		const [from, , colour] = runs[i]!;
		const half = (share * Math.min(edge - from, to - edge)) / 2;
		stops.push([edge - half, colour], [edge + half, next]);
	});
	return [...stops, [1, runs.at(-1)![2]]];
}

export interface ColourPiece {
	from: number;
	to: number;
	colour: string;
}

/**
 * The scale up to `at`, in pieces each of one colour. A blend is cut into pieces
 * no longer than `finest`: a stroke can't be painted with a gradient that goes
 * round, and CSS can work out what is between two colours it alone knows.
 */
export function colourPieces(stops: readonly ColourStop[], at: number, finest: number): ColourPiece[] {
	const pieces: ColourPiece[] = [];
	const add = (from: number, to: number, colour: string) => {
		const last = pieces.at(-1);
		if (last?.colour === colour) last.to = to;
		else if (to > from) pieces.push({ from, to, colour });
	};
	const all: ColourStop[] = [[0, stops[0]![1]], ...stops, [1, stops.at(-1)![1]]];
	for (let i = 1; i < all.length; i++) {
		const [[from, colour], [to, next]] = [all[i - 1]!, all[i]!];
		if (from >= at || to <= from) continue;
		const count = colour === next ? 1 : Math.ceil((to - from) / finest);
		for (let j = 0; j < count; j++) {
			const start = from + ((to - from) * j) / count;
			if (start >= at) break;
			const share = Math.round(((j + 0.5) / count) * 1000) / 10;
			add(start, Math.min(at, from + ((to - from) * (j + 1)) / count), colour === next ? colour : `color-mix(in srgb, ${next} ${share}%, ${colour})`);
		}
	}
	return pieces;
}
