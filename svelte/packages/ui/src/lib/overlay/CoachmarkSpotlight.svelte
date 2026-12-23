<!-- A tour's one overlay: up from its first step to its last, so that the page is dimmed once. -->
<script lang="ts">
	import { useTheme } from '../theme/context.svelte.ts';
	import { innerTour, type CoachmarkTour } from './coachmark-tour.svelte.ts';
	import CoachmarkScene from './CoachmarkScene.svelte';
	import Overlay from './Overlay.svelte';

	let { tour }: { tour: CoachmarkTour } = $props();
	const theme = useTheme();
	const options = $derived(innerTour(tour).options);
	const dismissible = $derived(options.dismissible ?? false);
</script>

<!-- The host's scrim is a plain one, and this has a hole in it. The page is as much out of reach. -->
<Overlay visible={tour.isRunning} layer="tooltip" scrim="none" modal {dismissible} dismissLabel={theme.strings.gotIt} onDismiss={() => tour.finish()}>
	<CoachmarkScene {tour} />
</Overlay>
