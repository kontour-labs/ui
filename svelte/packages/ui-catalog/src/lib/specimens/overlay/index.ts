import type { Specimen } from '../../specimen.ts';

// Compose's own aren't under its contract either: each is a window with
// something open in it, and what it holds is what has a role.
export const overlay: Specimen[] = [
	// Asked of its first command. Enter there is the field's, which is where the keyboard is.
	{ name: 'CommandPalette', slug: 'commandpalette', draw: 'CommandPalette', role: 'option', accessibleName: 'Plan a trip', minimumTarget: true },
	{ name: 'Modifier.coachmark', slug: 'modifier-coachmark', draw: 'Coachmark', role: null },
	{ name: 'Popover', slug: 'popover', draw: 'Popover', role: null },
	{ name: 'Tooltip', slug: 'tooltip', draw: 'Tooltip', role: null },
];
