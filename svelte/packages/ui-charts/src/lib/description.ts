import type { LocaleFormats } from '@kontour-labs/ui';
import type { ChartStrings } from './generated/strings.ts';
import { isEmptyModel, type ChartModel } from './model.ts';
import { endAt, groupPlaces, placeAxis, spans, upAxis, valueAxis, type Layer, type ResolvedAxis, type ResolvedChart } from './resolve.ts';
import { sameSeries } from './series.ts';
import { trendOf } from './ticks.ts';

/**
 * The most places a screen reader goes through along a chart. Nobody goes through a
 * year of days one at a time, so past this they are said in ranges, each with the
 * least and the most of every series in it.
 */
export const maxAccessiblePlaces = 60;

const present = (value: number) => !Number.isNaN(value);
const named = (name: string) => name.trim() !== '';

/** What is said of a chart: what kind it is, how many series, what each axis spans, each series' least and most and which way it goes, and what its rules and regions are called. */
export function chartSummary(chart: ResolvedChart, strings: ChartStrings, formats: LocaleFormats, sentences: (parts: string[]) => string, label?: string): string {
	const { model } = chart;
	const parts = label?.trim() ? [label, kindOf(model, strings)] : [kindOf(model, strings)];
	if (isEmptyModel(model)) return sentences([...parts, strings.noData]);

	// Not one the legend has hidden.
	const count = model.series.filter((series) => named(series.name) && model.marks.some((mark) => mark.runs.some((run) => sameSeries(run.series, series)))).length;
	if (count > 1) parts.push(strings.seriesCount(formats.quantity(count)));

	// How high something is in a stream measures nothing.
	if (!chart.x.centred) parts.push(axisSentence(chart.x, chart, strings.horizontalAxis, strings));
	if (!chart.y.centred) parts.push(axisSentence(chart.y, chart, strings.verticalAxis, strings));
	if (chart.yEnd) parts.push(axisSentence(chart.yEnd, chart, strings.verticalAxis, strings));

	const { cells } = chart;
	if (cells) parts.push(strings.axisRange(strings.valueColumn, cells.write(cells.low), cells.write(cells.high)));
	for (const series of model.series) {
		const layers = chart.layers.filter((layer) => sameSeries(layer.series, series) && !isSilent(chart, layer));
		if (!layers.length || layers.some(({ mark }) => mark.kind === 'cell')) continue;
		// The most a range reaches is its top, and the least a box does is its lower whisker or an outlier.
		const values = layers
			.flatMap((layer) => [...layer.values, ...layer.values.map((_, index) => endAt(layer, index) ?? NaN), ...(layer.box ? [...layer.box.low, ...layer.box.high, ...layer.box.outliers.flat()] : [])])
			.filter(present);
		if (!values.length) continue;
		const axis = axisOf(chart, layers[0]);
		const [least, most] = [axis.write(Math.min(...values)), axis.write(Math.max(...values))];
		const direction = trendWords(values, strings);
		parts.push(named(series.name) ? strings.seriesSummary(series.name, least, most, direction) : strings.valuesSummary(least, most, direction));
	}
	// One with no label is decoration.
	for (const { label: name, x, y, onEnd } of chart.rules) {
		if (!name?.trim()) continue;
		const at = y !== undefined ? upAxis(chart, onEnd).write(y) : x !== undefined ? chart.x.write(x) : undefined;
		parts.push(at === undefined ? name : strings.seriesValue(name, at));
	}
	for (const { label: name, xStart, xEnd, yStart, yEnd, onEnd } of chart.regions) {
		if (!name?.trim()) continue;
		const span =
			xStart !== undefined || xEnd !== undefined
				? spanWords(chart.x, xStart, xEnd, strings)
				: yStart !== undefined || yEnd !== undefined
					? spanWords(upAxis(chart, onEnd), yStart, yEnd, strings)
					: undefined;
		parts.push(span === undefined ? name : strings.seriesValue(name, span));
	}
	return sentences(parts);
}

/** Which way values go, from the first to the last. */
export function trendWords(values: readonly number[], strings: ChartStrings): string {
	const trend = trendOf(values);
	return trend > 0 ? strings.trendRising : trend < 0 ? strings.trendFalling : strings.trendSteady;
}

/** What a layer's values are in the units of. */
export const axisOf = (chart: ResolvedChart, layer: Layer | undefined): ResolvedAxis =>
	chart.horizontal || !layer ? valueAxis(chart) : upAxis(chart, layer.mark.onEnd);

