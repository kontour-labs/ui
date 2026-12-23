import { runPath, runsOf, linePath, type Point } from './paths.ts';

/** What a sparkline is drawn in, both ways, and stretched from: its curve is the same curve at any shape. */
export const sparklineSpace = 1000;

/** How far up each value is, from the least at 0 to the most at 1. Nothing for a gap. */
export function heightsOf(values: readonly number[]): (number | undefined)[] {
	const present = values.filter((it) => !Number.isNaN(it));
	const low = Math.min(...present);
	const span = Math.max(...present) - low || 1;
	return values.map((it) => (Number.isNaN(it) ? undefined : (it - low) / span));
}

/** A line's height so far along it, from points spread evenly over it. */
export function heightAt(heights: readonly (number | undefined)[], fraction: number): number | undefined {
	if (!heights.length) return undefined;
	const at = Math.min(1, Math.max(0, fraction)) * (heights.length - 1);
	const below = heights[Math.floor(at)];
	const above = heights[Math.min(Math.floor(at) + 1, heights.length - 1)];
	return below !== undefined && above !== undefined ? below + (above - below) * (at - Math.floor(at)) : (below ?? above);
}

/** Between two lines, each point from where the old line was at the same place along it, so that one that gains a value and drops its oldest slides into shape. */
export function between(from: readonly (number | undefined)[], to: readonly (number | undefined)[], fraction: number): (number | undefined)[] {
	if (fraction >= 1) return [...to];
	const last = Math.max(1, to.length - 1);
	return to.map((height, i) => {
		const start = height === undefined ? undefined : heightAt(from, i / last);
		return start === undefined ? height : start + (height! - start) * fraction;
	});
}

export function sparklinePaths(heights: readonly (number | undefined)[]): { line: string; area: string } {
	const last = Math.max(1, heights.length - 1);
	const points = heights.map((height, i): Point | undefined => (height === undefined ? undefined : { x: (i / last) * sparklineSpace, y: (1 - height) * sparklineSpace }));
	// To well past its foot, which is cut where the sparkline ends.
	const foot = sparklineSpace * 3;
	const area = runsOf(points)
		.filter((run) => run.length > 1)
		.map((run) => `${runPath(run, 'monotone')}L${run.at(-1)!.x} ${foot}L${run[0]!.x} ${foot}Z`)
		.join('');
	return { line: linePath(points, 'monotone'), area };
}
