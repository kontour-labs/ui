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
];
