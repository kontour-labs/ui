<script lang="ts">
	import { Button, coachmark, coachmarkStep, CoachmarkTour, IconButton, useOverlayQueue } from '@kontour-labs/ui';
	import { IconBookmark, IconRoute } from '@tabler/icons-svelte-runes';
	import { launches, plan, save } from './stand-ins.ts'; // not shown

	// One tip, shown when the app decides: through a queue, so six features do
	// not all introduce themselves on one launch, and never over a dialog.
	const queue = useOverlayQueue({ sessionCount: launches });

	// A tour the user asked for: the order here, and each step's words at the
	// control they explain.
	const tour = new CoachmarkTour(['plan', 'saved']);
</script>

<IconButton
	icon={IconBookmark}
	aria-label="Save this trip"
	onclick={save}
	{@attach coachmark(queue, {
		id: 'save-trip',
		title: 'Save this trip',
		message: 'Trips you save show up on the home screen.',
		minSessions: 3,
	})}
/>

<IconButton
	icon={IconRoute}
	aria-label="Plan a trip"
	onclick={plan}
	{@attach coachmarkStep(tour, { id: 'plan', title: 'Plan a trip', message: 'From here to anywhere on the network.' })}
/>
<IconButton
	icon={IconBookmark}
	aria-label="Saved trips"
	onclick={save}
	{@attach coachmarkStep(tour, { id: 'saved', title: 'Saved trips', message: 'The ones you keep show up here.' })}
/>
<Button variant="secondary" onclick={() => tour.start()}>Show me around</Button>
