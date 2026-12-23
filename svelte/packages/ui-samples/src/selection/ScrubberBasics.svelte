<script lang="ts">
	import { Scrubber } from '@kontour-labs/ui';
	import { clock, ride } from './stand-ins.ts'; // not shown

	// Seconds into a ride, and the ride's legs: what the map above replays.
	let at = $state(0);
</script>

<!--
	Each segment has a colour for the eye, and a label for everyone else.
	The ticks are a line across the band at each kilometre.
-->
<Scrubber
	aria-label="Replay"
	bind:value={at}
	valueRange={[0, ride.seconds]}
	segments={ride.legs.map(({ start, end, colour, name }) => ({ start, end, colour, label: name }))}
	ticks={ride.kilometreMarks}
	stateDescription={clock}
/>
