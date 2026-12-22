import type { CubicBezier, Spring } from './generated/tokens.ts';

/**
 * Where a spring on a mass of 1 is, `seconds` after it was let go `from` away
 * from rest at `velocity`, and how fast it is going: `[distance, velocity]`.
 *
 * Worked out rather than stepped along, so that it is the same curve at 60
 * frames a second and at 120.
 */
export function springFrom({ dampingRatio, stiffness }: Spring, from: number, velocity: number, seconds: number): [number, number] {
	const natural = Math.sqrt(stiffness);
	const decay = dampingRatio * natural;
	if (dampingRatio === 1) {
		const pull = velocity + natural * from;
		const fade = Math.exp(-natural * seconds);
		return [fade * (from + pull * seconds), fade * (pull - natural * (from + pull * seconds))];
	}
	if (dampingRatio < 1) {
		const swing = natural * Math.sqrt(1 - dampingRatio ** 2);
		const side = (velocity + decay * from) / swing;
		const fade = Math.exp(-decay * seconds);
		const [cos, sin] = [Math.cos(swing * seconds), Math.sin(swing * seconds)];
		const at = fade * (from * cos + side * sin);
		return [at, fade * swing * (side * cos - from * sin) - decay * at];
	}
	const spread = natural * Math.sqrt(dampingRatio ** 2 - 1);
	const [slow, fast] = [spread - decay, -spread - decay];
	const first = (velocity - fast * from) / (slow - fast);
	const [a, b] = [first * Math.exp(slow * seconds), (from - first) * Math.exp(fast * seconds)];
	return [a + b, slow * a + fast * b];
}

/** Where a spring is, `seconds` after it was let go at 0 on its way to 1, on a mass of 1. */
export const springAt = (spring: Spring, seconds: number): number => 1 + springFrom(spring, -1, 0, seconds)[0];

/** A movement of a set length, for when a spring won't do: a fade, and everything under reduced motion. */
export interface Tween {
	/** In milliseconds. */
	duration: number;
	easing: CubicBezier;
}

/** CSS's `cubic-bezier()`: how far along a tween is, `at` of the way through its time. */
export function ease([x1, y1, x2, y2]: CubicBezier, at: number): number {
	if (at <= 0) return 0;
	if (at >= 1) return 1;
	const along = (a: number, b: number, t: number) => 3 * a * t * (1 - t) ** 2 + 3 * b * t ** 2 * (1 - t) + t ** 3;
	// Halved rather than by slope, which some of the theme's own curves have none of at the start.
	let [low, high] = [0, 1];
	for (let step = 0; step < 24; step++) {
		const middle = (low + high) / 2;
		if (along(x1, x2, middle) < at) low = middle;
		else high = middle;
	}
	return along(y1, y2, (low + high) / 2);
}

/** Near enough to have stopped: 1% of the way, as the theme's own springs are cut. */
const settled = 0.01;

/** How long a spring takes to settle, in seconds. */
export function springLength(spring: Spring): number {
	const step = 1 / 240;
	let end = step;
	for (let at = step; at < 3; at += step) {
		if (Math.abs(springAt(spring, at) - 1) > settled) end = at + step;
	}
	return end;
}

/**
 * A spring as a CSS transition's `<duration> <easing>`, for one an app gives the
 * theme. The theme's own are worked out ahead of time, into `tokens.css`.
 */
export function springTransition(spring: Spring): string {
	const end = springLength(spring);
	const points = 40;
	const curve = Array.from({ length: points + 1 }, (_, index) =>
		index === points ? 1 : Number(springAt(spring, (end * index) / points).toFixed(4)),
	);
	return `${Math.round(end * 1000)}ms linear(${curve.join(', ')})`;
}
