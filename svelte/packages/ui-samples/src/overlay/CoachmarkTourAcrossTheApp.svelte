<script lang="ts">
	import { Button, CoachmarkStep, coachmarkStep, CoachmarkTour, IconButton } from '@kontour-labs/ui';
	import { IconBookmark, IconRoute } from '@tabler/icons-svelte-runes';
	import { plan, save } from './stand-ins.ts'; // not shown

	let tab = $state('plan');

	// Above the pages, so it outlives each of them, and told each step as it gets
	// there, to take the reader to the page that step is on. With routes of their
	// own, it is `navigate: (step) => goto(pages[step])`, in the layout.
	const tour = new CoachmarkTour(['welcome', 'plan', 'saved'], {
		transition: 'fade',
		navigate: (step) => {
			if (step !== 'welcome') tab = step;
		},
	});
</script>

<!-- A step that points at nothing: a card in the middle of the dimmed page. -->
<CoachmarkStep {tour} id="welcome" title="Welcome aboard" message="A minute's tour of the app." />

{#if tab === 'plan'}
	<IconButton
		icon={IconRoute}
		aria-label="Plan a trip"
		onclick={plan}
		{@attach coachmarkStep(tour, { id: 'plan', title: 'Plan a trip', message: 'From here to anywhere on the network.' })}
	/>
{:else}
	<IconButton
		icon={IconBookmark}
		aria-label="Saved trips"
		onclick={save}
		{@attach coachmarkStep(tour, { id: 'saved', title: 'Saved trips', message: 'The ones you keep show up here.', tone: 'success' })}
	/>
{/if}
<Button variant="secondary" onclick={() => tour.start()}>Show me around</Button>
