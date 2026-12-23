<script lang="ts">
	import { Scaffold, TopBar } from '@kontour-labs/ui';
	import StopRows from './stop-rows.svelte'; // not shown
</script>

<Scaffold>
	{#snippet topBar()}<TopBar label="Departures" fadeUnder />{/snippet}
	<StopRows />
</Scaffold>
