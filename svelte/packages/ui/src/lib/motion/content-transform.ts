import type { TransitionConfig } from 'svelte/transition';
import { ease, type Tween } from '../theme/motion.ts';

/** How one thing gives way to another: a Svelte transition for each. */
export interface ContentTransform {
	/** For `in:`, on what arrives. */
	readonly enter: (element: Element) => TransitionConfig;
	/** For `out:`, on what leaves. */
	readonly exit: (element: Element) => TransitionConfig;
}

/** One thing that changes on the way, over its own time. `draw` is given how far along it is, from 0 to 1. */
export type Part = [by: Tween, draw: (at: number) => string];

/** A transition of several things that needn't take as long as each other. */
export function moving(parts: readonly Part[], leaving: boolean, delay = 0): TransitionConfig {
	const duration = Math.max(...parts.map(([by]) => by.duration));
	return {
		duration,
		delay,
		css: (t, u) => {
			const elapsed = (leaving ? u : t) * duration;
			return parts.map(([by, draw]) => draw(by.duration > 0 ? ease(by.easing, elapsed / by.duration) : 1)).join(';');
		},
	};
}

/** From `from` to `to`, `at` of the way. */
export const between = (from: number, to: number, at: number): number => from + (to - from) * at;

export const fadeIn = (by: Tween): Part => [by, (at) => `opacity:${at}`];
export const fadeOut = (by: Tween): Part => [by, (at) => `opacity:${1 - at}`];

/** Which way the line runs: 1, or -1 where it reads from the right. */
export const along = (element: Element): number => (getComputedStyle(element).direction === 'rtl' ? -1 : 1);

/** Declarations as a frame of the Web Animations API's. */
function frame(css: string): Keyframe {
	const style = css.split(';').map((each) => {
		const [name = '', ...value] = each.split(':');
		return [name.trim().replace(/-(.)/g, (_, letter: string) => letter.toUpperCase()), value.join(':').trim()];
	});
	return Object.fromEntries(style);
}

/** Plays a transition on something that isn't coming or going, only shown or not. */
export function play(element: Element, { duration = 0, css }: TransitionConfig, leaving: boolean): Animation {
	const count = Math.max(1, Math.ceil(duration / (1000 / 60)));
	const frames = Array.from({ length: count + 1 }, (_, index) => {
		const at = index / count;
		return frame(leaving ? css!(1 - at, at) : css!(at, 1 - at));
	});
	return element.animate(frames, { duration, fill: 'both' });
}
