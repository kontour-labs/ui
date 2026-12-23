import type { ChartInterpolation } from './marks.ts';
import type { LinePattern, PointSymbol } from './series.ts';

// What a chart is drawn with, as the `d` of an SVG path.

export interface Point {
	x: number;
	y: number;
}

export interface Rect {
	left: number;
	top: number;
	right: number;
	bottom: number;
}

export const widthOf = ({ left, right }: Rect): number => right - left;
export const heightOf = ({ top, bottom }: Rect): number => bottom - top;

/** To a hundredth of a pixel, which is all that can be seen and a third as much to send. */
export const px = (value: number): number => Math.round(value * 100) / 100 || 0;

const at = (x: number, y: number) => `${px(x)} ${px(y)}`;
const polygon = (points: readonly Point[]) => `M${points.map(({ x, y }) => at(x, y)).join('L')}Z`;

/** A line's dashes, in multiples of its width. With round caps, nothing much is a dot. */
const dashes: Record<LinePattern, readonly number[] | undefined> = {
	solid: undefined,
	dashed: [4, 3],
	dotted: [0.005, 2.5],
	dashDot: [5, 2.5, 0.005, 2.5],
	longDash: [9, 3.5],
};

export const dashArray = (line: LinePattern, width: number): string | undefined => dashes[line]?.map((it) => px(it * width) || 0.01).join(' ');

/** The radii of a rectangle's corners, at its top and its bottom, or at every one. */
export interface Corners {
	topLeft: number;
	topRight: number;
	bottomRight: number;
	bottomLeft: number;
}

export const everyCorner = (radius: number): Corners => ({ topLeft: radius, topRight: radius, bottomRight: radius, bottomLeft: radius });

/** A rectangle with rounded corners, no rounder than it has room for. */
export function rectPath(rect: Rect, corners: Corners | number = 0): string {
	const { left, top, right, bottom } = rect;
	if (!(right > left) || !(bottom > top)) return '';
	const all = typeof corners === 'number' ? everyCorner(corners) : corners;
	const most = Math.min(right - left, bottom - top) / 2;
	const [a, b, c, d] = [all.topLeft, all.topRight, all.bottomRight, all.bottomLeft].map((radius) => Math.max(0, Math.min(radius, most))) as [number, number, number, number];
	const arc = (radius: number, x: number, y: number) => (radius ? `A${px(radius)} ${px(radius)} 0 0 1 ${at(x, y)}` : '');
	return `M${at(left + a, top)}H${px(right - b)}${arc(b, right, top + b)}V${px(bottom - c)}${arc(c, right - c, bottom)}H${px(left + d)}${arc(d, left, bottom - d)}V${px(top + a)}${arc(a, left + a, top)}Z`;
}

/** A symbol, so many pixels across. Each is of the same weight and not in the same box: a triangle in a circle's looks smaller than it. */
export function symbolPath(symbol: PointSymbol, { x, y }: Point, size: number): string {
	const r = size / 2;
	switch (symbol) {
		case 'circle':
			return `M${at(x - r, y)}a${px(r)} ${px(r)} 0 1 0 ${px(size)} 0a${px(r)} ${px(r)} 0 1 0 ${px(-size)} 0Z`;
		case 'square': {
			const h = r * 0.9;
			return rectPath({ left: x - h, top: y - h, right: x + h, bottom: y + h }, h * 0.35);
		}
		case 'diamond': {
			const h = r * 1.25;
			return polygon([{ x, y: y - h }, { x: x + h, y }, { x, y: y + h }, { x: x - h, y }]);
		}
		case 'triangle':
		case 'invertedTriangle': {
			const h = r * 1.3;
			const down = symbol === 'triangle' ? 1 : -1;
			return polygon([{ x, y: y - h * down }, { x: x + h * 0.95, y: y + h * 0.65 * down }, { x: x - h * 0.95, y: y + h * 0.65 * down }]);
		}
		default: {
			// Two bars each a third of it thick, so that it reads as a shape and not as two hairlines.
			const [arm, half] = [r * 1.15, r * 0.36];
			const quarter = [{ x: -half, y: -arm }, { x: half, y: -arm }, { x: half, y: -half }];
			const outline = [0, 1, 2, 3].flatMap((turns) => quarter.map((point) => Array.from({ length: turns }).reduce<Point>((it) => ({ x: -it.y, y: it.x }), point)));
			const c = Math.SQRT1_2;
			return polygon(outline.map((point) => (symbol === 'cross' ? { x: x + (point.x - point.y) * c, y: y + (point.x + point.y) * c } : { x: x + point.x, y: y + point.y })));
		}
	}
}

