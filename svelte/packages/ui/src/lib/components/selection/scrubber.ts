import type { Strings } from '../../theme/generated/strings.ts';
import type { Colour } from '../../theme/css.ts';
import { colourValue } from '../../theme/css.ts';

/** A stretch of a scrubber's track: a run, a lift, a chapter. */
export interface ScrubberSegment {
	/** Where it starts, in the scrubber's own units. */
	start: number;
	/** Where it ends, in the same units. */
	end: number;
	/** Its own colour, where the segments are of several kinds. */
	colour?: Colour;
	/** What it is, for a screen reader, and for the keys that go from one to the next. */
	label?: string;
}

/** How fast a drag goes while the finger is so far off the track. */
export interface ScrubberSpeed {
	/** 0.5 is half the usual speed, and 2 is twice it. */
	rate: number;
	/** How far off the track it begins, in pixels. */
	from: number;
	/** What is shown while it lasts, "0.5×". */
	label: string;
}

/** The speeds of a scrubber: slower as the finger is pulled up off it, and faster as it is pulled down. */
export interface ScrubberSpeeds {
	/** `true` is a half, a quarter and a tenth, and `false` is none. A list goes further up and slower. */
	slower: boolean | readonly ScrubberSpeed[];
	/** `true` is twice and four times, and `false` is none. A list goes further down and faster. */
	faster: boolean | readonly ScrubberSpeed[];
}

/** A scrubber's colours. Any left out is the theme's. */
export interface ScrubberColours {
	/** The bar behind the segments. */
	track: Colour;
	/** A segment that has no colour of its own. */
	segment: Colour;
	/** The marks along it. */
	tick: Colour;
	/** The line at the value. */
	playhead: Colour;
	/** The line round the playhead, which keeps it apart from what it is over. */
	playheadRing: Colour;
	/** The bar while it is disabled. */
	trackDisabled: Colour;
	/** Every segment while it is disabled, whatever colour it has of its own. */
	segmentDisabled: Colour;
	/** The line at the value while it is disabled. */
	playheadDisabled: Colour;
}

export const scrubberColours = (colours: Partial<ScrubberColours> | undefined): Record<string, string | undefined> => ({
	'--_track': colourValue(colours?.track),
	'--_segment': colourValue(colours?.segment),
	'--_tick': colourValue(colours?.tick),
	'--_playhead': colourValue(colours?.playhead),
	'--_playhead-ring': colourValue(colours?.playheadRing),
	'--_track-disabled': colourValue(colours?.trackDisabled),
	'--_segment-disabled': colourValue(colours?.segmentDisabled),
	'--_playhead-disabled': colourValue(colours?.playheadDisabled),
});

/** How much of the range a scrubber shows, where it isn't told. */
export const visibleShare = 0.25;
/** Half of the playhead's width, which a track that is all in view leaves at each end. */
export const playheadReach = 6;
/** How far off each speed is from the one before. */
const speedStep = 48;
/** How far back towards the track a finger comes before a speed is left again. */
const speedSlack = 8;

export interface Speeds {
	slower: readonly ScrubberSpeed[];
	faster: readonly ScrubberSpeed[];
}

/** The speeds in full, in the theme's words. Throws where a list doesn't go one way. */
export function speedsOf({ slower = true, faster = false }: Partial<ScrubberSpeeds>, strings: Strings): Speeds {
	const spaced = (rates: number[], labels: string[]) => rates.map((rate, i) => ({ rate, from: speedStep * (i + 1), label: labels[i]! }));
	const usual = {
		slower: spaced([0.5, 0.25, 0.1], [strings.halfSpeedScrubbing, strings.quarterSpeedScrubbing, strings.fineScrubbing]),
		faster: spaced([2, 4], [strings.doubleSpeedScrubbing, strings.quadrupleSpeedScrubbing]),
	};
	const all = {
		slower: typeof slower === 'boolean' ? (slower ? usual.slower : []) : slower,
		faster: typeof faster === 'boolean' ? (faster ? usual.faster : []) : faster,
	};
	const orderly = (list: readonly ScrubberSpeed[], further: (last: number, rate: number) => boolean) =>
		list.every(({ rate, from }, i) => rate > 0 && further(1, rate) && (i === 0 || (from > list[i - 1]!.from && further(list[i - 1]!.rate, rate))));
	if (!orderly(all.slower, (last, rate) => rate < last)) throw new Error('A Scrubber’s slower speeds have rates under 1, each further up and slower than the one before.');
	if (!orderly(all.faster, (last, rate) => rate > last)) throw new Error('A Scrubber’s faster speeds have rates over 1, each further down and faster than the one before.');
	return all;
}

/**
 * Which speed a finger is at, `above` and `below` the track by so many pixels: 0
 * on it, 1 the first slower one, -1 the first faster. `now` is kept a little
 * longer than it took to reach, so that a finger on the line doesn't flicker.
 */
export function speedAt({ slower, faster }: Speeds, now: number, above: number, below: number): number {
	const reached = (list: readonly ScrubberSpeed[], off: number, tier: number) =>
		list.reduce((at, { from }, i) => (off >= from - (tier >= i + 1 ? speedSlack : 0) ? i + 1 : at), 0);
	return reached(slower, above, now) || -reached(faster, below, -now) || 0;
}

export const rateOf = ({ slower, faster }: Speeds, tier: number): number =>
	(tier > 0 ? slower[tier - 1]?.rate : tier < 0 ? faster[-tier - 1]?.rate : undefined) ?? 1;

export const labelOf = ({ slower, faster }: Speeds, tier: number): string | undefined =>
	tier > 0 ? slower[tier - 1]?.label : tier < 0 ? faster[-tier - 1]?.label : undefined;

export interface FinerTick {
	at: number;
	/** 0 to 1: they come in as the speed that needs them does. */
	alpha: number;
	/** How long it is, beside the first of them. */
	length: number;
}

/**
 * The marks between the marks as the timeline is slowed: halves, then quarters,
 * then tenths, each shorter than the last and none on top of a coarser one.
 */
export function finerTicks(ticks: readonly number[], rates: readonly number[], zoom: number): FinerTick[] {
	if (zoom >= 1 || ticks.length < 2) return [];
	const sorted = [...ticks].sort((a, b) => a - b);
	const all = [1, ...rates];
	const found: FinerTick[] = [];
	for (let level = 1; level < all.length; level++) {
		const [coarser, rate] = [all[level - 1]!, all[level]!];
		const alpha = Math.min(1, (coarser - zoom) / (coarser - rate));
		if (alpha <= 0) break;
		const parts = Math.round(1 / rate);
		for (let k = 0; k < sorted.length - 1; k++) {
			for (let j = 1; j < parts; j++) {
				if (all.slice(1, level).some((it) => (j * Math.round(1 / it)) % parts === 0)) continue;
				found.push({ at: sorted[k]! + ((sorted[k + 1]! - sorted[k]!) * j) / parts, alpha, length: Math.max(0, 1 - 0.25 * (level - 1)) });
			}
		}
	}
	return found;
}
