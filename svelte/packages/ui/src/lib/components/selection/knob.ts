import { clamp } from '../../interaction/clamp.ts';

/** How far a straight drag goes to take it from one end to the other. */
export const knobTravel = 200;
export const decideAfter = 12;
/** Let go slower than this, in pixels a second, it stays where it is. */
export const flick = 400;
/** A knob is heavier than a list: Compose's decay at a friction of 2, as a rate. */
export const spinFriction = 8.4;
/** A finger that has gone less than this has only pressed. */
export const pressSlop = 3;

const keyStep = 0.01;
const pageStep = 0.1;

/** Where a key takes a knob that is at `now`, both from 0 to 1. Right is more in every language: a knob turns, and doesn't read. */
export function knobKeyTarget(key: string, now: number, steps: number): number | undefined {
	const step = steps > 0 ? 1 / (steps + 1) : keyStep;
	const page = Math.max(step, pageStep);
	const targets: Record<string, number> = {
		ArrowUp: now + step,
		ArrowRight: now + step,
		ArrowDown: now - step,
		ArrowLeft: now - step,
		PageUp: now + page,
		PageDown: now - page,
		Home: 0,
		End: 1,
	};
	return key in targets ? clamp(targets[key]!) : undefined;
}

/** How many decimal places its value is typed in: what a step needs, or a hundredth of the range, and no more than three. */
export function knobEditDigits(span: number, steps: number): number {
	if (span <= 0) return 0;
	let unit = steps > 0 ? span / (steps + 1) : span / 100;
	let digits = 0;
	while (digits < 3 && Math.abs(unit - Math.round(unit)) > 1e-3 * Math.max(1, Math.abs(unit))) {
		unit *= 10;
		digits++;
	}
	return digits;
}
