import type { Specimen } from '../../specimen.ts';

export const datetime: Specimen[] = [
	{
		name: 'TimePicker',
		slug: 'timepicker',
		draw: 'TimePicker',
		role: 'spinbutton',
		accessibleName: 'Hour',
		reportsDisabled: true,
		minimumTarget: true,
	},
	{
		name: 'WheelPicker',
		slug: 'wheelpicker',
		draw: 'WheelPicker',
		role: 'spinbutton',
		accessibleName: 'Platform',
		reportsDisabled: true,
		minimumTarget: true,
	},
	{
		name: 'TimeField',
		slug: 'timefield',
		draw: 'TimeField',
		role: 'button',
		accessibleName: 'Departure 8:31 am',
		reportsDisabled: true,
		minimumTarget: true,
	},
];
