import { barFraction, cellBand } from './bars.ts';
import type { Mapper } from './frame.ts';
import type { Point, Rect } from './paths.ts';
import { placeAxis, type ResolvedChart } from './resolve.ts';

/** Where a chart's data is drawn, for a label to keep clear of. */
export interface Obstacles {
	points: Point[];
	boxes: Rect[];
}

export const hits = ({ points, boxes }: Obstacles, rect: Rect): boolean =>
	points.some(({ x, y }) => x >= rect.left && x < rect.right && y >= rect.top && y < rect.bottom) ||
	boxes.some((box) => box.left < rect.right && box.right > rect.left && box.top < rect.bottom && box.bottom > rect.top);

/** Each point of a line and every few pixels between, each symbol, and each bar's box. */
export function obstaclesOf(chart: ResolvedChart, mapper: Mapper, step: number): Obstacles {
	const points: Point[] = [];
	const boxes: Rect[] = [];
	const box = (x0: number, y0: number, x1: number, y1: number) =>
		boxes.push({ left: Math.min(x0, x1), top: Math.min(y0, y1), right: Math.max(x0, x1), bottom: Math.max(y0, y1) });
	for (const layer of chart.layers) {
		const m = mapper.up(layer.mark.onEnd);
		const { across, up, base } = layer;
		if (layer.mark.kind === 'bar') {
			const lying = chart.horizontal;
			const half = (cellBand(placeAxis(chart), chart.step, lying ? m.unitY : m.unitX) * barFraction) / 2;
			(lying ? across : up).forEach((top, i) => {
				if (Number.isNaN(top)) return;
				const foot = base?.[i] ?? 0;
				if (lying) box(m.px(foot), m.py(up[i]!) - half, m.px(top), m.py(up[i]!) + half);
				else box(m.px(across[i]!) - half, m.py(foot), m.px(across[i]!) + half, m.py(top));
			});
		} else if (layer.mark.kind === 'rectangle') {
			across.forEach((x, i) => box(m.px(x), m.py(up[i]!), m.px(layer.acrossEnd![i]!), m.py(layer.upEnd![i]!)));
		} else {
			let last: Point | undefined;
			up.forEach((value, i) => {
				if (Number.isNaN(value) || Number.isNaN(across[i]!)) return void (last = undefined);
				const at = { x: m.px(across[i]!), y: m.py(value) };
				if (last && layer.mark.kind !== 'point') {
					const gaps = Math.floor(Math.hypot(at.x - last.x, at.y - last.y) / step);
					for (let k = 1; k < gaps; k++) points.push({ x: last.x + ((at.x - last.x) * k) / gaps, y: last.y + ((at.y - last.y) * k) / gaps });
				}
				points.push(at);
				last = at;
			});
		}
	}
	return { points, boxes };
}

/**
 * What was found last, for as long as the chart and its plot are the same. A chart
 * is drawn again for every frame of a range dragged across it, over data that
 * hasn't moved.
 */
export function rememberObstacles(): typeof obstaclesOf {
	let last: { chart: ResolvedChart; at: string; found: Obstacles } | undefined;
	return (chart, mapper, step) => {
		const { left, top, right, bottom } = mapper.frame.plot;
		const at = [left, top, right, bottom, mapper.frame.rtl, step].join();
		if (last?.chart !== chart || last.at !== at) last = { chart, at, found: obstaclesOf(chart, mapper, step) };
		return last.found;
	};
}
