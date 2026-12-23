import type { Mapper } from './frame.ts';
import { px } from './paths.ts';
import { placeAxis, type Layer, type ResolvedAxis, type ResolvedChart } from './resolve.ts';

/** How much of its band a bar fills. The rest is between it and the next. */
export const barFraction = 0.7;

/** What a place has along an axis, in pixels: a category's whole band, or a step along anything else. */
export const cellBand = (axis: ResolvedAxis, step: number, unit: number): number => (axis.kind === 'category' ? unit : unit * step);

/** Which way a bar goes from its foot. */
export type BarWay = 'up' | 'down' | 'right' | 'left';

/**
 * A bar, or a part of one, whose far end is rounded. `from` and `to` are how far
 * the part is from that end, which for the outermost part of a stack is from 0. One
 * further down is cut from the whole's outline, so that the curve runs on through it.
 */
export function barPath(way: BarWay, { start, thickness, end, from, to, corner }: { start: number; thickness: number; end: number; from: number; to: number; corner: number }): string {
	if (!(to > from) || !(thickness > 0)) return '';
	const radius = Math.max(0, Math.min(corner, thickness / 2));
	const at = (across: number, depth: number) => {
		const [a, b] = [start + across, way === 'up' || way === 'left' ? end + depth : end - depth];
		return way === 'up' || way === 'down' ? `${px(a)} ${px(b)}` : `${px(b)} ${px(a)}`;
	};
	// How far in the curve is, that deep.
	const inset = (depth: number) => (depth >= radius ? 0 : radius - Math.sqrt(radius * radius - (radius - depth) ** 2));
	const [near, far] = [inset(from), inset(to)];
	const turn = way === 'up' || way === 'right' ? 1 : 0;
	const arc = (across: number, depth: number) => `A${px(radius)} ${px(radius)} 0 0 ${turn} ${at(across, depth)}`;
	const below = to > radius;
	const curved = radius > 0 && from < radius;
	let path = `M${at(far, to)}`;
	if (curved && below) path += `L${at(0, radius)}`;
	path += curved ? arc(near, from) : `L${at(near, from)}`;
	path += `L${at(thickness - near, from)}`;
	if (curved) path += below ? arc(thickness, radius) : arc(thickness - far, to);
	path += below || !curved ? `L${at(thickness, to)}` : '';
	return `${path}Z`;
}

const placesOf = (layer: Layer, lying: boolean) => (lying ? layer.up : layer.across);
const topsOf = (layer: Layer, lying: boolean) => (lying ? layer.across : layer.up);

/** How much of `over`'s width another covers. */
function overlap(over: Layer, other: Layer): number {
	const start = Math.max(over.groupOffset - over.groupWidth / 2, other.groupOffset - other.groupWidth / 2);
	const end = Math.min(over.groupOffset + over.groupWidth / 2, other.groupOffset + other.groupWidth / 2);
	return Math.min(1, Math.max(0, (end - start) / over.groupWidth));
}

/** What the bars of one frame are drawn with, worked out once for all of them. */
export class BarFrame {
	/** What one place gives its bars. */
	readonly band: number;
	readonly lying: boolean;
	readonly #chart: ResolvedChart;
	readonly #mapper: Mapper;
	readonly #corner: number;
	readonly #open = new Map<Layer, number[]>();
	readonly #indices = new Map<Layer, Map<number, number>>();

	constructor(chart: ResolvedChart, mapper: Mapper, corner: number) {
		this.#chart = chart;
		this.#mapper = mapper;
		this.#corner = corner;
		this.lying = chart.horizontal;
		this.band = cellBand(placeAxis(chart), chart.step, this.lying ? mapper.unitY : mapper.unitX);
	}

	thickness(layer: Layer): number {
		return this.band * barFraction * layer.groupWidth;
	}

	/** How far a corner reaches into one. */
	reach(layer: Layer): number {
		return Math.min(this.#corner, this.thickness(layer) / 2);
	}

	/** Where a value is along the way its bars go. */
	at(layer: Layer): (value: number) => number {
		const mapper = this.#mapper.up(layer.mark.onEnd);
		return this.lying ? (value) => mapper.px(value) : (value) => mapper.py(value);
	}

	openEnds(layer: Layer): number[] {
		let ends = this.#open.get(layer);
		if (!ends) this.#open.set(layer, (ends = openEndsOf(layer, this.#chart, this.reach(layer), this.at(layer), (it) => this.#placeIndex(it))));
		return ends;
	}

	#placeIndex(layer: Layer): Map<number, number> {
		let index = this.#indices.get(layer);
		if (!index) this.#indices.set(layer, (index = placeIndexOf(layer, this.lying)));
		return index;
	}

