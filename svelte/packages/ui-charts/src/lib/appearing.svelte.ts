import { SpringValue, type ThemeMotion } from '@kontour-labs/ui/internal';

/** A fraction that is drawn from, and springs. */
export class Moving {
	#at = $state(1);
	readonly spring: SpringValue;

	constructor(initial: number, threshold = 0.001) {
		this.#at = initial;
		this.spring = new SpringValue(initial, { threshold, onframe: () => (this.#at = this.spring.value) });
	}

	get value(): number {
		return this.#at;
	}
}

/**
 * Whether the element with this id is new to the page. One that a server drew is
 * there already, to be read, and doesn't make an entrance.
 */
export const isArriving = (id: string): boolean => typeof document !== 'undefined' && !document.getElementById(id);

/** How far a chart has faded in, under reduced motion: at once if it moves, or was already there. */
export function fadeIn(arriving: boolean, fades: () => boolean, isEmpty: () => boolean, motion: ThemeMotion): { readonly value: number } {
	const fade = new Moving(fades() && (arriving || isEmpty()) ? 0 : 1);
	$effect(() => {
		if (isEmpty()) {
			if (fades()) fade.spring.snapTo(0);
		} else if (fade.spring.target < 1) fade.spring.animateTo(1, motion.tween('fast'));
	});
	$effect(() => () => fade.spring.stop());
	return fade;
}
