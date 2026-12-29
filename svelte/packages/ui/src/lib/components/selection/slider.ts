import type { Colour } from '../../theme/css.ts';
import { colourValue } from '../../theme/css.ts';
import { clamp } from '../../interaction/clamp.ts';
import type { ValueRange } from './value-range.ts';

/** A slider's colours, and a range slider's. Any left out is the theme's. */
export interface SliderColours {
	/** The part of the track that is covered. */
	indicator: Colour;
	/** The rest of the track. */
	track: Colour;
	/** The indicator's own, unless it is given. */
	thumb: Colour;
	/** The line round the thumb, which keeps it apart from the track. */
	thumbRing: Colour;
	/** A small tick the indicator hasn't reached. */
	tick: Colour;
	/** A small tick the indicator has covered. */
	tickOnIndicator: Colour;
	/** The covered part of the track while it is disabled. */
	indicatorDisabled: Colour;
	/** The rest of the track while it is disabled. */
	trackDisabled: Colour;
	/** The thumb while it is disabled. */
	thumbDisabled: Colour;
	/** The ground of the value over the thumb. */
	valueLabel: Colour;
	/** The words of the value over the thumb. */
	valueLabelContent: Colour;
}

export const sliderColours = (colours: Partial<SliderColours> | undefined): Record<string, string | undefined> => ({
	'--_indicator': colourValue(colours?.indicator),
	'--_track': colourValue(colours?.track),
	'--_thumb': colourValue(colours?.thumb),
	'--_thumb-ring': colourValue(colours?.thumbRing),
	'--_tick': colourValue(colours?.tick),
	'--_tick-on-indicator': colourValue(colours?.tickOnIndicator),
	'--_indicator-disabled': colourValue(colours?.indicatorDisabled),
	'--_track-disabled': colourValue(colours?.trackDisabled),
	'--_thumb-disabled': colourValue(colours?.thumbDisabled),
	'--_value-label': colourValue(colours?.valueLabel),
	'--_value-label-content': colourValue(colours?.valueLabelContent),
});

// The rest is shared by the controls here, and is not the library's API.

export const thumbRadius = 12;
/** How much wider than tall a thumb is while it is held. */
export const thumbAspect = 1.5;
/** From the control's edge to its track, so that a held thumb at the end stays inside. `slider.css` has it too. */
export const trackInset = thumbRadius * thumbAspect;
/** How far the thumb goes towards the finger between two steps, as a share of the way. */
export const detentPull = 0.45;
/** How far a thumb reaches for the finger, as a share of its radius. */
const maxStretch = 0.6;
/** How much narrower a thumb is when it is pushed into the end as far as it goes. */
const thumbSquash = 0.2;
/** The pull past the end that does that. */
export const endStopTravel = 26;
/** How long the value stays over the thumb once it is let go. */
export const labelLingerTime = 500;

/** Throws where a range runs backwards, which two worked-out bounds can when there is nothing behind them. */
export function checkRange(name: string, [start, end]: ValueRange): void {
	if (start <= end) return;
	throw new Error(`${name} was given a valueRange that runs backwards (${start} to ${end}). The start has to be at or below the end.`);
}

/** How far along `range` a value is, 0 to 1. A range with no length is at its start. */
export const fractionOf = (value: number, [start, end]: ValueRange): number => (start === end ? 0 : clamp((value - start) / (end - start)));

/** The value at a share of the way along. Both ends come out exactly as they were given. */
export const valueAt = ([start, end]: ValueRange, fraction: number): number =>
	start === end ? start : clamp(start * (1 - fraction) + end * fraction, start, end);

/** The nearest value a finger or a key can choose to a share of the way along. */
export function snapFraction(range: ValueRange, steps: number, fraction: number): number {
	const at = clamp(fraction);
	return valueAt(range, steps > 0 ? Math.round(at * (steps + 1)) / (steps + 1) : at);
}

/** The nearest value that can be chosen to one that was asked for. */
export const snapValue = (range: ValueRange, steps: number, value: number): number =>
	steps > 0 && range[0] !== range[1] ? snapFraction(range, steps, fractionOf(value, range)) : clamp(value, range[0], range[1]);

