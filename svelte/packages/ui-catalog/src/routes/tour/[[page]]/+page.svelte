<script lang="ts">
	import { getContext } from 'svelte';
	import { page } from '$app/state';
	import { Button, coachmarkStep, type CoachmarkTour } from '@kontour-labs/ui';

	const tour = getContext<CoachmarkTour>('tour');
</script>

{#if page.params.page}
	<Button {@attach coachmarkStep(tour, { id: 'saved', title: 'Saved trips', message: 'The ones you keep show up here.', tone: 'success' })}>Saved</Button>
{:else}
	<Button {@attach coachmarkStep(tour, { id: 'top', title: 'Plan a trip', message: 'From here to anywhere on the network.' })}>Plan</Button>
	<div style="height: 1500px"></div>
	<div class="box">
		<div style="height: 600px"></div>
		<Button {@attach coachmarkStep(tour, { id: 'boxed', title: 'Alerts', message: 'Tell us your line.' })}>Alerts</Button>
		<div style="height: 600px"></div>
	</div>
	<div style="height: 1500px"></div>
{/if}

<style>
	.box {
		width: 200px;
		height: 200px;
		overflow-y: auto;
	}
</style>
