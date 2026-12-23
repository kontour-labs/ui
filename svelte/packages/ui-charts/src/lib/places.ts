import type { LocaleFormats } from '@kontour-labs/ui';
import { decode, encode, specOf, type ChartAxis } from './axis.ts';
import { axisOf, boxWords, stemSilentAt } from './description.ts';
import type { ChartStrings } from './generated/strings.ts';
import type { ChartModel } from './model.ts';
import { endAt, placeAxis, valueAxis, writeColumn, type ResolvedAxis, type ResolvedChart } from './resolve.ts';
import type { ChartSelectedValue, ChartSelection } from './selection.svelte.ts';

/** The place nearest a value across. */
export function nearestPlace(places: readonly number[], value: number): number | undefined {
	if (Number.isNaN(value)) return undefined;
	let best = places[0];
	for (const place of places) if (Math.abs(place - value) < Math.abs(best! - value)) best = place;
	return best;
}

/** What is at a place across: a category's by the band it falls in. */
export function decodePlace(place: number, axis: ChartAxis<unknown>, model: ChartModel): unknown {
	const { kind } = specOf(axis as ChartAxis<never>);
	if (Number.isNaN(place)) return undefined;
	if (kind !== 'category') return decode(kind, place);
	return model.xCategories[Math.min(model.xCategories.length - 1, Math.max(0, Math.round(place)))];
}

export function encodePlace(value: unknown, axis: ChartAxis<unknown>, model: ChartModel): number {
	const { kind } = specOf(axis as ChartAxis<never>);
	if (kind !== 'category') return encode(kind, value);
	const same = typeof value === 'object' ? JSON.stringify(value) : value;
	const index = model.xCategories.findIndex((it) => (typeof it === 'object' ? JSON.stringify(it) : it) === same);
	return index < 0 ? NaN : index;
}

/**
 * The first and last category that a range takes in. With `bands`, each whose band
 * it reaches into, and otherwise each whose place is inside it. `slack` is how far
 * past an edge is still on it, in the axis's units.
 */
export function takenIn(from: number, to: number, last: number, bands: boolean, slack: number): [first: number, last: number] | undefined {
	const first = bands ? Math.floor(from + slack - 0.5) + 1 : Math.ceil(from - slack);
	const end = bands ? Math.ceil(to - slack + 0.5) - 1 : Math.floor(to + slack);
	const [low, high] = [Math.max(0, first), Math.min(last, end)];
	return low <= high ? [low, high] : undefined;
}

/** What is at a place, for the tooltip. */
export function selectionAt(chart: ResolvedChart, place: number, x: unknown, strings: ChartStrings, formats: LocaleFormats): ChartSelection<unknown> {
	// A plain value is with the axis it is written on, to be written in step with the rest there.
	const read = chart.layers.flatMap((layer): { value: ChartSelectedValue; axis?: ResolvedAxis }[] => {
		const { across, up, values, series } = layer;
		if (layer.mark.kind === 'cell') {
			// Each cell of a heat map's column, named by its row.
			return [...across.keys()]
				.filter((i) => across[i] === place && !Number.isNaN(values[i]!))
				.map((i) => ({ value: { series: { name: chart.y.write(up[i]!) }, value: values[i]!, label: chart.cells!.write(values[i]!) } }));
		}
		const index = across.indexOf(place);
		const value = values[index];
		if (value === undefined || Number.isNaN(value) || stemSilentAt(chart, layer, index)) return [];
		const axis = axisOf(chart, layer);
		const top = endAt(layer, index);
		if (layer.box) return [{ value: { series, value, label: boxWords(layer, index, axis.write, strings, formats) } }];
		if (top !== undefined && top !== value) return [{ value: { series, value, label: strings.valueRange(axis.write(value), axis.write(top)) } }];
		return [{ value: { series, value, label: '' }, axis }];
	});
	// To as many digits as the one that needs most, or "2" would stand over "2.42".
	for (const axis of new Set(read.map((it) => it.axis))) {
		if (!axis) continue;
		const group = read.filter((it) => it.axis === axis);
		writeColumn(axis, group.map((it) => it.value.value)).forEach((label, i) => (group[i]!.value.label = label));
	}
	return { x, label: placeAxis(chart).write(place), values: read.map((it) => it.value) };
}

/**
 * What a stack comes to at a place, and nothing where its values make no one figure:
 * a stack of shares is the whole every time, and beside a line or another stack it
 * isn't clear what it would be the total of.
 */
export function totalAt(chart: ResolvedChart, place: number): string | undefined {
	const stacks = ({ kind, onEnd, floating, stacking }: ResolvedChart['layers'][number]['mark']) =>
		(kind === 'bar' || kind === 'area') && !onEnd && !floating && (stacking === 'stacked' || stacking === 'centred');
	const { layers } = chart;
	if (!layers.every(({ mark, markIndex }) => stacks(mark) && markIndex === layers[0]!.markIndex)) return undefined;
	const values = layers.map(({ across, values: all }) => all[across.indexOf(place)] ?? NaN).filter((it) => !Number.isNaN(it));
	if (values.length < 2) return undefined;
	return writeColumn(valueAxis(chart), [...values, values.reduce((sum, it) => sum + it, 0)]).at(-1);
}

/** The stretch of the axis that some places answer for: halfway to each neighbour. */
export function placeExtent(all: readonly number[], group: readonly number[]): [from: number, to: number] {
	const [first, last] = [all.indexOf(group[0]!), all.indexOf(group.at(-1)!)];
	const half = (i: number, j: number) => (all[i] === undefined || all[j] === undefined ? undefined : Math.abs(all[j] - all[i]) / 2);
	const before = half(first - 1, first) ?? half(first, first + 1) ?? 0.5;
	const after = half(last, last + 1) ?? half(last - 1, last) ?? 0.5;
	return [group[0]! - before, group.at(-1)! + after];
}