/** Unbroken runs of points. A missing one is a gap, since a line across it would be a value that nobody measured. */
export function runsOf<T>(points: readonly (T | undefined)[]): T[][] {
	const runs: T[][] = [];
	let going: T[] | undefined;
	for (const point of points) {
		if (point === undefined) going = undefined;
		else if (going) going.push(point);
		else runs.push((going = [point]));
	}
	return runs;
}

export const linePath = (points: readonly (Point | undefined)[], interpolation: ChartInterpolation): string =>
	runsOf(points).map((run) => runPath(run, interpolation)).join('');

/** The path through one run, starting at its first point, or with a line to it where it goes on from another. */
export function runPath(run: readonly Point[], interpolation: ChartInterpolation, start: 'M' | 'L' = 'M'): string {
	const first = `${start}${at(run[0]!.x, run[0]!.y)}`;
	// Drawn as a dot, which a move alone isn't.
	if (run.length === 1) return start === 'M' ? `${first}L${at(run[0]!.x, run[0]!.y)}` : first;
	if (interpolation === 'monotone') return first + monotone(run);
	let path = first;
	for (let i = 1; i < run.length; i++) {
		const [before, point] = [run[i - 1]!, run[i]!];
		const middle = (before.x + point.x) / 2;
		if (interpolation === 'stepStart') path += `L${at(point.x, before.y)}`;
		else if (interpolation === 'stepEnd') path += `L${at(before.x, point.y)}`;
		else if (interpolation === 'stepCentre') path += `L${at(middle, before.y)}L${at(middle, point.y)}`;
		path += `L${at(point.x, point.y)}`;
	}
	return path;
}

/**
 * How steep a curve is at each point, so that it goes through every one and never
 * past one: Fritsch and Carlson's monotone cubic (1980). A plain spline through a
 * dip swings below it, and a reader sees a value lower than any there was.
 */
export function tangentsOf(run: readonly Point[]): number[] {
	const slopes = run.slice(1).map((point, i) => (point.x === run[i]!.x ? 0 : (point.y - run[i]!.y) / (point.x - run[i]!.x)));
	const tangents = run.map((_, i) => {
		const [before, after] = [slopes[i - 1], slopes[i]];
		if (before === undefined || after === undefined) return before ?? after ?? 0;
		return before * after <= 0 ? 0 : (before + after) / 2;
	});
	slopes.forEach((slope, i) => {
		if (slope === 0) {
			tangents[i] = tangents[i + 1] = 0;
			return;
		}
		const [a, b] = [tangents[i]! / slope, tangents[i + 1]! / slope];
		const length = Math.hypot(a, b);
		if (length > 3) {
			tangents[i] = (3 / length) * a * slope;
			tangents[i + 1] = (3 / length) * b * slope;
		}
	});
	return tangents;
}

function monotone(run: readonly Point[]): string {
	const tangents = tangentsOf(run);
	let path = '';
	for (let i = 1; i < run.length; i++) {
		const [from, to] = [run[i - 1]!, run[i]!];
		const third = (to.x - from.x) / 3;
		path += `C${at(from.x + third, from.y + tangents[i - 1]! * third)} ${at(to.x - third, to.y - tangents[i]! * third)} ${at(to.x, to.y)}`;
	}
	return path;
}

/**
 * Points cut down to what so many pixels can show: in each column of them the
 * first, the lowest, the highest and the last. M4, from Jugel et al. (2014). The
 * picture is the same, with its peaks, which an average would lose.
 */
export function decimate(points: readonly (Point | undefined)[], width: number): (Point | undefined)[] {
	if (points.length <= Math.max(4 * width, 64)) return [...points];
	const result: (Point | undefined)[] = [];
	let column: { first: Point; low: Point; high: Point; last: Point } | undefined;
	let here = NaN;
	const emit = () => {
		if (column) result.push(...[...new Set([column.first, column.low, column.high, column.last])].sort((a, b) => a.x - b.x));
		column = undefined;
	};
	for (const point of points) {
		if (!point) {
			emit();
			result.push(undefined);
			continue;
		}
		if (!column || Math.floor(point.x) !== here) {
			emit();
			here = Math.floor(point.x);
			column = { first: point, low: point, high: point, last: point };
		}
		if (point.y > column.low.y) column.low = point;
		if (point.y < column.high.y) column.high = point;
		column.last = point;
	}
	emit();
	return result;
}

/** A stem up the plot, round at its ends as a line is, and with a whisker's cap across the end it goes to where that is wider than it. */
export function stemPath(centre: number, from: number, to: number, thickness: number, capHalf = 0): string {
	const half = thickness / 2;
	const stem = rectPath({ left: centre - half, top: Math.min(from, to) - half, right: centre + half, bottom: Math.max(from, to) + half }, half);
	return capHalf > half ? stem + rectPath({ left: centre - capHalf, top: to - half, right: centre + capHalf, bottom: to + half }, half) : stem;
}
