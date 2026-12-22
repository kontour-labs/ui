import type { ValueRange } from './value-range.ts';

/**
 * Numbers as wide as any the stepper can show: its ends, the first step up from
 * the least, and each side of where another digit comes in.
 */
export function widestCandidates([least, most]: ValueRange, step: number): number[] {
	const within = (value: number) => Math.min(most, Math.max(least, value));
	const found = new Set([least, most, within(least + step)]);
	for (let boundary = 9; boundary < most; boundary = boundary * 10 + 9) {
		if (boundary >= least) found.add(boundary);
		found.add(within(boundary + 1));
	}
	return [...found];
}
