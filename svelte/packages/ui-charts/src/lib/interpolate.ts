import type { Region, Rule } from './model.ts';
import { placeAxis, spanOf, spans, upAxis, valueAxis, type Layer, type ResolvedAxis, type ResolvedChart } from './resolve.ts';
import { sameSeries } from './series.ts';
import { extentOf } from './ticks.ts';

/** Part of the way between two, or where it is going, if either is missing. */
export const lerp = (a: number, b: number, t: number): number => (Number.isNaN(a) || Number.isNaN(b) ? b : a + (b - a) * t);

const within = (value: number, low: number, high: number) => Math.min(high, Math.max(low, value));
const same = (one: Layer, other: Layer) => one.markIndex === other.markIndex && sameSeries(one.series, other.series) && one.mark.kind === other.mark.kind;

/** A value at each place, so that one series can be drawn as each of these in turn. */
const redrawable = new Set(['bar', 'line', 'area']);
const redrawn = (one: Layer, other: Layer) =>
	one.markIndex === other.markIndex && sameSeries(one.series, other.series) && one.mark.kind !== other.mark.kind && redrawable.has(one.mark.kind) && redrawable.has(other.mark.kind);

/**
 * A chart part of the way from one set of data to the next, for a frame.
 *
 * The axes' spans move, so that a value that stays put stays put while the
 * gridlines slide under it. Each series moves from where it was, a bar from its
 * old height and a line from its old line read at the new places. One that wasn't
 * there rises from its baseline, and one that has gone goes back down to it,
 * fading. A chart appearing is the same, from `collapsed`.
 *
 * Points and rectangles have no baseline. They are matched by their order, and a
 * series of them that wasn't there fades in.
 */
export function interpolate(start: ResolvedChart, to: ResolvedChart, fraction: number): ResolvedChart {
	if (fraction >= 1) return to;
	const t = fraction;
	const from = inUnitsOf(start, to);
	const x = blendAxis(from.x, to.x, t);
	const y = blendAxis(from.y, to.y, t);
	// Arriving, the end axis is there at once with its series rising up it. Leaving,
	// its series go down the scale they were on.
	const yEnd = to.yEnd && from.yEnd ? blendAxis(from.yEnd, to.yEnd, t) : (to.yEnd ?? from.yEnd);
	// A place along a continuous axis can be seen going as it slides. A category's is only its order.
	const sliding = placeAxis(to).kind !== 'category' && placeAxis(from).kind === placeAxis(to).kind;
	const axisNow = (layer: Layer) => (to.horizontal ? x : layer.mark.onEnd ? (yEnd ?? y) : y);
	const axisIn = (chart: ResolvedChart, layer: Layer) => (chart.horizontal ? chart.x : upAxis(chart, layer.mark.onEnd));
	const blend = (one: Layer, other: Layer) => blendLayer(one, other, t, to.horizontal, sliding);

	const arriving = to.layers.map((layer) => {
		const previous = from.layers.find((it) => same(it, layer));
		const before = previous ? undefined : from.layers.find((it) => redrawn(it, layer));
		if (before) {
			// Drawn the new way from where the old way had it, over the old as that fades
			// out. A stack from a line fades in where it will stand.
			const moved = !before.base && stacked(layer) ? heldOn(layer, axisIn(to, layer), axisNow(layer), to.horizontal) : blend(reshaped(before, layer, to), layer);
			return { ...moved, opacity: before.opacity * fraction };
		}
		const origin = previous ?? collapsedLayer(layer, to);
		// Shown again before it had finished leaving, it comes back from as faint as it was.
		return { ...blend(origin, layer), opacity: origin.opacity + (1 - origin.opacity) * fraction };
	});
	const leaving = from.layers
		.filter((old) => !to.layers.some((it) => same(it, old)))
		.map((old) => {
			const after = to.layers.find((it) => redrawn(it, old));
			const moved = !after
				? blend(old, collapsedLayer(old, to))
				: !after.base && stacked(old)
					? heldOn(old, axisIn(from, old), axisNow(old), to.horizontal)
					: blend(old, reshaped(after, old, to));
			return { ...moved, opacity: old.opacity * (1 - fraction) };
		});

	// These move with the axes they are on, or a new average would be drawn off the
	// plot until the axis had grown to it.
	const end = (a: number | undefined, b: number | undefined) => (a === undefined || b === undefined ? b : lerp(a, b, t));
	const matching = <T extends Rule | Region>(old: T | undefined, it: T) => (old && old.label === it.label && !old.onEnd === !it.onEnd ? old : undefined);
	const rules = to.rules.map((rule, index) => {
		const old = matching(from.rules[index], rule);
		return old ? { ...rule, x: end(old.x, rule.x), y: end(old.y, rule.y) } : rule;
	});
	const regions = to.regions.map((region, index) => {
		const old = matching(from.regions[index], region);
		if (!old) return region;
		return { ...region, xStart: end(old.xStart, region.xStart), xEnd: end(old.xEnd, region.xEnd), yStart: end(old.yStart, region.yStart), yEnd: end(old.yEnd, region.yEnd) };
	});
	return { ...to, x, y, yEnd, layers: [...leaving, ...arriving], rules, regions, step: sliding ? lerp(from.step, to.step, t) : to.step };
}

