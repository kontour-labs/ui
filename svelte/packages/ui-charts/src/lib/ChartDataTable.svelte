<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { ChartAxis } from './axis.ts';
	import type { ChartStrings } from './generated/strings.ts';
	import type { ChartMark } from './marks.ts';

	export interface ChartDataTableProps<X, Y> extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** The chart's axis across. */
		xAxis: ChartAxis<X>;
		/** The chart's axis up. */
		yAxis: ChartAxis<Y>;
		/** The chart's marks, the same ones. */
		marks: readonly ChartMark<NoInfer<X>, NoInfer<Y>>[];
		/** The chart's second axis up, for what is in `onEndAxis([…])`. */
		endYAxis?: ChartAxis<NoInfer<Y>>;
		/** Whether every second row has a ground of its own. */
		striped?: boolean;
		/** What it is a table of, for a screen reader: the chart's own. */
		'aria-label'?: string;
		/** Words of its own, over those of `provideChartStrings`. */
		strings?: Partial<ChartStrings>;
	}
</script>

<script lang="ts" generics="X, Y">
	import { Table, useTheme } from '@kontour-labs/ui';
	import { chartTable, type ChartTableRow } from './data-table.ts';
	import { ChartRecorder } from './model.ts';
	import { resolveChart } from './resolve.ts';
	import { chartStrings } from './strings.ts';

	let { xAxis, yAxis, marks, endYAxis, striped = false, strings: ownStrings, ...rest }: ChartDataTableProps<X, Y> = $props();

	const theme = useTheme();
	const provided = chartStrings();
	const table = $derived.by(() => {
		const recorder = new ChartRecorder(xAxis, yAxis, endYAxis);
		for (const mark of marks) mark(recorder);
		return chartTable(resolveChart(recorder.build(), xAxis, yAxis, theme.formats, endYAxis), { ...provided(), ...ownStrings }, theme.formats);
	});
	const columns = $derived([
		{ key: 'place', title: table.placeTitle, numeric: table.placeNumeric, text: (row: ChartTableRow) => row.label },
		...table.columns.map((title, index) => ({ key: String(index), title, numeric: true, text: (row: ChartTableRow) => row.cells[index] ?? '' })),
	]);
</script>

<!--
@component
A `Chart`'s numbers as a table: the same axes and the same marks, with a row for each
place along it and a column for each series.

```svelte
<Chart {xAxis} {yAxis} {marks} />
<ChartDataTable {xAxis} {yAxis} {marks} />
```

For a reader who is comparing two values exactly, or whose screen reader is better at
a table than at a picture. Every value is written as the chart writes it.
-->
<Table {...rest} {striped} {columns} items={table.rows} key={(row) => row.place} />
