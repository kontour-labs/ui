<script lang="ts">
	import { MultiSelect } from '@kontour-labs/ui';

	const modes = ['Train', 'Bus', 'Ferry', 'Tram'];
	let chosen: ReadonlySet<string> = $state.raw(new Set(['Train', 'Bus']));
</script>

<!--
	The closed field summarises rather than listing everything: three fit,
	and beyond that it says how many. `summary` overrides that.
-->
<MultiSelect bind:value={chosen} options={modes} label="Modes" />
