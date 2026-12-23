<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const also = ['CoachmarkTour', 'CoachmarkStep', 'coachmarkStep'];
	export const knobs = [
		choice('Side', ['bottom', 'top', 'start', 'end']),
		choice('Transition', ['morph', 'fade']),
		choice('Tone', ['accent', 'neutral', 'info', 'success', 'warning', 'danger']),
		flag('Skip button', true),
		choice('Skip to', ['Last step', 'Saved trips', 'End of the tour']),
		flag('Tap outside ends the tour'),
	];
</script>

<script lang="ts">
	import { Button, coachmark, CoachmarkSkip, CoachmarkStep, coachmarkStep, CoachmarkTour, IconButton, useOverlayQueue, type CoachmarkTransition, type OverlaySide, type Tone } from '@kontour-labs/ui';
	import { IconBell, IconBookmark, IconRoute } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	let tipWanted = $state(false);
	const queue = useOverlayQueue();
	const skips: Record<string, CoachmarkSkip> = { 'Last step': CoachmarkSkip.toLast, 'Saved trips': CoachmarkSkip.to('saved'), 'End of the tour': CoachmarkSkip.end };
	const tour = new CoachmarkTour(['welcome', 'plan', 'saved', 'alerts'], {
		get transition() {
			return values['Transition'] as CoachmarkTransition;
		},
		get dismissible() {
			return values['Tap outside ends the tour'] === true;
		},
		get showSkip() {
			return values['Skip button'] === true;
		},
		get skipTo() {
			return skips[String(values['Skip to'])];
		},
	});
	const look = $derived({ side: values['Side'] as OverlaySide, tone: values['Tone'] as Tone });
</script>

<!-- A card in the middle, to say what the tour is before it starts pointing at things. -->
<CoachmarkStep {tour} id="welcome" title="Welcome aboard" message="A quick look at the three buttons you will use most." tone={look.tone} />
<div class="column">
	<div class="row">
		<IconButton icon={IconRoute} aria-label="Plan a trip" {@attach coachmarkStep(tour, { id: 'plan', title: 'Plan a trip', message: 'From here to anywhere on the network.', icon: IconRoute, ...look })} />
		<IconButton
			icon={IconBookmark}
			aria-label="Saved trips"
			{@attach coachmarkStep(tour, { id: 'saved', title: 'Saved trips', message: 'The ones you keep show up here.', icon: IconBookmark, ...look })}
			{@attach coachmark(queue, { id: 'save-trip', title: 'Save this trip', message: 'Trips you save show up on the home screen.', enabled: tipWanted, ...look })}
		/>
		<IconButton icon={IconBell} aria-label="Alerts" {@attach coachmarkStep(tour, { id: 'alerts', title: 'Alerts', message: 'Tell us your line and we will tell you when it changes.', icon: IconBell, ...look })} />
	</div>
	<div class="row">
		<Button
			variant="secondary"
			size="small"
			onclick={() => {
				queue.reset('save-trip');
				tipWanted = true;
			}}>Show the tip</Button
		>
		<Button size="small" onclick={() => tour.start()}>Show me around</Button>
	</div>
</div>

<style>
	.column {
		display: grid;
		justify-items: center;
		gap: 16px;
	}
	.row {
		display: flex;
		gap: 12px;
	}
</style>
