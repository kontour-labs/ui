<script lang="ts">
	import { Tab, TabBar } from '@kontour-labs/ui';

	const tabs = ['Departures', 'Route map', 'Alerts'];
	let selected = $state('Departures');
</script>

<!-- The pill is the bar's and not the tab's: `key` is what it travels between. -->
<TabBar aria-label="Perth Underground">
	{#each tabs as label (label)}
		<Tab key={label} selected={selected === label} onclick={() => (selected = label)}>{label}</Tab>
	{/each}
</TabBar>
