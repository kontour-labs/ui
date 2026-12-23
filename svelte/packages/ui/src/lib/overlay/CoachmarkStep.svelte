<script lang="ts" module>
	import type { IconSource } from '../icons/icon-data.ts';
	import type { Tone } from '../theme/tone.ts';
	import type { CoachmarkTour } from './coachmark-tour.svelte.ts';

	export interface CoachmarkStepProps {
		tour: CoachmarkTour;
		/** Which of the tour's steps this is. */
		id: string;
		title: string;
		message: string;
		icon?: IconSource;
		tone?: Tone;
		/** Off, the tour goes past it. */
		enabled?: boolean;
	}
</script>

<script lang="ts">
	import { untrack } from 'svelte';
	import { registerStep, TourStep } from './coachmark-tour.svelte.ts';

	let { tour, id, title, message, icon, tone = 'accent', enabled = true }: CoachmarkStepProps = $props();

	let marker = $state.raw<HTMLElement>();
	const words = $derived({ id, title, message, icon, tone });
	const step = $derived(marker && new TourStep(marker, untrack(() => words)));
	$effect.pre(() => {
		if (step) step.words = words;
	});
	$effect(() => {
		void id;
		if (step && enabled) return registerStep(tour, step);
	});
</script>

<!--
@component
A step of a tour that points at nothing: a card in the middle of the dimmed page, for
a welcome, a word between two pages, or a last "that's it".

```svelte
<CoachmarkStep {tour} id="welcome" title="Welcome aboard" message="A quick look at the three buttons you will use most." />
```

It draws nothing where it is written, which is anywhere on the page its step belongs
to, or above the pages for one that belongs to none. For a control, there is
`{@attach coachmarkStep(tour, …)}`.
-->
<span bind:this={marker} hidden></span>