/** Whether there is nothing in it: a chart whose data hasn't come yet. */
export const isEmpty = (chart: ResolvedChart): boolean => chart.layers.every((layer) => !layer.across.length);

/** A chart with everything at its baseline, to rise from. A stack rises as one, every part of it from the stack's foot. */
export const collapsed = (chart: ResolvedChart): ResolvedChart => ({ ...chart, layers: chart.layers.map((layer) => collapsedLayer(layer, chart, true)) });

/** Whether it stands on the parts under it. A stream is stacked too, and swells out of its middle instead. */
function stacked({ mark: { kind, stacking, floating } }: Layer): boolean {
	return (kind === 'bar' || kind === 'area') && !floating && (stacking === 'stacked' || stacking === 'normalised' || (kind === 'bar' && stacking === 'centred'));
}

/**
 * A series at its baseline. Part of a stack goes to its own foot unless the whole
 * stack is going: turned on in the middle of one, it opens in its place as the
 * parts above move up to make room.
 */
function collapsedLayer(layer: Layer, chart: ResolvedChart, wholeStack = false): Layer {
	const axis = chart.horizontal ? chart.x : upAxis(chart, layer.mark.onEnd);
	const { kind, stacking } = layer.mark;
	const lying = chart.horizontal && kind === 'bar';
	const at = (values: number[]) => (lying ? { across: values } : { up: values });
	const all = (value: number) => layer.across.map(() => value);
	if (wholeStack && stacked(layer)) {
		const foot = within(0, axis.low, Math.max(axis.low, axis.high));
		return { ...layer, ...at(all(foot)), base: all(foot) };
	}
	if (kind === 'area' && stacking === 'centred') return { ...layer, up: all(0), base: all(0) };
	switch (kind) {
		case 'box': {
			// It opens out from its median.
			const median = layer.values;
			return { ...layer, up: median, base: median, box: layer.box && { ...layer.box, low: median, median, high: median } };
		}
		case 'cell': {
			const palest = extentOf(layer.values)[0] || 0;
			return { ...layer, values: layer.values.map((value) => (Number.isNaN(value) ? NaN : palest)) };
		}
		case 'point':
		case 'rectangle':
			return { ...layer, opacity: 0 };
		default:
			return { ...layer, ...at(layer.base ?? all(axis.low)) };
	}
}

const blendAxis = (from: ResolvedAxis, to: ResolvedAxis, t: number): ResolvedAxis =>
	from.kind !== to.kind || to.kind === 'category' ? to : { ...to, low: lerp(from.low, to.low, t), high: lerp(from.high, to.high, t) };

const firstHalf = (t: number) => within(t * 2, 0, 1);
const secondHalf = (t: number) => within(t * 2 - 1, 0, 1);

