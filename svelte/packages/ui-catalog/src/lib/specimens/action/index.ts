import type { Specimen } from '../../specimen.ts';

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
];
