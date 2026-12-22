import type { Specimen } from '../../specimen.ts';

export const text: Specimen[] = [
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
