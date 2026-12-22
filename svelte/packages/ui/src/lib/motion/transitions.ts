import { useMotion, type ThemeMotion } from '../theme/theme-motion.ts';
import { along, between, fadeIn, fadeOut, moving, type ContentTransform, type Part } from './content-transform.ts';

/** Which way a `sharedAxis` goes: along the line, down the page, or into it. */
export type MotionAxis = 'x' | 'y' | 'z';

/**
 * Presets for one thing giving way to another. Which to use is what the two have
 * to do with each other:
 *
 * | | For | Says |
 * |---|---|---|
 * | `fadeThrough` | Unrelated things in the same place | "a different thing" |
 * | `sharedAxis` | A step on or back in a sequence | "further along" |
 * | `containerTransform` | One thing becoming a larger view of itself | "the same thing" |
 *
 * A slide between two unrelated tabs implies an order they haven't got, and a fade
 * between a row and its detail loses what connects them. All three are a plain
 * crossfade under reduced motion.
 */
export interface Transitions {
	/** What leaves fades and shrinks a little, and what arrives fades and grows into place. `fast` is for a change made over and over, such as a tab. */
	fadeThrough(options?: { fast?: boolean }): ContentTransform;
	/**
	 * A step along a sequence. Take `forward` from where the reader is going, which is
	 * what makes back feel like back. Along `x`, forward is the way the line reads.
	 */
	sharedAxis(options: { forward: boolean; axis?: MotionAxis }): ContentTransform;
	/** Grows from nearly the size of what it replaces. For the same element on both pages, `sharedBounds` in a `PageTransition` moves the element itself. */
	containerTransform(): ContentTransform;
}

const scale = (from: number, to: number) => (at: number) => `scale:${between(from, to, at)}`;

/** One fading into the other where they stand, which is all there is under reduced motion. */
export const crossfade = (motion: ThemeMotion): ContentTransform => ({
	enter: () => moving([fadeIn(motion.tween('fast'))], false),
	exit: () => moving([fadeOut(motion.tween('fast'))], true),
});

/**
 * The presets, at the theme's speeds:
 *
 * ```svelte
 * {#key step}
 * 	<div in:move.enter out:move.exit>…</div>
 * {/key}
 * ```
 *
 * where `move` is `$derived(transitions.sharedAxis({ forward }))`, and `transitions`
 * is `useTransitions()`, called as the component is set up. For a moment both are
 * there, so put them in one cell of a grid.
 */
export function useTransitions(): Transitions {
	const motion = useMotion();
	const or = (transform: ContentTransform): ContentTransform => {
		// Asked as it starts, so that one made before the reader's setting was known still keeps to it.
		const chosen = () => (motion.reduceMotion ? crossfade(motion) : transform);
		return { enter: (element) => chosen().enter(element), exit: (element) => chosen().exit(element) };
	};
	return {
		fadeThrough: ({ fast = false } = {}) =>
			or({
				enter: () => {
					const by = motion.tween(fast ? 'fast' : 'default');
					return moving([fadeIn(by), [by, scale(0.94, 1)]], false);
				},
				exit: () => moving([fadeOut(motion.tween('fast')), [motion.tween('fast'), scale(1, 0.94)]], true),
			}),
		sharedAxis({ forward, axis = 'x' }) {
			if (axis === 'z') {
				return or({
					enter: () => moving([[motion.tween('default'), scale(forward ? 0.9 : 1.1, 1)], fadeIn(motion.tween('fast'))], false),
					exit: () => moving([[motion.tween('fast'), scale(1, forward ? 1.1 : 0.9)], fadeOut(motion.tween('fast'))], true),
				});
			}
			// A third of the way and not all of it, which would be thrown rather than moved.
			const slide = (element: Element, from: number, to: number): Part => {
				const sign = (forward ? 100 / 3 : -100 / 3) * (axis === 'x' ? along(element) : 1);
				return [motion.tween('default'), (at) => `translate:${axis === 'x' ? '' : '0 '}${between(from, to, at) * sign}%`];
			};
			return or({
				enter: (element) => moving([slide(element, 1, 0), fadeIn(motion.tween('fast'))], false),
				exit: (element) => moving([slide(element, 0, -1), fadeOut(motion.tween('fast'))], true),
			});
		},
		containerTransform: () =>
			or({
				enter: () => moving([[motion.tween('default'), scale(0.88, 1)], fadeIn(motion.tween('default'))], false),
				exit: () => moving([fadeOut(motion.tween('fast'))], true),
			}),
	};
}
