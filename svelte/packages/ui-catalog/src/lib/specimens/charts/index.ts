import type { Specimen } from '../../specimen.ts';

const shows = ['annotated', 'end-axis', 'ranges', 'dumbbells', 'boxes', 'stream', 'heatmap', 'pyramid'];

export const charts: Specimen[] = [
	// Its places are its controls, and the first stands for the rest.
	{ name: 'Chart', slug: 'chart', draw: 'Chart', role: 'option', accessibleName: 'Jul: Route 950, 620 and Route 951, 380', reportsDisabled: true },
	...shows.map((it): Specimen => ({ name: `Chart ${it}`, slug: `chart-${it}`, draw: 'Chart', props: { shows: it }, role: null })),
	{ name: 'SectorChart', slug: 'sectorchart', draw: 'SectorChart', role: 'option', accessibleName: 'Rent, 45%', reportsDisabled: true },
	{ name: 'Sparkline', slug: 'sparkline', draw: 'Sparkline', role: null },
	{ name: 'ChartDataTable', slug: 'chartdatatable', draw: 'ChartDataTable', role: null },
];
