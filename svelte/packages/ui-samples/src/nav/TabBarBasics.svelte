<script lang="ts">
	import { Tab, TabBar } from '@kontour-labs/ui';

	let view = $state('departures');
</script>

<TabBar aria-label="Perth Underground">
	<Tab key="departures" selected={view === 'departures'} onclick={() => (view = 'departures')} aria-controls="view">Departures</Tab>
	<Tab key="arrivals" selected={view === 'arrivals'} onclick={() => (view = 'arrivals')} aria-controls="view">Arrivals</Tab>
</TabBar>
<div id="view" role="tabpanel" aria-label={view} tabindex="0">…</div>
