import { clamp } from '../../interaction/clamp.ts';
import { enclosingTheme } from '../../theme/context.svelte.ts';
import type { Length } from '../../theme/css.ts';
import type { Spring } from '../../theme/generated/tokens.ts';
import { springFrom } from '../../theme/motion.ts';
import './progress.css';

/** How much of a track is filled where something is under way and nothing may move. */
export const restFraction = 0.35;

/** How close the fill has to be to a step before the bars set off in the next. */
const arrived = 0.02;

/** How much of the whole each step is, from 0 to 1. Weights that don't fit the steps are passed over. */
export function stepShares(total: number, weights?: readonly number[]): number[] {
	if (weights?.length !== total || !weights.every((it) => it > 0 && Number.isFinite(it))) {
		return Array.from({ length: total }, () => 1 / total);
	}
	const sum = weights.reduce((all, it) => all + it, 0);
	return weights.map((it) => it / sum);
}

export interface Steps {
	/** The step under way, from 0, where one is and there is no saying how far through. */
	busy: number | undefined;
	/** How many are filled, and part of one where it is measured. */
	filled: number;
	/** What a screen reader hears as its value. */
	value: number | undefined;
}

/** What `current`, `working` and `stepProgress` come to. */
export function stepsAt(current: number | null, total: number, working: boolean, stepProgress: number | undefined): Steps {
	if (current === null) return { busy: undefined, filled: 0, value: undefined };
	const step = clamp(current, 0, total);
	const before = clamp(current - 1, 0, total);
	if (stepProgress !== undefined) {
		const within = current >= 1 && current <= total;
		const filled = before + (within ? clamp(stepProgress) : 0);
		return { busy: undefined, filled, value: within ? filled : step };
	}
	return working ? { busy: clamp(current, 1, total) - 1, filled: before, value: step } : { busy: undefined, filled: step, value: step };
}

/** How long a fill takes to go `distance` steps, in milliseconds, near enough for what follows it to set off. */
export function fillTime(spring: Spring, distance: number): number {
	for (let at = 0; at < 3; at += 1 / 120) {
		if (Math.abs(springFrom(spring, distance, 0, at)[0]) < arrived) return Math.round(at * 1000);
	}
	return 0;
}

/** Whether steps with this between them run into one another. */
export const noGap = (gap: Length): boolean => parseFloat(String(gap)) <= 0;

/** Whether the theme's `pill` has a corner of its own, so that what is usually a circle isn't. Call it while the component is being set up. */
export function useSquarePill(): () => boolean {
	const theme = enclosingTheme();
	return () => {
		const pill = theme?.choices.tokens.shapes?.pill;
		return pill !== undefined && pill !== Infinity;
	};
}

/**
 * How much of an arc's line is its two ends: 1, or 0 in a theme whose lines are
 * cut off square and have none. Call it while the component is being set up.
 */
export function useLineEnds(): () => 0 | 1 {
	const theme = enclosingTheme();
	return () => (theme?.choices.tokens.shapes?.lineCap === 'butt' ? 0 : 1);
}