function blendLayer(from: Layer, to: Layer, t: number, horizontal: boolean, sliding: boolean): Layer {
	const group = (by: number) => ({ groupWidth: lerp(from.groupWidth, to.groupWidth, by), groupOffset: lerp(from.groupOffset, to.groupOffset, by) });
	switch (to.mark.kind) {
		case 'line':
		case 'area':
		case 'band': {
			// The old line read at the new places, so that one of 12 points becomes one of 30 with nothing jumping.
			const up = to.up.map((value, i) => lerp(sampleAt(from.across, from.up, to.across[i]!), value, t));
			const base = to.base?.map((value, i) => lerp(from.base ? sampleAt(from.across, from.base, to.across[i]!) : value, value, t));
			return { ...to, up, base };
		}
		case 'bar': {
			// Into a stack from side by side, each part rises to its place first and then
			// they close up into one bar. Out of one, they part first and then come down.
			// Both at once, every part would hang in the air over the one it is to stand on.
			const regroups = stacked(from) !== stacked(to) && (from.groupWidth !== to.groupWidth || from.groupOffset !== to.groupOffset);
			const [up, across] = !regroups ? [t, t] : stacked(to) ? [firstHalf(t), secondHalf(t)] : [secondHalf(t), firstHalf(t)];
			return { ...blendByPlace(from, to, up, horizontal, sliding), ...group(across) };
		}
		case 'stem':
			return blendByPlace(from, to, t, false, false);
		case 'box': {
			const moved = blendByPlace(from, to, t, false, false);
			if (!to.box) return moved;
			const matches = to.across.map((place) => from.across.indexOf(place));
			const blend = (old: readonly number[] | undefined, now: readonly number[]) => now.map((value, i) => lerp(matches[i]! >= 0 && old ? old[matches[i]!]! : to.values[i]!, value, t));
			const median = blend(from.values, to.values);
			// The outliers are the new ones, which have nowhere to come from.
			return { ...moved, values: median, box: { low: blend(from.box?.low, to.box.low), median, high: blend(from.box?.high, to.box.high), outliers: to.box.outliers }, ...group(t) };
		}
		case 'cell': {
			// Its shade moves, and it doesn't.
			const old = new Map(from.values.map((value, i) => [`${from.across[i]} ${from.up[i]}`, value]));
			return { ...to, values: to.values.map((value, i) => lerp(old.get(`${to.across[i]} ${to.up[i]}`) ?? value, value, t)) };
		}
		default: {
			const moved = (old: readonly number[] | undefined, now: readonly number[]) => now.map((value, i) => (old && i < old.length ? lerp(old[i]!, value, t) : value));
			return { ...to, across: moved(from.across, to.across), up: moved(from.up, to.up), acrossEnd: to.acrossEnd && moved(from.acrossEnd, to.acrossEnd), upEnd: to.upEnd && moved(from.upEnd, to.upEnd) };
		}
	}
}

/**
 * Each value from the one at the same place: the bar for March becomes the bar for
 * March, top and foot. One with nothing to come from grows from its foot, or its
 * stack's. With `keepGone`, along an axis that slides, one that isn't there any
 * more goes down to its foot.
 */
function blendByPlace(from: Layer, to: Layer, t: number, lying: boolean, keepGone: boolean): Layer {
	const [places, tops] = lying ? [to.up, to.across] : [to.across, to.up];
	const [oldPlaces, oldTops] = lying ? [from.up, from.across] : [from.across, from.up];
	const oldAt = new Map<number, number>();
	oldPlaces.forEach((place, index) => oldAt.has(place) || oldAt.set(place, index));
	const stackFoot = stacked(to) ? 0 : undefined;
	const blended = tops.map((value, i) => {
		const match = oldAt.get(places[i]!);
		return lerp(match !== undefined ? oldTops[match]! : (stackFoot ?? to.base?.[i] ?? 0), value, t);
	});
	const base = to.base?.map((value, i) => {
		const match = oldAt.get(places[i]!);
		return lerp(match !== undefined ? (from.base?.[match] ?? value) : (stackFoot ?? value), value, t);
	});
	const finish = (values: number[], at: number[], rest: Partial<Layer>): Layer => ({ ...to, ...(lying ? { across: values, up: at } : { across: at, up: values }), ...rest });
	// Only for bars of a value each. A range has its ends kept beside it.
	if (!keepGone || spans(to) || to.acrossEnd || to.upEnd) return finish(blended, places, { base });
	const here = new Set(places);
	const gone = [...oldPlaces.keys()].filter((index) => !Number.isNaN(oldTops[index]!) && !here.has(oldPlaces[index]!));
	const foot = (index: number) => stackFoot ?? from.base?.[index] ?? 0;
	return finish([...blended, ...gone.map((i) => lerp(oldTops[i]!, foot(i), t))], [...places, ...gone.map((i) => oldPlaces[i]!)], {
		base: [...(base ?? places.map(() => 0)), ...gone.map((i) => lerp(from.base?.[i] ?? 0, foot(i), t))],
		values: [...to.values, ...gone.map((i) => from.values[i]!)],
	});
}

