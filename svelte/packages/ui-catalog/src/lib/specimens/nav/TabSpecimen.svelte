<script lang="ts">
	import { Tab, TabBar } from '@kontour-labs/ui';
	import type { SpecimenProps } from '../../specimen.ts';

	let { selected = false, scrollable = false, disabled, onactivate, ...rest }: SpecimenProps & { selected?: boolean; scrollable?: boolean } = $props();
</script>

<TabBar {...rest} {scrollable} aria-label="Perth Station">
	<Tab key="departures" {selected} {disabled} onclick={onactivate}>Departures</Tab>
	{#if selected}<Tab key="arrivals" selected={false}>Arrivals</Tab>{/if}
	{#if scrollable}
		<Tab key="map" selected={false}>Route map</Tab>
		<Tab key="alerts" selected={false}>Alerts</Tab>
	{/if}
</TabBar>
