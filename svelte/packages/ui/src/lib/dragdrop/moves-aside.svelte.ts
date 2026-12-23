import { untrack } from 'svelte';
import type { Spring } from '../theme/generated/tokens.ts';
import type { ThemeMotion } from '../theme/theme-motion.ts';
import type { DragHost } from './drag-host.svelte.ts';
import { placeOf, shiftOf, type ListTarget } from './drop-list.svelte.ts';

type Key = string | number;

export interface MovesAside<T> {
	host: DragHost | undefined;
	motion: ThemeMotion;
	target: () => ListTarget<T>;
	/** What the list draws, in order. */
	keys: () => readonly Key[];
	/** The one that is being carried, or has just been put down here. */
	held: () => Key | undefined;
	/** Whatever else moves the others when it changes: where the gap is. */
	redrawn: () => unknown;
	/** Whether they slide, or are simply where they now are. */
	slides?: () => boolean;
}

/** How the others move aside: Compose's own for a list, which is slower than any of the theme's. */
const aside: Spring = { dampingRatio: 1, stiffness: 400 };

/**
 * Has the items of a list slide to where the page now has them, each time it is
 * drawn again, and tells the host when something in it has changed. Ask for it
 * while the component that draws them is being set up.
 */
export function movesAside<T>({ host, motion, target: list, keys, held, redrawn, slides = () => true }: MovesAside<T>): void {
	const drawn = () => {
		const target = list();
		const [all, out] = [keys(), held()];
		redrawn();
		return untrack(() => {
			const box = target.box();
			const { scrollLeft = 0, scrollTop = 0 } = target.element ?? {};
			return new Map(
				all.flatMap((key) => {
					const slot = target.elements.get(key)?.slot;
					if (!box || !slot?.isConnected || key === out) return [];
					const place = placeOf(slot);
					return [[slot, { x: place.left - box.left + scrollLeft, y: place.top - box.top + scrollTop }] as const];
				}),
			);
		});
	};

	/** Where each was drawn before the page changed. */
	let before = new Map<HTMLElement, { x: number; y: number }>();
	$effect.pre(() => {
		const target = list();
		target.picture = drawn;
		const now = drawn();
		untrack(() => {
			before = target.takeStill() ?? now;
			for (const [slot, at] of before) {
				const [x, y] = shiftOf(slot).values;
				before.set(slot, { x: at.x + x!, y: at.y + y! });
			}
		});
	});
	$effect(() => {
		const now = drawn();
		untrack(() => {
			const target = list();
			target.remeasure();
			target.orient();
			if (!slides()) return;
			for (const key of keys()) {
				const slot = target.elements.get(key)?.slot;
				if (!slot) continue;
				const [was, is, shift] = [before.get(slot), now.get(slot), shiftOf(slot)];
				if (!was || !is || motion.reduceMotion) {
					if (shift.running || shift.values.some((each) => each !== 0)) shift.snapTo([0, 0]);
					continue;
				}
				const [x, y] = [was.x - is.x, was.y - is.y];
				const [dx, dy] = shift.values;
				// On its way already, to where it still belongs.
				if (Math.hypot(x - dx!, y - dy!) < 0.1) continue;
				const { velocities } = shift;
				shift.snapTo([x, y]);
				void shift.animateTo([0, 0], aside, { velocities });
			}
		});
	});

	// What was dropped has been drawn where it went, or at any rate something has changed.
	let known: readonly Key[] = [];
	$effect(() => {
		const now = [...keys()];
		const changed = now.length !== known.length || now.some((key, index) => key !== known[index]);
		known = now;
		if (changed) untrack(() => host?.shown());
	});
}
