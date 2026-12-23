<!--
A tour across two pages, one of them longer than the window: what a box in a page
can't show. `?steps=` is its order, and `?fade`, `?dismissible`, `?skip` and
`?skip=<step>` set it. `?dir=rtl` turns it round.
-->
<script lang="ts">
	import { goto } from '$app/navigation';
	import { page } from '$app/state';
	import { Button, CoachmarkSkip, CoachmarkStep, coachmarkStep, CoachmarkTour, ModalBottomSheet, Text } from '@kontour-labs/ui';
	import { setContext, untrack } from 'svelte';

	let { children } = $props();
	const asked = $derived(page.url.searchParams);
	let sheet = $state(false);
	let wide = $state(false);

	const tour = new CoachmarkTour(untrack(() => asked.get('steps') ?? 'welcome,top,boxed,saved').split(','), {
		get transition() {
			return asked.has('fade') ? 'fade' : 'morph';
		},
		get dismissible() {
			return asked.has('dismissible');
		},
		get showSkip() {
			return asked.has('skip');
		},
		get skipTo() {
			const to = asked.get('skip');
			return to === 'end' ? CoachmarkSkip.end : to ? CoachmarkSkip.to(to) : CoachmarkSkip.toLast;
		},
		navigate: async (step) => {
			sheet = step === 'sheet';
			const to = step === 'saved' ? '/tour/saved' : '/tour';
			// eslint-disable-next-line svelte/no-navigation-without-resolve
			if (step !== 'welcome' && to !== page.url.pathname) await goto(`${to}${page.url.search}`);
		},
	});
	setContext('tour', tour);
</script>

<svelte:head><title>A tour · Kontour UI for Svelte</title></svelte:head>
<svelte:document onkeydown={(event) => event.key === 'w' && (wide = !wide)} />

<main dir={asked.get('dir') === 'rtl' ? 'rtl' : 'ltr'}>
	<CoachmarkStep {tour} id="welcome" title="Welcome aboard" message="A minute’s tour of the app." />
	<Button onclick={() => tour.start()}>Show me around</Button>
	<Text as="p">{tour.isRunning ? `On ${tour.current}, ${tour.position} of ${tour.count}` : tour.isFinished ? 'Been round' : 'Not started'}</Text>
	{#if wide}<div style="height: 60px">More</div>{/if}
	{@render children()}
</main>
<ModalBottomSheet visible={sheet} onDismissRequest={() => (sheet = false)}>
	<Button {@attach coachmarkStep(tour, { id: 'sheet', title: 'In a sheet', message: 'It comes up with it.', side: 'top' })}>Sheet’s</Button>
	<div style="height: 160px"></div>
</ModalBottomSheet>

<style>
	main {
		display: grid;
		justify-items: center;
		gap: 16px;
		padding: 24px;
	}
</style>
