import type { Specimen } from '../../specimen.ts';

/** The states Compose has pictures of, which are of the working step and the measured one. */
const steps = (name: string, states: Record<string, Record<string, unknown>>): Specimen[] =>
	Object.entries(states).map(([state, props]) => ({
		name: state ? `${name} (${state})` : name,
		slug: state ? `${name.toLowerCase()}-${state}` : name.toLowerCase(),
		draw: name,
		props,
		role: 'progressbar',
		accessibleName: props.working || props.stepProgress ? 'Step 2 of 5, in progress' : 'Step 2 of 5',
	}));

export const indicators: Specimen[] = [
	{ name: 'LinearProgress', slug: 'linearprogress', draw: 'LinearProgress', role: 'progressbar', accessibleName: 'Uploading' },
	{ name: 'CircularProgress', slug: 'circularprogress', draw: 'CircularProgress', role: 'progressbar', accessibleName: 'Uploading' },
	...steps('StepProgress', { '': {}, working: { working: true }, measured: { stepProgress: 0.4 } }),
	...steps('CircularStepProgress', { '': {}, working: { working: true }, gapless: { gap: 0 }, measured: { stepProgress: 0.4 } }),
	{ name: 'Skeleton', slug: 'skeleton', draw: 'Skeleton', role: null },
	{ name: 'EmptyState', slug: 'emptystate', draw: 'EmptyState', role: 'status' },
	{ name: 'ErrorState', slug: 'errorstate', draw: 'ErrorState', role: 'button', accessibleName: 'Try again' },
	{ name: 'LoadingState', slug: 'loadingstate', draw: 'LoadingState', role: 'status' },
	{ name: 'Stat', slug: 'stat', draw: 'Stat', role: null },
	{
		name: 'PageIndicator',
		slug: 'pageindicator',
		draw: 'PageIndicator',
		role: 'radio',
		accessibleName: 'Page 1 of 5',
		reportsDisabled: true,
		minimumTarget: true,
	},
	{ name: 'Gauge', slug: 'gauge', draw: 'Gauge', role: 'meter', accessibleName: 'Battery' },
	{ name: 'Meter', slug: 'meter', draw: 'Meter', role: 'meter', accessibleName: 'Battery' },
];
