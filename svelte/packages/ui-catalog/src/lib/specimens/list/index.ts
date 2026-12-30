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
	// Rows that open have no role: a `<summary>` has none of its own that every browser agrees on. `list.spec.ts` presses them.
	{ name: 'DisclosureListItem', slug: 'disclosurelistitem', draw: 'DisclosureListItem', role: null },
	{ name: 'DisclosureListItem expanded', slug: 'disclosurelistitem-expanded', draw: 'DisclosureListItem', props: { expanded: true }, role: null },
	{ name: 'ExpandingListItem', slug: 'expandinglistitem', draw: 'ExpandingListItem', role: null },
	{ name: 'ExpandingListItem expanded', slug: 'expandinglistitem-expanded', draw: 'ExpandingListItem', props: { expanded: true }, role: null },
	{ name: 'IndexScroller', slug: 'indexscroller', draw: 'IndexScroller', role: 'slider', accessibleName: 'Section index', reportsDisabled: true },
	{ name: 'ListSection', slug: 'listsection', draw: 'ListSection', role: null },
	{ name: 'ListSection without rows', slug: 'listsection-without rows', draw: 'ListSectionWithoutRows', role: null },
	{ name: 'ScrollArrows', slug: 'scrollarrows', draw: 'ScrollArrows', role: null },
	{ name: 'Scrollbar', slug: 'scrollbar', draw: 'Scrollbar', role: null },
	{
		name: 'SplitListItem',
		slug: 'splitlistitem',
		draw: 'SplitListItem',
		role: 'button',
		accessibleName: 'Perth Underground',
		reportsDisabled: true,
		minimumTarget: true,
	},
	{ name: 'SplitListItem square', slug: 'splitlistitem-square', draw: 'SplitListItemSquare', role: 'button', accessibleName: 'Save', minimumTarget: true },
	{ name: 'TextFieldListItem', slug: 'textfieldlistitem', draw: 'TextFieldListItem', role: 'textbox', accessibleName: 'Name', reportsDisabled: true },
];
