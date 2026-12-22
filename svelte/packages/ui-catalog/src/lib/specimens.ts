/**
 * What every specimen is given. `rest` goes on the component, which is how the
 * contract proves that a caller's class and attributes arrive.
 */
export interface SpecimenProps {
	disabled?: boolean;
	onactivate?: () => void;
	class?: string;
	style?: string;
}

/**
 * One component as the contract suite and the screenshots see it: the same ones,
 * by the same names and with the same words, as Compose's `ComponentRegistry`,
 * so that a picture of one can be laid beside a picture of the other.
 *
 * Data alone, with the components named rather than imported, because the tests
 * read this and Playwright can't read a `.svelte` file.
 */
export interface Specimen {
	name: string;
	slug: string;
	/** Which of the components in `specimens/` draws it. */
	draw: string;
	props?: Record<string, unknown>;
	/** What it announces itself as, or `null` where it isn't a control. */
	role: 'button' | 'textbox' | 'progressbar' | null;
	/** The name a screen reader reads. */
	accessibleName?: string;
	reportsDisabled?: boolean;
	/** Whether the control has a finger's room of its own. */
	minimumTarget?: boolean;
}

const variants = ['primary', 'secondary', 'tertiary', 'accent', 'ghost', 'destructive', 'destructiveGhost'];

export const specimens: Specimen[] = [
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
	},
	{
		name: 'ListItem',
		slug: 'listitem',
		draw: 'ListItem',
		role: 'button',
		accessibleName: 'Perth Underground Platform 2',
		reportsDisabled: true,
		minimumTarget: true,
	},
	{ name: 'Spinner', slug: 'spinner', draw: 'Spinner', role: 'progressbar', accessibleName: 'Loading' },
	{ name: 'Surface', slug: 'surface', draw: 'Surface', role: null },
	{ name: 'Text', slug: 'text', draw: 'Text', role: null },
	{
		name: 'TextField',
		slug: 'textfield',
		draw: 'TextField',
		role: 'textbox',
		accessibleName: 'Origin',
		reportsDisabled: true,
		minimumTarget: true,
	},
	{
		name: 'TextField (error)',
		slug: 'textfield-error',
		draw: 'TextFieldError',
		role: 'textbox',
		accessibleName: 'Origin',
		reportsDisabled: true,
		minimumTarget: true,
	},
];