/**
 * A series' values as another kind of mark has them, for a move between the two.
 * A bar or an area from a line, which has no foot, keeps the height it is going to
 * have, and stands where the line was.
 */
function reshaped(source: Layer, shape: Layer, { horizontal }: ResolvedChart): Layer {
	const [sourcePlaces, sourceValues] = horizontal ? [source.up, source.across] : [source.across, source.up];
	const [places, shapeValues] = horizontal ? [shape.up, shape.across] : [shape.across, shape.up];
	const values = places.map((place) => sampleAt(sourcePlaces, sourceValues, place));
	const base = shape.base?.map((foot, i) => (source.base ? sampleAt(sourcePlaces, source.base, places[i]!) : values[i]! - (shapeValues[i]! - foot)));
	return { ...shape, ...(horizontal ? { across: values } : { up: values }), base };
}

/**
 * A series where it is on the plot, while its axis moves under it. A stack fading
 * out as the axis shrinks to a line's range would otherwise grow out of the top.
 */
function heldOn(layer: Layer, axis: ResolvedAxis, now: ResolvedAxis, horizontal: boolean): Layer {
	const held = (values: number[]) => values.map((value) => now.low + ((value - axis.low) / spanOf(axis)) * spanOf(now));
	return { ...layer, ...(horizontal ? { across: held(layer.across) } : { up: held(layer.up) }), base: layer.base && held(layer.base) };
}

/**
 * The old chart in the new one's units, where one is shares and the other isn't.
 * Everything keeps its place on the plot, and the axis is the new one from the
 * first frame. Blended across, its span would go from thousands to one, with every
 * new label in a heap at the foot of the plot until the last.
 */
function inUnitsOf(from: ResolvedChart, to: ResolvedChart): ResolvedChart {
	if (inShares(from) === inShares(to) || isEmpty(from) || isEmpty(to)) return from;
	const [old, now] = [valueAxis(from), valueAxis(to)];
	const moved = (value: number) => now.low + ((value - old.low) / spanOf(old)) * spanOf(now);
	const end = (value: number | undefined) => (value === undefined ? undefined : moved(value));
	const { horizontal } = from;
	return {
		...from,
		...(horizontal ? { x: now } : { y: now }),
		layers: from.layers.map((layer) =>
			layer.mark.onEnd ? layer : { ...layer, ...(horizontal ? { across: layer.across.map(moved) } : { up: layer.up.map(moved) }), base: layer.base?.map(moved) },
		),
		rules: from.rules.map((rule) => (rule.onEnd ? rule : { ...rule, ...(horizontal ? { x: end(rule.x) } : { y: end(rule.y) }) })),
		regions: from.regions.map((region) =>
			region.onEnd ? region : { ...region, ...(horizontal ? { xStart: end(region.xStart), xEnd: end(region.xEnd) } : { yStart: end(region.yStart), yEnd: end(region.yEnd) }) },
		),
	};
}

/** Whether its start axis is in shares of each place's whole. */
export const inShares = (chart: ResolvedChart): boolean =>
	chart.layers.some(({ mark }) => !mark.onEnd && mark.stacking === 'normalised' && (mark.kind === 'bar' || mark.kind === 'area'));

/** The value of a line at a place, held flat beyond its ends. */
export function sampleAt(places: readonly number[], values: readonly number[], place: number): number {
	if (!places.length) return NaN;
	if (place <= places[0]!) return values[0]!;
	if (place >= places.at(-1)!) return values.at(-1)!;
	let [low, high] = [0, places.length - 1];
	while (high - low > 1) {
		const middle = (low + high) >> 1;
		if (places[middle]! <= place) low = middle;
		else high = middle;
	}
	const [a, b, span] = [values[low]!, values[high]!, places[high]! - places[low]!];
	if (span <= 0) return a;
	if (Number.isNaN(a) || Number.isNaN(b)) return place - places[low]! < places[high]! - place ? a : b;
	return a + ((b - a) * (place - places[low]!)) / span;
}
