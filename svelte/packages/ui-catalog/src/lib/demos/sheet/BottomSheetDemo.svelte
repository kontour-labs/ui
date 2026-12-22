<script lang="ts" module>
	import { choice, flag } from '../../knobs.ts';

	export const also = ['SheetPart', 'FloatingControl', 'ControlGroup'];
	export const knobs = [
		choice('Presentation', ['floating', 'edge']),
		flag('Expands to edge', true),
		choice('Align', ['centre', 'start', 'end']),
		choice('Controls', ['end', 'centre', 'start']),
		choice('At full height', ['Rides off', 'Split', 'Split, beside', 'Top', 'Bottom', 'Beside']),
		flag('Buttons stack beside'),
		flag('Top stays put'),
		choice('Search bar', ['none', 'top', 'bottom', 'collapsed']),
		flag('No fade under it'),
		flag('List scrolls in place'),
		// A page of its own in the sheet, its picture up to the sheet's top edge and the handle over it.
		flag('Hero under the handle'),
	];
</script>

<script lang="ts">
	import {
		atVisibleFoot,
		Banner,
		BottomSheet,
		Button,
		ControlGroup,
		FloatingControl,
		type FloatingControlPlacement,
		FloatingActionButton,
		groupPosition,
		Icon,
		IconButton,
		ListItem,
		SearchField,
		SheetDetent,
		SheetHeader,
		SheetPart,
		sheetPeekAnchor,
		SheetState,
		TopBar,
		TopBarCollapseState,
		type OverlayAlignment,
		type SheetPartPin,
		type SheetPresentation,
	} from '@kontour-labs/ui';
	import { IconCurrentLocation, IconPlus, IconStack2, IconStar, IconTrain } from '@tabler/icons-svelte-runes';
	import type { KnobValues } from '../../knobs.ts';
	import DuskOverTheRiver from '../nav/DuskOverTheRiver.svelte';
	import Departures from './Departures.svelte';
	import Screen from './Screen.svelte';
	import { stops } from './transit.ts';

	let { values }: { values: KnobValues } = $props();

	const pin = $derived(values['Search bar'] as SheetPartPin);
	const inPlace = $derived(values['List scrolls in place'] === true);
	const full = $derived(values['At full height'] as string);
	const top = $derived<FloatingControlPlacement>({ kind: 'top', scrolls: !values['Top stays put'] });
	const status = $derived(full === 'Bottom' ? 'bottom' : full === 'Beside' ? 'beside' : top);
	const buttons = $derived(full === 'Top' ? top : full === 'Split' || full === 'Bottom' ? 'bottom' : 'beside');
	const hero = $derived(values['Hero under the handle'] === true);
	const collapse = new TopBarCollapseState();
	let query = $state('');
	const found = $derived(stops.filter((stop) => stop.toLowerCase().includes(query.trim().toLowerCase())));

	const make = (search: boolean) => {
		const collapsed = search ? SheetDetent.parts() : SheetDetent.peek(140);
		return new SheetState({ detents: [SheetDetent.hidden, collapsed, SheetDetent.half, SheetDetent.expanded], initialDetent: collapsed });
	};
	// Its places to rest go with the field, so the sheet starts over.
	const sheet = $derived(make(pin !== 'none'));
</script>

