import { getContext, setContext } from 'svelte';
import type { Colour, FillPattern, Tone } from '@kontour-labs/ui';
import { colourValue, levelRamp } from '@kontour-labs/ui/internal';
import { linePatterns, pointSymbols, type LinePattern, type PointSymbol, type SeriesStyle } from './series.ts';
import './series-colours.css';

/** What a chart is drawn in, each a colour of the theme's or any CSS one. */
export interface ChartColours {
	/** One for each series, in the order they appear, and round again past the last. */
	series: readonly Colour[];
	/** The gridlines. */
	grid: Colour;
	/** The line values are measured from, and a rule with no colour of its own. */
	axis: Colour;
	/** The ticks' labels, the titles, and the labels of rules and regions. */
	label: Colour;
	/** What marks the selected place, and a range. */
	selection: Colour;
	/** What a pattern is drawn in, over a series' colour. */
	patternInk: Colour;
	/** What the chart is on, which is round each point and between a pie's sectors. That of the `Surface` or the `Card` it is in, or the page's. */
	ground: Colour;
	/** A heat map's shades, from its least value to its most, blended between. Two or more. */
	ramp: readonly Colour[];
}

const paletteSize = 6;
const usualSeries: readonly string[] = Array.from({ length: paletteSize }, (_, index) => `var(--k-series-${index + 1})`);

const key = Symbol('kontour-series-colours');

/**
 * A palette for every chart inside the component that calls it, in place of the
 * library's: for an app whose brand has colours of its own for data.
 *
 * ```ts
 * provideSeriesColours(() => ['#0b6e4f', '#fa9f42', '#2b4162']);
 * ```
 *
 * It is used in light and dark and at high contrast, so each has to stand 3:1 off
 * the ground in all of them, and 4.5:1 at high contrast, as the library's do. A
 * `light-dark(…)` can be a different one in each.
 *
 * @param colours The palette, in the order that series take it. A function, so that it can change.
 */
export function provideSeriesColours(colours: () => readonly Colour[]): void {
	setContext(key, colours);
}

/** The palette in force. Call it while the component is being set up. */
export function seriesColours(): () => readonly string[] {
	const own = getContext<(() => readonly Colour[]) | undefined>(key);
	return () => own?.().map((it) => colourValue(it)!) ?? usualSeries;
}

/** The colours as CSS, with the theme's for any left out. */
export function drawnColours(own: Partial<ChartColours> | undefined, palette: readonly string[]): ChartColours {
	const css = (colour: Colour | undefined, usual: Colour) => colourValue(colour ?? usual)!;
	const series = own?.series?.length ? own.series.map((it) => colourValue(it)!) : palette;
	return {
		series,
		grid: css(own?.grid, 'outlineSubtle'),
		axis: css(own?.axis, 'outline'),
		label: css(own?.label, 'contentMuted'),
		selection: css(own?.selection, 'contentMuted'),
		patternInk: css(own?.patternInk, 'color-mix(in srgb, var(--k-colour-background) 60%, transparent)'),
		ground: css(own?.ground, 'var(--k-ground, var(--k-colour-background))'),
		// Without the first, which is a day with nothing: a heat map's least cell is still a value.
		ramp: own?.ramp && own.ramp.length > 1 ? own.ramp.map((it) => colourValue(it)!) : levelRamp(4, colourValue('surfaceSunken')!, series[0]!).slice(1),
	};
}

/** The shade so far along a ramp, blended between the two nearest. */
export function rampAt(ramp: readonly Colour[], fraction: number): string {
	const along = Math.min(1, Math.max(0, fraction)) * (ramp.length - 1);
	const below = Math.min(Math.floor(along), ramp.length - 2);
	const share = Math.round((along - below) * 1e4) / 100;
	if (share <= 0) return ramp[below]!;
	return share >= 100 ? ramp[below + 1]! : `color-mix(in oklab, ${ramp[below + 1]} ${share}%, ${ramp[below]})`;
}

/** A status's solid colour, which a line is drawn in. */
export const toneColour = (tone: Tone, colours: ChartColours): string => (tone === 'neutral' ? colours.axis : colourValue(`${tone}.solid`)!);

/** How one series is drawn, once its place and whatever is over that are known. */
export interface SeriesLook {
	colour: string;
	line: LinePattern;
	symbol: PointSymbol;
	pattern: FillPattern;
}

/** In the order series take them, from the plainest. The last two are dots and lines set further apart. */
export const seriesPatterns: readonly FillPattern[] = [
	'solid',
	'diagonal',
	'dots',
	'crossHatch',
	'horizontal',
	'reverseDiagonal',
	'vertical',
	'grid',
	{ dots: 'auto', spacing: 10.5, staggered: true },
	{ lines: ['rising'], spacing: 14 },
];

/**
 * What the series in a slot is drawn with. Past the end of the palette the
 * colours go round again, with patterns whatever was asked for, so that the
 * second time round is told from the first.
 */
export function lookOf(slot: number, palette: readonly Colour[], patterns: boolean, ...over: (SeriesStyle | undefined)[]): SeriesLook {
	const patterned = patterns || slot >= palette.length;
	const own = <Key extends keyof SeriesStyle>(of: Key) => over.find((it) => it?.[of] !== undefined)?.[of];
	const pick = <T>(all: readonly T[]) => all[patterned ? slot % all.length : 0]!;
	return {
		colour: colourValue(own('colour')) ?? palette[slot % palette.length]!,
		line: own('line') ?? pick(linePatterns),
		symbol: own('symbol') ?? pick(pointSymbols),
		pattern: own('pattern') ?? pick(seriesPatterns),
	};
}
