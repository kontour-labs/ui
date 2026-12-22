import type { Specimen } from '../../specimen.ts';

const tab: Specimen = { name: 'Tab', slug: 'tab', draw: 'Tab', role: 'tab', accessibleName: 'Departures', reportsDisabled: true, minimumTarget: true };
const documentTabs: Specimen = { name: 'DocumentTabs', slug: 'documenttabs', draw: 'DocumentTabs', role: 'tab', accessibleName: 'Timetable', reportsDisabled: true };

export const nav: Specimen[] = [
	tab,
	{ ...tab, name: 'Tab (selected)', slug: 'tab-selected', props: { selected: true } },
	{ ...tab, name: 'Tab (scrollable)', slug: 'tab-scrollable', props: { selected: true, scrollable: true } },
	documentTabs,
	{ ...documentTabs, name: 'DocumentTabs (overflowing)', slug: 'documenttabs-overflowing', props: { many: true }, accessibleName: 'Document 12' },
	{ name: 'Pagination', slug: 'pagination', draw: 'Pagination', role: 'button', accessibleName: 'Page 1', reportsDisabled: true, minimumTarget: true },
	{ name: 'Breadcrumbs', slug: 'breadcrumbs', draw: 'Breadcrumbs', role: 'button', accessibleName: 'Routes', minimumTarget: true },
];
