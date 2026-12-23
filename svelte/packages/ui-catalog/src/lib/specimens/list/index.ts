import type { Specimen } from '../../specimen.ts';

export const list: Specimen[] = [
	{
		name: 'ListItem',
		slug: 'listitem',
		draw: 'ListItem',
		role: 'button',
		accessibleName: 'Perth Underground Platform 2',
		reportsDisabled: true,
		minimumTarget: true,
	},
	{ name: 'PullToRefresh', slug: 'pulltorefresh', draw: 'PullToRefresh', role: null },
	{ name: 'SwipeToDismiss', slug: 'swipetodismiss', draw: 'SwipeToDismiss', role: null },
	{ name: 'SwipeToDismiss revealed', slug: 'swipetodismiss-revealed', draw: 'SwipeToDismiss', props: { revealed: true }, role: null },
];
