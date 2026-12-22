import type { Specimen } from '../../specimen.ts';

export const nav: Specimen[] = [
	{ name: 'TopBar', slug: 'topbar', draw: 'TopBar', role: null },
	// Over a picture made to be hard: from pale to dark across the bar, so that the title and the back button meet both.
	{ name: 'TopBar (Hero)', slug: 'topbar-hero', draw: 'TopBar', props: { hero: true }, role: 'button', accessibleName: 'Back' },
];
