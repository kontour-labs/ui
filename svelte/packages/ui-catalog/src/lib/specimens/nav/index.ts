import type { Specimen } from '../../specimen.ts';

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
];
