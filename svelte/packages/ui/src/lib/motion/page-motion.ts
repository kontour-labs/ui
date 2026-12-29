import './page-motion.css';
import { enclosingShown } from '../overlay/overlay-host-state.svelte.ts';
import type { CubicBezier } from '../theme/generated/tokens.ts';
import { useMotion } from '../theme/theme-motion.ts';
import { enclosingBackStyle, type BackStyle } from './back-style.ts';
import { along, between, moving, type ContentTransform, type Part } from './content-transform.ts';
import { crossfade, useTransitions } from './transitions.ts';

/**
 * How a page moves when it is opened, and when it is gone back from, in the
 * `BackStyle` in force. For an app that shows its own pages: `ui-kit` does this
 * for SvelteKit's, and `ListDetailPaneScaffold` for its panes.
 *
 * | | |
 * |---|---|
 * | `predictive` | The shared axis: a third of the width, and a fade |
 * | `swipe` | The new page slides over the old, which moves a third of the way and dims. It casts a shadow on it |
 *
 * Under reduced motion both are a crossfade.
 */
export interface PageMotion {
	/** Which feel these movements have. */
	readonly style: BackStyle;
	/** A new page, on top of this one. */
	push(): ContentTransform;
	/** This page going away, back to the one before. */
	pop(): ContentTransform;
}

/** UIKit's: how far across the page underneath starts, in hundredths of its width. */
const parallax = 30;
/** And how long its push and pop take. */
export const swipeDuration = 350;
/** Its dim over the page underneath, at the darkest. */
const dim = 0.1;
/** How far the page underneath fades to its ground instead, inside an overlay, where a dim would show where the page stops. */
const recede = 0.35;
const linear: CubicBezier = [0, 0, 1, 1];

/** The page on top, `away` of the way off the edge it goes back to. */
export function topPage(away: number, sign: number, inOverlay: boolean): string {
	const edge = inOverlay
		? `var(--k-page-edge-${sign > 0 ? 'ltr' : 'rtl'})`
		: `linear-gradient(${sign * 90}deg, transparent, rgb(0 0 0 / 0.12) 16px, transparent 16px) fill 0 / 0 / 0 16px`;
	return `translate:${away * sign * 100}%;z-index:1;border-image:${edge}`;
}
const under = (away: number, sign: number) => `translate:${-away * sign * parallax}%`;
const dimmed = (away: number, inOverlay: boolean) => (inOverlay ? `opacity:${1 - recede * away}` : `filter:brightness(${1 - dim * away})`);
/** The page beneath it, `away` of the way from where it rests. */
export const pageUnder = (away: number, sign: number, inOverlay: boolean): string => `${under(away, sign)};${dimmed(away, inOverlay)}`;

/**
 * The movements of pages, in `style` or the one in force. Call it as the component is set up.
 *
 * @param style The style to use whatever is in force.
 */
export function usePageMotion(style?: BackStyle): PageMotion {
	const motion = useMotion();
	const transitions = useTransitions();
	const enclosing = enclosingBackStyle();
	const shown = enclosingShown();
	const current = () => style ?? enclosing();

	const swipe = (forward: boolean): ContentTransform => {
		const eased = { duration: swipeDuration, easing: motion.tween('default').easing };
		// The slide eases, and the dim goes evenly.
		const top = (from: number, to: number) => (element: Element) => {
			const sign = along(element);
			return moving([[eased, (at) => topPage(between(from, to, at), sign, shown?.() !== undefined)]], to !== 0);
		};
		const beneath = (from: number, to: number) => (element: Element) => {
			const sign = along(element);
			const parts: Part[] = [
				[eased, (at) => under(between(from, to, at), sign)],
				[{ duration: swipeDuration, easing: linear }, (at) => dimmed(between(from, to, at), shown?.() !== undefined)],
			];
			return moving(parts, to !== 0);
		};
		return forward ? { enter: top(1, 0), exit: beneath(0, 1) } : { enter: beneath(1, 0), exit: top(0, 1) };
	};
	const move = (forward: boolean): ContentTransform => {
		if (motion.reduceMotion) return crossfade(motion);
		return current() === 'swipe' ? swipe(forward) : transitions.sharedAxis({ forward });
	};
	return {
		get style() {
			return current();
		},
		push: () => move(true),
		pop: () => move(false),
	};
}
