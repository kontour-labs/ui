import { audible, level, unit, type HapticEffect, type HapticPrimitive } from './effect.ts';
import type { HapticPattern } from './pattern.ts';

// What a browser plays for each effect, as the array `navigator.vibrate` takes:
// on, off, on, … in milliseconds. The numbers are Compose's, whose web build
// plays through the same call, and change with them. They were set by feel.

/** The shortest vibration a hand reliably feels. */
export const shortest = 10;

/**
 * The most entries an array is given. Browsers cap it, Chrome at 99, and one
 * over the cap is refused whole rather than trimmed.
 */
export const mostEntries = 98;

/** How far apart a warning's two knocks start: far enough to be two, and near enough to be one event. */
export const warningGap = 140;

/** A rumble's vibration and the rest after it, together. */
export const rumblePeriod = 70;

const between = (low: number, high: number, at: number) => Math.round(low + (high - low) * unit(at));

/** An effect on its own. A softer one is shorter, but never too short to feel. */
export function effectVibration(effect: HapticEffect): number[] {
	const strength = level(effect);
	const on = (low: number, high: number) => [between(low, high, strength)];
	const rhythm = (...entries: number[]) =>
		entries.map((ms, i) => (i % 2 === 0 ? Math.max(shortest, Math.round(ms * (0.6 + 0.4 * strength))) : ms));
	switch (effect.kind) {
		case 'tick':
			return on(12, 20);
		case 'lowTick':
			return on(10, 16);
		case 'click':
			return on(18, 26);
		case 'thud':
			return on(24, 36);
		case 'spin':
			return rhythm(14, 16, 20, 16, 12);
		case 'quickRise':
			return rhythm(10, 12, 16, 10, 22);
		case 'slowRise':
			return rhythm(10, 30, 14, 30, 20, 30, 28);
		case 'quickFall':
			return rhythm(22, 10, 14, 12, 10);
		case 'selection':
			return effect.fine ? on(12, 18) : on(14, 20);
		case 'impact':
			switch (effect.style ?? 'medium') {
				case 'light':
					return on(16, 22);
				case 'medium':
					return on(18, 28);
				case 'heavy':
					return on(26, 36);
				case 'soft':
					return on(10, 16);
				case 'rigid':
					return on(14, 20);
			}
		case 'notification':
			switch (effect.type) {
				case 'success':
					return rhythm(18, 32, 36);
				case 'warning':
					return rhythm(30, warningGap - 30, 26);
				case 'error':
					return rhythm(18, 28, 18, 28, 18);
			}
		case 'toggle':
			return effect.on ? on(16, 22) : on(10, 14);
		case 'threshold':
			return effect.activate ? on(18, 24) : on(10, 14);
		case 'longPress':
			return on(26, 32);
		case 'keyPress':
			return on(10, 14);
	}
}

/** How long a primitive vibrates for as one step of a pattern, at its softest and its firmest. */
const inPattern: Record<HapticPrimitive['kind'], readonly [number, number]> = {
	tick: [12, 20],
	lowTick: [10, 16],
	click: [18, 26],
	thud: [24, 36],
	spin: [30, 40],
	quickRise: [20, 30],
	slowRise: [40, 60],
	quickFall: [16, 24],
};

/**
 * A pattern as one array. One that doesn't start at once begins with a vibration
 * of no length and the wait. A step that would run into the next is cut short at
 * it, and a pattern too long for a browser loses its end.
 */
export function patternVibration(pattern: HapticPattern): number[] {
	const events = pattern.events.filter(audible);
	const entries: number[] = [];
	let cursor = 0;
	events.forEach((event, i) => {
		const start = Math.trunc(event.at);
		const gap = start - cursor;
		if (entries.length > 0) entries.push(Math.max(0, gap));
		else if (gap > 0) entries.push(0, gap);
		const next = events[i + 1];
		const [low, high] = inPattern[event.kind];
		const full = between(low, high, level(event));
		const length = next ? Math.min(full, Math.max(1, Math.trunc(next.at) - start)) : full;
		entries.push(length);
		cursor = Math.max(cursor, start) + length;
	});
	return entries.length > mostEntries ? entries.slice(0, mostEntries - 1) : entries;
}

/**
 * A rumble: a vibration a few milliseconds long every 70, longer the stronger it
 * is, which is about as close as an on-and-off motor comes to a hum.
 */
export function rumbleVibration(intensity: number, length: number): number[] {
	const on = Math.round(shortest + 14 * unit(intensity));
	const pairs = Math.min(mostEntries / 2, Math.max(1, Math.trunc(length / rumblePeriod)));
	return Array.from({ length: pairs * 2 }, (_, i) => (i % 2 === 0 ? on : rumblePeriod - on));
}
