import { clamp } from '../../interaction/clamp.ts';
import type { IndexSection } from './index-alphabet.ts';

/** One place on the rail: a label, or a dot that stands for the labels from `first` to `last`. */
export interface IndexSlot {
	first: number;
	last: number;
	dot: boolean;
}

const labelSlot = (index: number): IndexSlot => ({ first: index, last: index, dot: false });

/**
 * What a rail of `count` labels shows in `fits` places: every label where they
 * fit, and otherwise labels with a dot for each run left out between them, the
 * first and the last always shown.
 */
export function indexSlots(count: number, fits: number): IndexSlot[] {
	const every = () => Array.from({ length: Math.max(0, count) }, (_, index) => labelSlot(index));
	if (fits >= count) return every();
	// Odd, so that it starts and ends on a label and alternates.
	const slots = Math.max(3, fits % 2 === 0 ? fits - 1 : fits);
	const labels = (slots + 1) / 2;
	if (labels >= count) return every();
	const out: IndexSlot[] = [];
	for (let at = 0, before = 0; at < labels; at++) {
		const label = Math.trunc((at * (count - 1)) / (labels - 1));
		// Two shown side by side leave nothing for a dot to stand for.
		if (label - before > 1) out.push({ first: before + 1, last: label - 1, dot: true });
		out.push(labelSlot(label));
		before = label;
	}
	return out;
}

/**
 * The label under `y`: a shown label's own, or for a dot the one of its run that
 * `y` has got to, so that a finger running down a dot goes through each in turn.
 * -1 with no slots.
 */
export function labelAt(y: number, slots: readonly IndexSlot[], top: number, slotHeight: number): number {
	if (!slots.length || slotHeight <= 0) return -1;
	const position = clamp((y - top) / slotHeight, 0, slots.length - 0.001);
	const index = Math.trunc(position);
	const { first, last } = slots[index]!;
	return Math.min(last, first + Math.trunc((position - index) * (last - first + 1)));
}

/**
 * For each label, the section a press on it goes to: its own, or the next that has
 * something, or past the last the last. -1 for all of them when there are none. A
 * section whose label isn't on the rail counts as after all of them.
 */
export function landingSections(labels: readonly string[], sections: readonly IndexSection[]): number[] {
	const places = sections.map(({ label }) => labels.indexOf(label)).map((at) => (at < 0 ? labels.length : at));
	return labels.map((_, label) => {
		const next = places.findIndex((at) => at >= label);
		return next < 0 ? sections.length - 1 : next;
	});
}
