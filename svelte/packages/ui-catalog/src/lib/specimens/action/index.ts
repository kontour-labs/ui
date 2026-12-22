import type { Specimen } from '../../specimen.ts';

/** A control that is one button, which most of these are. */
const button = (name: string, accessibleName: string, more: Partial<Specimen> = {}): Specimen => ({
	name,
	slug: name.toLowerCase(),
	draw: name,
	role: 'button',
	accessibleName,
	reportsDisabled: true,
	minimumTarget: true,
	...more,
});

const variants = ['primary', 'secondary', 'tertiary', 'accent', 'ghost', 'destructive', 'destructiveGhost'];

export const action: Specimen[] = [
	...variants.map(
		(variant): Specimen => ({
			name: `Button (${variant})`,
			slug: `button-${variant.toLowerCase()}`,
			draw: 'Button',
			props: { variant },
			role: 'button',
			accessibleName: 'Label',
			reportsDisabled: true,
			minimumTarget: true,
		}),
	),
	...['xSmall', 'small', 'large', 'xLarge'].map(
		(size): Specimen => ({
			name: `Button (${size})`,
			slug: `button-${size.toLowerCase()}`,
			draw: 'Button',
			props: { size },
			role: 'button',
			accessibleName: 'Label',
			reportsDisabled: true,
			minimumTarget: true,
		}),
	),
	{
		name: 'Button (loading)',
		slug: 'button-loading',
		draw: 'ButtonLoading',
		role: 'button',
		accessibleName: 'Label Loading',
		refuses: true,
	},
	button('IconButton', 'Favourite'),
	button('IconToggleButton', 'Favourite', { role: 'checkbox' }),
	button('IconToggleButton', 'Favourite', {
		name: 'IconToggleButton (checked)',
		slug: 'icontogglebutton-checked',
		props: { checked: true },
		role: 'checkbox',
	}),
	// Their room for a finger is past their edges, and here that is past the edge of the page. action.spec.ts asks.
	button('TextButton', 'Forgot your password?', { minimumTarget: false }),
	button('TextIconButton', 'About this stop', { minimumTarget: false }),
	button('SplitButton', 'Save'),
	// What the rules are asked of is one of its buttons. The finger's room is the group's.
	button('ButtonGroup', 'Zoom out', { minimumTarget: false }),
	button('VerticalButtonGroup', 'Zoom out', { minimumTarget: false }),
	button('FloatingActionButton', 'Add'),
	button('ExtendedFloatingActionButton', 'Add stop'),
	button('FabMenu', 'Add'),
	...['vertical', 'horizontal', 'fan'].map(
		(layout): Specimen => ({ name: `FabMenu (${layout})`, slug: `fabmenu-${layout}`, draw: 'FabMenuOpen', props: { layout }, role: null }),
	),
	button('Toolbar', 'Map layers', { minimumTarget: false }),
	button('VerticalToolbar', 'Map layers', { minimumTarget: false }),
];