{#snippet layers()}<IconButton icon={IconStack2} variant="secondary" aria-label="Layers" />{/snippet}
{#snippet recentre()}<IconButton icon={IconCurrentLocation} variant="secondary" aria-label="Recentre" />{/snippet}

{#snippet floatingControls()}
	{#if full === 'Rides off'}
		{@render recentre()}
	{:else}
		<FloatingControl atFullHeight={status}><Button variant="secondary" size="small">Live · 2 min</Button></FloatingControl>
		<span class="between"></span>
		{#if values['Buttons stack beside']}
			<ControlGroup>
				<FloatingControl atFullHeight={buttons}>{@render layers()}</FloatingControl>
				<FloatingControl atFullHeight={buttons}>{@render recentre()}</FloatingControl>
			</ControlGroup>
		{:else}
			<FloatingControl atFullHeight={buttons}>{@render layers()}{@render recentre()}</FloatingControl>
		{/if}
	{/if}
{/snippet}

<Screen>
	{#key sheet}
		<BottomSheet
			state={sheet}
			paneTitle="Perth Underground"
			presentation={values['Presentation'] as SheetPresentation}
			edgeMorph={values['Expands to edge'] ? {} : null}
			alignment={values['Align'] as OverlayAlignment}
			{floatingControls}
			floatingControlsAlignment={values['Controls'] as OverlayAlignment}
			scrollExpands={!inPlace}
			fadeUnder={!values['No fade under it']}
			dragHandleFloats={hero}
		>
			{#if hero}
				<TopBar barStyle="hero" label="Perth Underground" supporting="Zone 1 · Trains and buses" onBack={() => {}} collapseState={collapse}>
					{#snippet image()}<DuskOverTheRiver />{/snippet}
				</TopBar>
				<div class="rows">
					{#each { length: 12 }, index (index)}
						<ListItem label="Departure {index + 1}" supporting="{4 + index * 6} min · Joondalup" position={groupPosition(index, 12)} />
					{/each}
				</div>
			{:else if pin === 'none'}
				<SheetHeader label="Perth Underground" supporting="Zone 1 · Trains and buses" {@attach sheetPeekAnchor(sheet)}>
					{#snippet actions()}<IconButton icon={IconStar} aria-label="Add to favourites" />{/snippet}
				</SheetHeader>
				<SheetPart from={SheetDetent.half}>
					<div class="news"><Banner tone="warning">Mandurah line trains are running up to 3 minutes late.</Banner></div>
					<Departures />
					<div class="foot"></div>
				</SheetPart>
			{:else}
				{#if pin !== 'collapsed'}
					<SheetPart {pin} class={pin === 'top' ? 'inset' : undefined}>
						<SearchField bind:value={query} placeholder="Search stops" aria-label="Search stops" />
					</SheetPart>
				{/if}
				<div class="list">
					{#if pin === 'collapsed'}
						<SheetPart {pin} class="inset"><SearchField bind:value={query} placeholder="Search stops" aria-label="Search stops" /></SheetPart>
					{/if}
					{#each found as stop, index (stop)}
						<ListItem label={stop} supporting="Zone {1 + (index % 4)}" position={groupPosition(index, found.length)} onclick={() => {}}>
							{#snippet leading()}<Icon icon={IconTrain} />{/snippet}
						</ListItem>
					{/each}
				</div>
			{/if}
			{#if inPlace && pin === 'none'}
				<div class="add" {@attach atVisibleFoot(sheet)}><FloatingActionButton icon={IconPlus} aria-label="Add a stop" /></div>
			{/if}
		</BottomSheet>
	{/key}
</Screen>

<style>
	.between {
		flex: 1;
	}
	.news {
		padding: 0 var(--k-spacing-md) var(--k-spacing-sm);
	}
	.foot {
		height: var(--k-sheet-bottom);
	}
	.list {
		display: flex;
		flex-direction: column;
		gap: 2px;
		padding: var(--k-sheet-top) var(--k-spacing-md) calc(var(--k-sheet-bottom) + var(--k-spacing-md));
	}
	.rows {
		display: flex;
		flex-direction: column;
		gap: 2px;
		padding-bottom: var(--k-sheet-bottom);
	}
	.list > :global(*) {
		flex: none;
	}
	:global(.inset) {
		padding: var(--k-spacing-xs) var(--k-spacing-md);
	}
	.list :global(.inset) {
		padding-inline: 0;
	}
	.add {
		position: absolute;
		inset: auto var(--k-spacing-md) calc(var(--k-sheet-bottom) + var(--k-spacing-md)) auto;
	}
</style>
