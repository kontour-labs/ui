import type { Spring } from './generated/tokens.ts';

/** Where a spring is, `seconds` after it was let go at 0 on its way to 1, on a mass of 1. */
export function springAt({ dampingRatio, stiffness }: Spring, seconds: number): number {
	const natural = Math.sqrt(stiffness);
	const decay = dampingRatio * natural;
	if (dampingRatio === 1) return 1 - Math.exp(-natural * seconds) * (1 + natural * seconds);
	if (dampingRatio < 1) {
		const swing = natural * Math.sqrt(1 - dampingRatio ** 2);
		return 1 - Math.exp(-decay * seconds) * (Math.cos(swing * seconds) + (decay / swing) * Math.sin(swing * seconds));
	}
	const spread = natural * Math.sqrt(dampingRatio ** 2 - 1);
	return 1 - Math.exp(-decay * seconds) * (Math.cosh(spread * seconds) + (decay / spread) * Math.sinh(spread * seconds));
}

/** Near enough to have stopped: 1% of the way, as the theme's own springs are cut. */
const settled = 0.01;

/**
 * A spring as a CSS transition's `<duration> <easing>`, for one an app gives the
 * theme. The theme's own are worked out ahead of time, into `tokens.css`.
 */
export function springTransition(spring: Spring): string {
	const step = 1 / 240;
	let end = step;
	for (let at = step; at < 3; at += step) {
		if (Math.abs(springAt(spring, at) - 1) > settled) end = at + step;
	}
	const points = 40;
	const curve = Array.from({ length: points + 1 }, (_, index) =>
		index === points ? 1 : Number(springAt(spring, (end * index) / points).toFixed(4)),
	);
	return `${Math.round(end * 1000)}ms linear(${curve.join(', ')})`;
}
