import type { Specimen } from '../../specimen.ts';

const tab: Specimen = { name: 'Tab', slug: 'tab', draw: 'Tab', role: 'tab', accessibleName: 'Departures', reportsDisabled: true, minimumTarget: true };
const documentTabs: Specimen = { name: 'DocumentTabs', slug: 'documenttabs', draw: 'DocumentTabs', role: 'tab', accessibleName: 'Timetable', reportsDisabled: true };
// The current destination is the one that is worked. Compose's is a tab there,
// and here a destination is what it does: a link, or in these a button.
const plan = { role: 'button', accessibleName: 'Plan', reportsDisabled: true, minimumTarget: true } as const;

export const nav: Specimen[] = [
	{ name: 'NavBar', slug: 'navbar', draw: 'NavBar', ...plan },
	{ name: 'NavBar labels', slug: 'navbar-labels', draw: 'NavBar', props: { showLabels: true }, ...plan },
	{ name: 'NavBar docked', slug: 'navbar-docked', draw: 'NavBar', props: { barStyle: 'docked' }, ...plan },
	{ name: 'NavRail', slug: 'navrail', draw: 'NavRail', ...plan },
	{ name: 'NavRail expanded', slug: 'navrail-expanded', draw: 'NavRail', props: { expanded: true }, ...plan },
	{ name: 'NavScope', slug: 'navscope', draw: 'NavScope', role: 'button', accessibleName: 'Lines', reportsDisabled: true, minimumTarget: true },
	tab,
	{ ...tab, name: 'Tab (selected)', slug: 'tab-selected', props: { selected: true } },
	{ ...tab, name: 'Tab (scrollable)', slug: 'tab-scrollable', props: { selected: true, scrollable: true } },
	documentTabs,
	{ ...documentTabs, name: 'DocumentTabs (overflowing)', slug: 'documenttabs-overflowing', props: { many: true }, accessibleName: 'Document 12' },
	{ name: 'Pagination', slug: 'pagination', draw: 'Pagination', role: 'button', accessibleName: 'Page 1', reportsDisabled: true, minimumTarget: true },
	{ name: 'Breadcrumbs', slug: 'breadcrumbs', draw: 'Breadcrumbs', role: 'button', accessibleName: 'Routes', minimumTarget: true },
	{ name: 'TopBar', slug: 'topbar', draw: 'TopBar', role: null },
	// Over a picture made to be hard: from pale to dark across the bar, so that the title and the back button meet both.
	{ name: 'TopBar (Hero)', slug: 'topbar-hero', draw: 'TopBar', props: { hero: true }, role: 'button', accessibleName: 'Back' },
];
