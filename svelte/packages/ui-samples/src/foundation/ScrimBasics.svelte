<script lang="ts">
	import { Scrim } from '@kontour-labs/ui';
	import { Screen } from './stand-ins.ts'; // not shown

	let open = $state(false);
</script>

<div style="position: relative; min-height: 100dvh">
	<Screen />
	<!-- It is in the way as soon as it is there, however little it dims. -->
	{#if open}
		<Scrim fraction={1} onDismissRequest={() => (open = false)} dismissLabel="Close" />
	{/if}
</div>
