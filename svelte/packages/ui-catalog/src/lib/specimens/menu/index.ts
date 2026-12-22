import type { Specimen } from '../../specimen.ts';

const row = (name: string, accessibleName: string): Specimen => ({
	name,
	slug: name.toLowerCase(),
	draw: name,
	role: 'button',
	accessibleName,
	reportsDisabled: true,
	minimumTarget: true,
});

export const menu: Specimen[] = [
	// Its window is as tall as Compose's, which larger type outgrows.
	{ ...row('DropdownMenu', 'Share'), role: 'menuitem' },
	// A menu's parts, out of a menu, where each is a button.
	row('MenuItem', 'Rename'),
	row('SubMenu', 'Sort by'),
	row('MenuActionRow', 'Copy'),
];
