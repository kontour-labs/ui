import type { LocaleFormats } from '@kontour-labs/ui';
import { axisOf, isSilent } from './description.ts';
import type { ChartStrings } from './generated/strings.ts';
import { endAt, placeAxis, type CellScale, type ResolvedChart } from './resolve.ts';
import { sameSeries, type ChartSeries } from './series.ts';

/** A chart as rows of written values. */
export interface ChartTable {
	placeTitle: string;
	/** Whether its places are numbers. */
	placeNumeric: boolean;
	columns: string[];
	rows: ChartTableRow[];
}

/** One place, and each column's value there, or nothing. */
export interface ChartTableRow {
	place: number;
	label: string;
	cells: string[];
}

/**
 * A row for each place and a column for each series, in the order they first
 * appear. One series drawn by two marks is one column. A box has a column for each
 * of its numbers.
 */
export function chartTable(chart: ResolvedChart, strings: ChartStrings, formats: LocaleFormats): ChartTable {
	const along = placeAxis(chart);
	const usual = { date: strings.dateColumn, instant: strings.dateColumn, category: strings.categoryColumn, number: strings.valueColumn };
	const placeTitle = along.title?.trim() ? along.title : usual[along.kind];
	if (chart.cells) return heatMapTable(chart, chart.cells, placeTitle);

	const heard = chart.layers.filter((layer) => !isSilent(chart, layer));
	const series = heard.map((layer) => layer.series).filter((it, index, all) => all.findIndex((other) => sameSeries(other, it)) === index);
	const columns = series.flatMap((one: ChartSeries): { title: string; cell: (place: number) => string }[] => {
		const layers = heard.filter((layer) => sameSeries(layer.series, one));
		const axis = axisOf(chart, layers[0]);
		const name = one.name.trim() ? one.name : undefined;
		const boxes = layers.find((layer) => layer.box);
		if (boxes?.box) {
			const { box, across, values, up, base } = boxes;
			const at = (read: (index: number) => string) => (place: number) => {
				const index = across.indexOf(place);
				return index < 0 || Number.isNaN(values[index]!) ? '' : read(index);
			};
			const numbers: [string, (index: number) => string][] = [
				[strings.lowColumn, (i) => axis.write(box.low[i]!)],
				[strings.lowerQuartileColumn, (i) => axis.write((base ?? values)[i]!)],
				[strings.medianColumn, (i) => axis.write(values[i]!)],
				[strings.upperQuartileColumn, (i) => axis.write(up[i]!)],
				[strings.highColumn, (i) => axis.write(box.high[i]!)],
				[strings.outliersColumn, (i) => formats.list((box.outliers[i] ?? []).map(axis.write), 'unit')],
			];
			return numbers.map(([title, read]) => ({ title: name ? strings.seriesColumn(name, title) : title, cell: at(read) }));
		}
		const cell = (place: number) => {
			const written = layers.flatMap((layer) =>
				(chart.horizontal ? layer.up : layer.across).flatMap((at, i) => {
					const value = layer.values[i]!;
					if (at !== place || Number.isNaN(value)) return [];
					const end = endAt(layer, i) ?? (chart.horizontal ? layer.acrossEnd : layer.upEnd)?.[i];
					return [end === undefined || Number.isNaN(end) || end === value ? axis.write(value) : strings.valueRange(axis.write(value), axis.write(end))];
				}),
			);
			// A scatter can have several points of one series at one place.
			return written.length > 1 ? formats.list(written, 'unit') : (written[0] ?? '');
		};
		return [{ title: name ?? axis.title ?? strings.valueColumn, cell }];
	});
	return {
		placeTitle,
		placeNumeric: along.kind === 'number',
		columns: columns.map((it) => it.title),
		rows: chart.places.map((place) => ({ place, label: along.write(place), cells: columns.map((it) => it.cell(place)) })),
	};
}

/** A column for each of its rows, whose names run across as its places run down. */
function heatMapTable(chart: ResolvedChart, scale: CellScale, placeTitle: string): ChartTable {
	const { across, up, values } = chart.layers.find(({ mark }) => mark.kind === 'cell')!;
	const rowsUp = [...new Set(up.filter((it) => !Number.isNaN(it)))].sort((a, b) => a - b);
	const cell = (place: number, row: number) => {
		const index = across.findIndex((it, i) => it === place && up[i] === row);
		return index < 0 || Number.isNaN(values[index]!) ? '' : scale.write(values[index]!);
	};
	return {
		placeTitle,
		placeNumeric: chart.x.kind === 'number',
		columns: rowsUp.map(chart.y.write),
		rows: chart.places.map((place) => ({ place, label: chart.x.write(place), cells: rowsUp.map((row) => cell(place, row)) })),
	};
}
