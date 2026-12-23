<script lang="ts">
	import { Tab, TabBar, tabSwipe, Text } from '@kontour-labs/ui';

	let tab = $state(0);
</script>

<TabBar aria-label="Perth Underground">
	<Tab key="departures" selected={tab === 0} onclick={() => (tab = 0)} aria-controls="pane">Departures</Tab>
	<Tab key="map" selected={tab === 1} onclick={() => (tab = 1)} aria-controls="pane">Route map</Tab>
</TabBar>
<div
	id="pane"
	role="tabpanel"
	aria-label={tab === 0 ? 'Departures' : 'Route map'}
	tabindex="0"
	{@attach tabSwipe({ selectedIndex: tab, count: 2, onSelectedIndexChange: (index) => (tab = index) })}
>
	{#if tab === 0}<Text>Departures</Text>{:else}<Text>Route map</Text>{/if}
</div>
