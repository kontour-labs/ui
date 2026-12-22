import type { Specimen } from '../../specimen.ts';

// Compose's own aren't under its contract either: each is a window with
// something open in it, and what it holds is what has a role.
export const overlay: Specimen[] = [
	{ name: 'Popover', slug: 'popover', draw: 'Popover', role: null },
	{ name: 'Tooltip', slug: 'tooltip', draw: 'Tooltip', role: null },
];