	/**
	 * Where the stack that a part is in ends, past the part itself, and how round it
	 * is there. Nothing where the part is the end, or the end is further off than a
	 * corner reaches. Without it a share of two per cent on top of a stack is a cap
	 * rounded tighter than itself, on a square column.
	 */
	endOver(layer: Layer, index: number, opened: number): { value: number; open: number } | undefined {
		if (opened >= 0.5) return undefined;
		const mates = this.#chart.layers.filter((it) => it !== layer && it.markIndex === layer.markIndex && it.mark.kind === 'bar' && it.base && it.opacity > 0 && !it.mark.floating);
		const at = this.at(layer);
		const place = placesOf(layer, this.lying)[index]!;
		const top = topsOf(layer, this.lying)[index]!;
		const rising = top > (layer.base?.[index] ?? 0);
		let [over, value, open] = [layer, top, opened];
		for (let step = 0; step < mates.length && open < 0.5; step++) {
			const next = mates.find((mate) => {
				const i = this.#placeIndex(mate).get(place);
				if (i === undefined) return false;
				const [mateTop, mateFoot] = [topsOf(mate, this.lying)[i]!, mate.base![i]!];
				if (Number.isNaN(mateTop) || mateTop === mateFoot || mateTop > mateFoot !== rising) return false;
				return Math.abs(at(mateFoot) - at(value)) <= 1 && overlap(over, mate) >= 0.5;
			});
			if (!next) break;
			const i = this.#placeIndex(next).get(place)!;
			[over, value, open] = [next, topsOf(next, this.lying)[i]!, this.openEnds(next)[i]!];
		}
		return over === layer || Math.abs(at(value) - at(top)) >= this.reach(layer) ? undefined : { value, open };
	}
}

/** Where each of a layer's places is in it: the first, where one repeats. */
function placeIndexOf(layer: Layer, lying: boolean): Map<number, number> {
	const index = new Map<number, number>();
	placesOf(layer, lying).forEach((place, i) => index.has(place) || index.set(place, i));
	return index;
}

/**
 * How clear each bar's far end is, from 0 with another bar standing on it to 1 with
 * nothing there. It is rounded by that much, so that corners ease in and out as
 * bars move.
 *
 * It goes by where the bars are in this frame and not by how the mark stacks, and
 * by how much and not whether: how much of its width the bar on it takes, how near
 * that one's foot is, and how tall it is, each against how far a corner reaches.
 */
export function openEndsOf(
	layer: Layer,
	chart: ResolvedChart,
	reach: number,
	at: (value: number) => number,
	placeIndex: (layer: Layer) => Map<number, number> = (it) => placeIndexOf(it, chart.horizontal),
): number[] {
	const lying = chart.horizontal;
	const corner = Math.max(reach, 1);
	const others = chart.layers.flatMap((other) => {
		const beside = Math.abs(layer.groupOffset - other.groupOffset) >= (layer.groupWidth + other.groupWidth) / 2;
		if (other === layer || other.markIndex !== layer.markIndex || other.opacity <= 0 || !other.base || beside) return [];
		return [{ base: other.base, tops: topsOf(other, lying), index: placeIndex(other), share: overlap(layer, other) }];
	});
	const places = placesOf(layer, lying);
	return topsOf(layer, lying).map((top, i) => {
		const foot = layer.base?.[i] ?? 0;
		const rising = top > foot;
		let covered = 0;
		for (const { base, tops, index, share } of others) {
			const j = index.get(places[i]!);
			if (j === undefined) continue;
			const [otherTop, otherFoot] = [tops[j]!, base[j]!];
			if (Number.isNaN(otherTop) || otherTop === otherFoot || otherTop > otherFoot !== rising) continue;
			// Beyond this one, and not under it.
			if (rising !== otherTop + otherFoot > top + foot) continue;
			const near = 1 - Math.min(1, Math.abs(at(otherFoot) - at(top)) / corner);
			const tall = Math.min(1, Math.abs(at(otherTop) - at(otherFoot)) / corner);
			covered = Math.max(covered, share * near * tall);
		}
		return 1 - covered;
	});
}
