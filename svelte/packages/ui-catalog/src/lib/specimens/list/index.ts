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
	{ name: 'ReorderableItem', slug: 'reorderableitem', draw: 'ReorderableItem', role: null },
	{ name: 'ReorderableItem dragging', slug: 'reorderableitem-dragging', draw: 'ReorderableItem', props: { dragging: true }, role: null },
	{ name: 'PullToRefresh', slug: 'pulltorefresh', draw: 'PullToRefresh', role: null },
	{ name: 'SwipeToDismiss', slug: 'swipetodismiss', draw: 'SwipeToDismiss', role: null },
	{ name: 'SwipeToDismiss revealed', slug: 'swipetodismiss-revealed', draw: 'SwipeToDismiss', props: { revealed: true }, role: null },
];
