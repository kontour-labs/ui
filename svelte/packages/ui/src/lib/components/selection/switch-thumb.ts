import { clamp } from '../../interaction/clamp.ts';

export const trackWidth = 48;
export const thumbSize = 24;
export const thumbPadding = 2;
/** How far the thumb goes, from one end to the other. */
export const travel = trackWidth - thumbSize - thumbPadding * 2;

/** How much wider a thumb is while it is held, or at its fastest. */
export const thumbStretch = 1.25;
/** The speed it is at its widest, in travels a second. */
const stretchAtSpeed = 5;
/** How much of its width it loses against an end. */
const thumbSquash = 0.2;
/** How soon a push undoes the width that the press gave it. */
const pressGivesWay = 4;
/** How far past an end a finger goes for a full squash: a fact about hands, and not about this control. */
export const endStopTravel = 26;
/** How far past the middle a drag goes before it has changed its mind. */
const midpointSlack = 0.1;

/** Which side a drag at `position` is on, having been on `side`. */
export const sideOf = (position: number, side: boolean): boolean => position >= 0.5 + (side ? -midpointSlack : midpointSlack);

export interface SwitchThumb {
	/** From the start of the track. */
	left: number;
	width: number;
	/** Which end it is squashed against, once that has made it narrower than it is tall: -1 the start, 1 the end. */
	wall: number;
}

/**
 * Where the thumb is drawn. `position` is 0 off and 1 on, `press` how much wider
 * a press has made it, `speed` how fast it is going in travels a second, and
 * `band` how far past an end it has been pushed.
 */
export function thumbAt(position: number, { press = 1, speed = 0, band = 0 }: { press?: number; speed?: number; band?: number } = {}): SwitchThumb {
	const at = clamp(position);
	const moving = 1 + (thumbStretch - 1) * clamp(Math.abs(speed) / stretchAtSpeed);
	const stretched = Math.min(thumbSize * Math.max(press, moving), trackWidth - thumbPadding * 2);
	const reached = thumbPadding + travel * at - (stretched - thumbSize) * at;

	const pull = clamp(Math.abs(band) / endStopTravel);
	const against = stretched + (thumbSize - stretched) * clamp(pull * pressGivesWay);
	const width = against + (thumbSize * (1 - thumbSquash) - against) * pull;
	const left = reached + (band > 0 ? stretched - width : 0);
	return { left: clamp(left, 0, trackWidth - width), width, wall: width < thumbSize - 0.01 ? Math.sign(band) : 0 };
}
