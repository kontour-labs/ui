<!--
Things that something round them keeps count of, each replaced by another of its kind when
Next is pressed: a sheet's header, a part of a `Redacted` that is live, somewhere to drop,
and a group's current destination. With `?slow` the old one is there for a moment after the
new one has come, as in a page that fades.
-->
<script lang="ts">
	import { BottomSheet, Button, dragSource, DragType, dropTarget, DropTargetState, NavBar, NavGroup, NavItem, PageTransition, Redacted, SheetDetent, SheetHeader, SheetState, Text } from '@kontour-labs/ui';
	import { IconMap, IconTrain } from '@tabler/icons-svelte-runes';
	import type { Snippet } from 'svelte';
	import { page } from '$app/state';

	const slow = page.url.searchParams.has('slow');
	const sheet = new SheetState({ initialDetent: SheetDetent.half, detents: [SheetDetent.half, SheetDetent.expanded] });
	const stop = new DragType<string>('stop');
	let at = $state(0);
	let dropped = $state('');
	const bins = (at: number) => new DropTargetState<string>(`Bin ${at}`, { type: stop, onDrop: (name) => (dropped = `${name} in ${at}`) });
</script>

<svelte:head><title>Replaced · kui for Svelte</title></svelte:head>

{#snippet replaced(content: Snippet<[number]>)}
	{#if slow}
		<PageTransition target={at}>{#snippet children(at)}{@render content(at)}{/snippet}</PageTransition>
	{:else}
		{#key at}{@render content(at)}{/key}
	{/if}
{/snippet}

{#snippet price(at: number)}<Redacted enabled={false}><Text>Price {at}</Text></Redacted>{/snippet}
{#snippet bin(at: number)}
	<div class="bin" {@attach dropTarget(bins(at))}>Bin {at}</div>
{/snippet}
{#snippet header(at: number)}
	<SheetHeader label="Page {at}" onBack={() => {}} />
	<div style="height: 60px">What is on page {at}</div>
{/snippet}

<main>
	<Button onclick={() => at++}>Next</Button>
	<div class="redacted"><Redacted><Text>Perth Underground</Text>{@render replaced(price)}</Redacted></div>
	<span class="stop" {@attach dragSource({ type: stop, payload: 'Perth', label: 'Perth' })}>Perth</span>
	{@render replaced(bin)}
	<p class="dropped">{dropped}</p>
	<NavBar aria-label="Main">
		<NavItem icon={IconMap} label="Map" selected={false} />
		<NavGroup icon={IconTrain} label="Lines">{#key at}<NavItem label="Line {at}" selected />{/key}</NavGroup>
	</NavBar>
</main>
<BottomSheet state={sheet} paneTitle="Pages">{@render replaced(header)}</BottomSheet>

<style>
	.bin,
	.stop {
		display: inline-block;
		padding: 20px;
		background: var(--k-colour-surface-sunken);
	}
</style>
