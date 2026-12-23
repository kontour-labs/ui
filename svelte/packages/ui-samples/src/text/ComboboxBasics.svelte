<script lang="ts">
	import { Combobox } from '@kontour-labs/ui';
	import { stops } from './stand-ins.ts'; // not shown

	let stop: string | undefined = $state();
	const names = stops.map((it) => it.name);
</script>

<!--
	A `Select` you can type into, for a list too long to scroll. `matches` is
	where a fuzzier rule goes, such as matching on a stop code as well as its name.
-->
<Combobox bind:value={stop} options={names} label="From" />
