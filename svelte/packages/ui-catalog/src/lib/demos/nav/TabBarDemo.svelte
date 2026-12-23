<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const also = ['Tab'];
	export const knobs = [flag('Divider'), flag('Scrollable'), choice('Drag the marker', ['selectOnRelease', 'selectWhileDragging', 'off']), flag('Links')];
</script>

<script lang="ts">
	import { page } from '$app/state';
	import { DropdownMenu, IconButton, MenuItem, Tab, TabBar, tabSwipe, Text, type NavMarkerDrag } from '@kontour-labs/ui';
	import { IconDotsVertical } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';
	import { queryOf } from '../../query.ts';

	let { values }: { values: KnobValues } = $props();
	let tab = $state(1);
	let narrow = $state(0);
	let open = $state(false);

	const divider = $derived(values['Divider'] === true);
	const scrollable = $derived(values['Scrollable'] === true);
	const names = $derived(['Departures', 'Route map', 'Alerts', ...(scrollable ? ['Timetable', 'Accessibility', 'Fares and passes'] : [])]);
	const at = $derived(queryOf(page.url).get('view') ?? 'departures');
</script>

<div class="demo">
	<div class="view">
		<TabBar aria-label="Perth Station" id="station-tabs" showDivider={divider} {scrollable} markerDrag={values['Drag the marker'] as NavMarkerDrag} style="width: 100%">
			{#each names as name, index (name)}
				<Tab key={name} id="tab-{index}" selected={tab === index} badge={name === 'Alerts' ? 2 : undefined} onclick={() => (tab = index)} aria-controls="station">{name}</Tab>
			{/each}
			{#snippet actions()}
				<span>
					<IconButton icon={IconDotsVertical} aria-label="More" onclick={() => (open = true)} />
					<DropdownMenu bind:visible={open} alignment="end">
						<MenuItem label="Pin this stop" />
						<MenuItem label="Alert settings" />
					</DropdownMenu>
				</span>
			{/snippet}
		</TabBar>
		<div
			id="station"
			class="panel"
			role="tabpanel"
			aria-labelledby="tab-{tab}"
			tabindex="0"
			{@attach tabSwipe({ selectedIndex: tab, count: names.length, onSelectedIndexChange: (index) => (tab = index) })}
		>
			<Text textStyle="titleMedium">{names[tab]}</Text>
			<Text textStyle="bodySmall" colour="contentMuted">Swipe here to change tab.</Text>
			<div class="lines">
				{#each ['Airport Line', 'Armadale Line', 'Fremantle Line', 'Joondalup Line', 'Mandurah Line'] as line (line)}<span>{line}</span>{/each}
			</div>
		</div>
	</div>

	{#if values['Links'] === true}
		<TabBar links aria-label="Route 950" style="width: 100%">
			<Tab href="?view=departures" selected={at === 'departures'}>Departures</Tab>
			<Tab href="?view=map" selected={at === 'map'}>Map</Tab>
			<Tab href="?view=alerts" selected={at === 'alerts'}>Alerts</Tab>
		</TabBar>
	{/if}

	<!-- Too narrow for its labels: the padding gives way before the words do. -->
	<div class="view">
		<Text textStyle="labelSmall" colour="contentMuted">Squeezed to 220px</Text>
		<TabBar aria-label="Squeezed" showDivider={divider} style="width: 220px">
			{#each ['Departures', 'Route map', 'Alerts'] as name, index (name)}
				<Tab key={name} selected={narrow === index} onclick={() => (narrow = index)}>{name}</Tab>
			{/each}
		</TabBar>
	</div>
</div>

<style>
	.demo {
		display: grid;
		grid-template-columns: minmax(0, 1fr);
		gap: var(--k-spacing-lg);
		width: 100%;
	}
	.view {
		display: grid;
		grid-template-columns: minmax(0, 1fr);
		gap: var(--k-spacing-xs);
	}
	.panel {
		display: grid;
		grid-template-columns: minmax(0, 1fr);
		align-content: start;
		gap: var(--k-spacing-sm);
		min-height: 140px;
		padding: var(--k-spacing-md);
	}
	.lines {
		display: flex;
		gap: var(--k-spacing-sm);
		overflow-x: auto;
		white-space: nowrap;
	}
	.lines span {
		padding: var(--k-spacing-sm);
		background-color: var(--k-colour-surface-sunken);
		border-radius: var(--k-shape-small);
	}
</style>
