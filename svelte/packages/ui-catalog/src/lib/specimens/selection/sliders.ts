import type { Specimen } from '../../specimen.ts';

/** What is dragged along a track or round a dial, and the pickers made of them. */
export const sliders: Specimen[] = [
	{
		name: 'Slider',
		slug: 'slider',
		draw: 'Slider',
		role: 'slider',
		accessibleName: 'Level',
		reportsDisabled: true,
		minimumTarget: true,
	},
	{
		name: 'Slider (stepped)',
		slug: 'slider-stepped',
		draw: 'Slider',
		props: { steps: 4, minorTicks: 1 },
		role: 'slider',
		accessibleName: 'Level',
	},
	{
		name: 'Slider (disabled)',
		slug: 'slider-disabled',
		draw: 'SliderDisabled',
		role: 'slider',
		accessibleName: 'Level',
	},
	{
		name: 'RangeSlider',
		slug: 'rangeslider',
		draw: 'RangeSlider',
		role: 'group',
		accessibleName: 'Between',
	},
	{
		name: 'RangeSlider (stepped)',
		slug: 'rangeslider-stepped',
		draw: 'RangeSlider',
		props: { steps: 4, minorTicks: 1 },
		role: 'group',
		accessibleName: 'Between',
	},
];
