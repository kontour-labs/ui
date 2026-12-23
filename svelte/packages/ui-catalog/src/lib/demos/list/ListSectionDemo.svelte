<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const also = ['SectionHeader'];
	export const knobs = [flag('Footer', true), choice('Content', ['Rows', 'Filtered', 'Other'], 'Rows')];
</script>

<script lang="ts">
	import { Icon, ListItem, ListSection, SearchField, SegmentedControl, SelectionRow, Switch, Text } from '@kontour-labs/ui';
	import { IconBell, IconMoon } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
	const footer = $derived(values['Footer'] === true);
	const themes = ['Match system', 'Always light', 'Always dark'];
	const stops = ['Bull Creek', 'Canning Bridge', 'Cockburn Central', 'Elizabeth Quay', 'Murdoch', 'Perth Underground'];
	let theme = $state(0);
	let alerts = $state(true);
	let units = $state('Kilometres');
	let asked = $state('');
	const found = $derived(stops.filter((it) => it.toLowerCase().includes(asked.toLowerCase())));
</script>

<div style="display: grid; gap: var(--k-spacing-md); width: 100%; align-content: start">
	{#if values['Content'] === 'Filtered'}
		<SearchField bind:value={asked} placeholder="Stops" />
		<ListSection title="Stops" footer={footer ? 'Every stop on the Mandurah line.' : undefined}>
			{#each found as stop (stop)}
				<ListItem label={stop} onclick={() => {}} />
			{/each}
		</ListSection>
	{:else if values['Content'] === 'Other'}
		<ListSection
			title="Planning"
			footer={footer ? 'Used to work out how long the walks between stops take.' : undefined}
			spacing="var(--k-spacing-md)"
		>
			<Text>Trips are planned at the speed you walk, in the units you read distances in.</Text>
			<SegmentedControl options={['Kilometres', 'Miles']} bind:value={units} aria-label="Units" style="width: 100%" />
		</ListSection>
	{:else}
		<ListSection
			title="Appearance"
			supporting="How the app looks on this device"
			footer={footer ? 'Always dark keeps the screen dark even when the system is light.' : undefined}
		>
			<SelectionRow label="Theme" trailing={themes[theme]} onclick={() => (theme = (theme + 1) % themes.length)}>
				{#snippet leading()}<Icon icon={IconMoon} />{/snippet}
			</SelectionRow>
			<SelectionRow role="switch" label="Delay alerts" supporting="Only for favourited routes" bind:selected={alerts}>
				{#snippet leading()}<Icon icon={IconBell} />{/snippet}
				{#snippet trailing()}<Switch />{/snippet}
			</SelectionRow>
		</ListSection>
	{/if}
</div>