function spanWords(axis: ResolvedAxis, start: number | undefined, end: number | undefined, strings: ChartStrings): string {
	const [first, last] = axis.kind === 'category' ? [0, axis.ticks.at(-1) ?? 0] : [axis.low, axis.high];
	const [from, to] = [axis.write(start ?? first), axis.write(end ?? last)];
	return from === to ? from : strings.valueRange(from, to);
}

function axisSentence(axis: ResolvedAxis, chart: ResolvedChart, unnamed: string, strings: ChartStrings): string {
	const { places } = chart;
	const ends =
		axis.kind === 'category' ? [0, axis.ticks.at(-1) ?? 0] : axis === placeAxis(chart) && places.length ? [places[0]!, places.at(-1)!] : [axis.low, axis.high];
	return strings.axisRange(axis.title ?? unnamed, axis.write(ends[0]!), axis.write(ends[1]!));
}

/** What a chart of these marks is called: by the one kind it has. */
export function kindOf(model: ChartModel, strings: ChartStrings): string {
	const kinds = new Set(model.marks.map(({ kind }) => (kind === 'band' ? 'area' : kind)));
	const [only] = kinds;
	if (kinds.size !== 1) return strings.chart;
	const words: Partial<Record<typeof only & string, string>> = {
		line: strings.lineChart,
		area: strings.areaChart,
		bar: strings.barChart,
		point: strings.scatterChart,
		box: strings.boxPlot,
		cell: strings.heatMap,
	};
	return words[only!] ?? strings.chart;
}

/** A place along a chart, or several, and what is said of it. */
export interface PlaceDescription {
	places: number[];
	text: string;
}

export function placeDescriptions(chart: ResolvedChart, strings: ChartStrings, formats: LocaleFormats): PlaceDescription[] {
	const along = placeAxis(chart);
	return groupPlaces(chart.places, maxAccessiblePlaces).map((group) => {
		const label = group.length === 1 ? along.write(group[0]!) : strings.valueRange(along.write(group[0]!), along.write(group.at(-1)!));
		const said = chart.layers.flatMap((layer) => {
			const at = chart.horizontal ? layer.up : layer.across;
			const indices = group.flatMap((place) => [...at.keys()].filter((i) => at[i] === place && present(layer.values[i]!) && !stemSilentAt(chart, layer, i)));
			if (!indices.length) return [];
			const axis = axisOf(chart, layer);
			// A heat map's column, each cell by its row.
			if (layer.mark.kind === 'cell') return indices.map((i) => strings.seriesValue(chart.y.write(layer.up[i]!), (chart.cells?.write ?? axis.write)(layer.values[i]!)));
			const { box } = layer;
			let amount: string;
			if (box && indices.length === 1) amount = boxWords(layer, indices[0]!, axis.write, strings, formats);
			else {
				const least = Math.min(...indices.map((i) => (box ? box.low[i]! : layer.values[i]!)));
				const most = Math.max(...indices.map((i) => (box ? box.high[i]! : ((spans(layer) ? endAt(layer, i) : undefined) ?? layer.values[i]!))));
				amount = least === most ? axis.write(least) : strings.valueRange(axis.write(least), axis.write(most));
			}
			return [named(layer.series.name) ? strings.seriesValue(layer.series.name, amount) : amount];
		});
		return { places: group, text: strings.atPosition(label, formats.list(said, 'and')) };
	});
}

/** A box in a phrase: its median, its quartiles, the ends of its whiskers, and any outliers. */
export function boxWords({ box, base, up, values }: Layer, i: number, write: (value: number) => string, strings: ChartStrings, formats: LocaleFormats): string {
	if (!box) return write(values[i]!);
	const summary = strings.boxSummary(write(box.low[i]!), write((base ?? values)[i]!), write(values[i]!), write(up[i]!), write(box.high[i]!));
	const outliers = box.outliers[i] ?? [];
	if (!outliers.length) return summary;
	return formats.list([summary, strings.boxOutliers(formats.list(outliers.map(write), 'and'))], 'unit');
}

/**
 * Whether a stem says nothing new: each end is zero, or a value that another mark
 * at its place says. A dumbbell's two points say its ends, and an error bar over a
 * bar is said.
 */
export function stemSilentAt(chart: ResolvedChart, layer: Layer, i: number): boolean {
	if (layer.mark.kind !== 'stem') return false;
	const said = new Set([0]);
	for (const other of chart.layers) if (other !== layer) other.across.forEach((place, j) => place === layer.across[i] && said.add(other.values[j]!));
	const value = layer.values[i]!;
	return said.has(value) && said.has(endAt(layer, i) ?? value);
}

export const isSilent = (chart: ResolvedChart, layer: Layer): boolean => layer.mark.kind === 'stem' && layer.across.every((_, i) => stemSilentAt(chart, layer, i));
