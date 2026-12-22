<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const also = ['HeroImages'];
	export const knobs = [
		choice('Style', ['small', 'centred', 'large', 'hero']),
		flag('Back', true),
		choice('Open height', ['Default', '280', '440']),
		flag('Fade under'),
		flag('Several pictures'),
		// A list that scrolls by itself under the bar, rather than what the bar is in.
		flag('List scrolls by itself'),
	];
</script>

<script lang="ts">
	import { groupPosition, HeroImages, ListItem, Scaffold, TopBar, topBarCollapse, TopBarCollapseState, type TopBarStyle } from '@kontour-labs/ui';
	import DemoWindow from '../../DemoWindow.svelte';
	import type { KnobValues } from '../../knobs.ts';
	import DuskOverTheRiver, { skies } from './DuskOverTheRiver.svelte';
	import OverflowMenu from './OverflowMenu.svelte';

	let { values }: { values: KnobValues } = $props();

	const barStyle = $derived(values['Style'] as TopBarStyle);
	const open = $derived(values['Open height'] === 'Default' ? undefined : Number(values['Open height']));
	const tall = $derived(barStyle === 'hero' || (barStyle === 'large' && open !== undefined));
	const fade = $derived(values['Fade under'] === true);
	const itself = $derived(values['List scrolls by itself'] === true);
	const collapse = new TopBarCollapseState();
</script>

{#snippet bar()}
	<TopBar
		{barStyle}
		label="Perth Underground"
		supporting="Platform 2 · Joondalup line"
		headingLevel={2}
		onBack={values['Back'] ? () => {} : undefined}
		showDivider={barStyle !== 'hero' && !fade}
		fadeUnder={fade}
		expandedHeight={open}
		collapseState={collapse}
	>
		{#snippet actions()}<OverflowMenu />{/snippet}
		{#snippet image()}
			{#if values['Several pictures']}
				<HeroImages pageCount={skies.length}>
					{#snippet children(page)}<DuskOverTheRiver sky={skies[page]} />{/snippet}
				</HeroImages>
			{:else}
				<DuskOverTheRiver />
			{/if}
		{/snippet}
	</TopBar>
{/snippet}
{#snippet departures()}
	{#each { length: 12 }, index (index)}
		<ListItem label="Departure {index + 1}" supporting="{4 + index * 6} min · Joondalup" position={groupPosition(index, 12)} onclick={() => {}} />
	{/each}
{/snippet}

<DemoWindow height={tall ? 560 : 320}>
	{#if itself}
		<div class="column">
			{@render bar()}
			<!-- A box that scrolls is one the keyboard can come to. -->
			<!-- svelte-ignore a11y_no_noninteractive_tabindex -->
			<div class="list own" role="group" aria-label="Departures" tabindex="0" {@attach topBarCollapse(collapse)}>{@render departures()}</div>
		</div>
	{:else}
		<!-- svelte-ignore a11y_no_noninteractive_tabindex -->
		<div class="screen" role="group" aria-label="Departures" tabindex="0">
			<Scaffold topBar={bar}>
				<div class="list">{@render departures()}</div>
			</Scaffold>
		</div>
	{/if}
</DemoWindow>

<style>
	.screen {
		width: 100%;
		height: 100%;
		overflow-y: auto;
	}
	.column {
		display: flex;
		flex-direction: column;
		width: 100%;
		height: 100%;
		background: var(--k-colour-background);
	}
	.list {
		display: flex;
		flex-direction: column;
		gap: 2px;
	}
	.list > :global(*) {
		flex: none;
	}
	.own {
		flex: 1;
		min-height: 0;
		overflow-y: auto;
	}
</style>
