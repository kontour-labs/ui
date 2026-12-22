<!--
A page of nothing but a scaffold, which the document scrolls, as an app's own is.
`?style=hero` is the bar, and `?short`, `?foot`, `?several`, `?long` and `?pinned`
change what is in it.
-->
<script lang="ts">
	import { Button, FloatingActionButton, groupPosition, HeroImages, IconButton, ListItem, Scaffold, ToastHost, ToastHostState, TopBar, TopBarCollapseState, type TopBarStyle } from '@kontour-labs/ui';
	import { IconPlus, IconStar } from '@tabler/icons-svelte-runes';
	import { page } from '$app/state';
	import DuskOverTheRiver, { skies } from '#lib/demos/nav/DuskOverTheRiver.svelte';

	const asked = $derived(page.url.searchParams);
	const barStyle = $derived((asked.get('style') ?? 'large') as TopBarStyle);
	const rows = $derived(asked.has('short') ? 3 : 40);
	const toasts = new ToastHostState();
	const collapse = new TopBarCollapseState();
</script>

<svelte:head><title>Perth Underground · Kontour UI for Svelte</title></svelte:head>

<ToastHost state={toasts} position="bottom" />
{#snippet foot()}<div class="foot"><Button style="flex: 1" onclick={() => toasts.show('Trip planned', { duration: Infinity })}>Plan a trip</Button></div>{/snippet}

<Scaffold bottomBar={asked.has('foot') ? foot : undefined}>
	{#snippet topBar()}
		<TopBar
			{barStyle}
			label={asked.has('long') ? 'Perth Underground, from the Murray Street entrance' : 'Perth Underground'}
			supporting="Platform 2 · Joondalup line"
			backHref="/"
			collapseState={asked.has('pinned') ? undefined : collapse}
		>
			{#snippet actions()}<IconButton icon={IconStar} aria-label="Favourite" />{/snippet}
			{#snippet image()}
				{#if asked.has('several')}
					<HeroImages pageCount={skies.length}>
						{#snippet children(page)}<DuskOverTheRiver sky={skies[page]} />{/snippet}
					</HeroImages>
				{:else}
					<DuskOverTheRiver />
				{/if}
			{/snippet}
		</TopBar>
	{/snippet}
	{#snippet floatingActionButton()}<FloatingActionButton icon={IconPlus} aria-label="Add a stop" />{/snippet}
	{#snippet children(padding)}
		<main dir={asked.get('dir') as 'rtl' | null} data-top={padding.top} data-bottom={padding.bottom}>
			{#each { length: rows }, index (index)}
				<ListItem label="Departure {index + 1}" supporting="{4 + index * 6} min · Joondalup" position={groupPosition(index, rows)} href="#departure-{index + 1}" id="departure-{index + 1}" />
			{/each}
		</main>
	{/snippet}
</Scaffold>

<style>
	.foot {
		display: flex;
		padding: var(--k-spacing-sm) var(--k-spacing-md);
		background: var(--k-colour-background);
	}
	main {
		display: flex;
		flex-direction: column;
		gap: 2px;
	}
</style>
