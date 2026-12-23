<script lang="ts">
	import { Scrubber } from '@kontour-labs/ui';
	import { ride as run } from './stand-ins.ts'; // not shown

	let position = $state(0);
</script>

<Scrubber
	aria-label="Replay"
	bind:value={position}
	valueRange={[0, run.seconds]}
	speeds={{
		slower: [
			{ rate: 0.5, from: 32, label: '0.5×' },
			{ rate: 0.2, from: 72, label: '0.2×' },
		],
	}}
/>