/**
 * Where a key takes a slider, or `undefined` for a key that isn't its own. The
 * browser's own answers differ from each other, and from Compose: a step without
 * steps is a hundredth, and a page is a tenth of the range or one step.
 */
export function sliderKeyTarget(key: string, value: number, range: ValueRange, bounds: ValueRange, steps: number, rtl: boolean): number | undefined {
	const span = range[1] - range[0];
	const step = steps > 0 ? span / (steps + 1) : span / 100;
	const page = Math.max(step, span / 10);
	const forward = rtl ? -step : step;
	const targets: Record<string, number> = {
		ArrowRight: value + forward,
		ArrowLeft: value - forward,
		ArrowUp: value + step,
		ArrowDown: value - step,
		PageUp: value + page,
		PageDown: value - page,
		Home: bounds[0],
		End: bounds[1],
	};
	const next = Object.hasOwn(targets, key) ? targets[key] : undefined;
	return next === undefined ? undefined : clamp(next, bounds[0], bounds[1]);
}

/** A key on its own, and not part of the browser's or the system's shortcut. */
export const plainKey = (event: KeyboardEvent): boolean => !event.altKey && !event.ctrlKey && !event.metaKey;

export interface Thumb {
	/** 1 at rest. */
	scale: number;
	/** 1 is round. */
	aspect: number;
	/** How far off the finger is, in pixels, towards the end of the track. */
	reach?: number;
	/** How far it has been pushed past the end, or behind the start. */
	squash?: number;
}

export interface ThumbBox {
	/** From the middle of the thumb's place to its leading edge. */
	start: number;
	width: number;
	height: number;
	/** Set only when it is narrower than it is tall: an egg, blunt towards the wall, or the theme's own corners where they are squarer. */
	egg?: string;
}

/**
 * The thumb's outline: wider in the hand, stretched towards a finger that has
 * gone on without it, and flattened against the end it is pushed into.
 */
export function thumbBox({ scale, aspect, reach = 0, squash = 0 }: Thumb): ThumbBox {
	const radius = thumbRadius * scale;
	const limit = radius * maxStretch;
	const towards = clamp(reach, -limit, limit);
	const half = radius * aspect;
	let start = -half + Math.min(towards, 0);
	const stretched = half + Math.max(towards, 0) - start;
	const pull = clamp(Math.abs(squash) / endStopTravel);
	const lost = Math.max(0, stretched - (stretched + (half * 2 * (1 - thumbSquash) - stretched) * pull));
	// The edge on the wall stays, and the one behind it comes up.
	if (squash > 0) start += lost;
	const width = stretched - lost;
	const height = radius * 2;
	if (width >= height - 0.01) return { start, width, height };
	const wall = Math.min(radius, (width * 2) / 3);
	const [left, right] = squash > 0 ? [width - wall, wall] : [wall, width - wall];
	const corner = (radius: number) => `min(var(--k-shape-pill), ${radius}px)`;
	return { start, width, height, egg: `${corner(left)} ${corner(right)} ${corner(right)} ${corner(left)} / ${corner(height / 2)}` };
}

export interface Tick {
	at: number;
	major: boolean;
}

/** The marks along a track: one at each step, and `minorTicks` between each two. */
export function sliderTicks(steps: number, minorTicks: number): Tick[] {
	if (steps <= 0) return [];
	const every = Math.max(0, minorTicks) + 1;
	const divisions = (steps + 1) * every;
	return Array.from({ length: divisions + 1 }, (_, i) => ({ at: i / divisions, major: i % every === 0 }));
}

/**
 * The least space between a range's two ends, as it can really be kept: no more
 * than the whole range, and a whole number of steps where there are steps.
 */
export function rangeGap(minDistance: number, [start, end]: ValueRange, steps: number): number {
	const span = end - start;
	const asked = clamp(minDistance, 0, Math.max(0, span));
	if (steps <= 0 || span === 0 || asked === 0) return asked;
	const step = span / (steps + 1);
	const notches = asked / step;
	// Without the allowance, three steps of 0.1 would ask for four.
	return Math.min(span, Math.ceil(notches - Math.max(notches, 1) * 1e-6) * step);
}
