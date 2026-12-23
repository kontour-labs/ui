<script lang="ts">
	import { onMount, tick } from 'svelte';
	import { afterNavigate, goto } from '$app/navigation';
	import { page } from '$app/state';
	import { IconMoodEmpty, IconWifiOff } from '@tabler/icons-svelte-runes';
	import { Button, EmptyState, ErrorState, hasRoomForTwoPanes, Icon, LoadingState, ModalBottomSheet, SearchField, SegmentedControl, useTheme, useWindowSizeClass } from '@kontour-labs/ui';
	import type { IconEntry, IconStyle } from '#lib/icons/icon-index.ts';
	import { styleNames } from '#lib/icons/icon-index.ts';
	import IconCell from '#lib/icons/IconCell.svelte';
	import IconDetail from '#lib/icons/IconDetail.svelte';
	import { IconStore } from '#lib/icons/icon-store.svelte.ts';
	import { searchIcons } from '#lib/icons/search.ts';
	import Head from '#lib/shell/Head.svelte';
	import LibrarySwitch from '#lib/shell/LibrarySwitch.svelte';

	/** How many the page holds at first, and how many more each time its foot is reached. */
	const pageSize = 120;

	const theme = useTheme();
	const size = useWindowSizeClass();
	const store = new IconStore();

	let text = $state('');
	let query = $state('');
	let style = $state<IconStyle>('outline');
	let name = $state<string>();

	const { index } = $derived(store);
	const results = $derived(index ? searchIcons(index.in(style), query, (words) => theme.formats.foldForSearch(words)) : []);
	// Another search starts again from its first page.
	let shown = $derived((void results, pageSize));
	const chosen = $derived(name === undefined ? undefined : index?.named(name));
	const beside = $derived(size.known && hasRoomForTwoPanes(size.current.width));
	const count = $derived(!index || !query.trim() ? '' : results.length === 1 ? '1 icon' : `${theme.formats.integer(results.length)} icons`);

	// Kept while the sheet goes down, so that it doesn't empty as it goes.
	let kept = $state.raw<IconEntry>();
	$effect.pre(() => {
		if (chosen) kept = chosen;
	});

	let root: HTMLElement;
	let list = $state<HTMLElement>();
	let panel = $state<HTMLElement>();
	let foot = $state<HTMLElement>();

	onMount(() => void store.load());

	// By a link here, or the way back. The page is written before anybody has asked it
	// anything, so what the address asks is read once it is running.
	afterNavigate(({ shallow }) => {
		if (shallow) return;
		const asked = new URL(location.href).searchParams;
		text = query = asked.get('q') ?? '';
		name = asked.get('icon') ?? undefined;
	});

	/** In the address, so that a link copied from it opens the same. */
	function remember() {
		// From the window's own, which has the library in it. `page.url` is what the page was opened with.
		const to = new URL(location.href);
		for (const [key, value] of [['q', query.trim()], ['icon', name]] as const) {
			if (value) to.searchParams.set(key, value);
			else to.searchParams.delete(key);
		}
		if (to.href !== location.href) void goto(to, { state: page.state, shallow: true, replace: true });
	}

	/** What is found is at the top, wherever the last search had been scrolled to. */
	const toTop = () => scrollTo({ top: 0, behavior: 'instant' });

	function ask(words: string) {
		if (words === query) return;
		query = words;
		remember();
		toTop();
	}

	const cell = (of: string) => list?.querySelector<HTMLElement>(`[data-icon="${CSS.escape(of)}"]`);

	async function choose(to: string | undefined, byKeyboard = false) {
		const [last, wasInside] = [name, panel?.contains(document.activeElement)];
		name = to;
		remember();
		await tick();
		// A mouse goes from icon to icon. A keyboard would have the whole list between it and what it opened.
		if (to && byKeyboard) panel?.focus();
		else if (!to && last && wasInside) cell(last)?.focus();
	}

	function pressed(event: KeyboardEvent) {
		if (event.key !== 'Escape' || event.defaultPrevented || !beside || !chosen) return;
		const from = event.target as HTMLElement;
		// The first Escape in the search is the search's own, and clears it.
		if (root.contains(from) && !(from instanceof HTMLInputElement)) void choose(undefined);
	}

	/** The arrows go about the grid, as Tab alone is a long way to the fifth row. */
	function moved(event: KeyboardEvent) {
		if (event.altKey || event.ctrlKey || event.metaKey || event.shiftKey) return;
		const { direction, gridTemplateColumns } = getComputedStyle(list!);
		const [columns, along] = [gridTemplateColumns.split(' ').length, direction === 'rtl' ? -1 : 1];
		const step = { ArrowRight: along, ArrowLeft: -along, ArrowDown: columns, ArrowUp: -columns }[event.key];
		if (!step) return;
		const cells = [...list!.querySelectorAll<HTMLElement>('[data-icon]')];
		const to = cells[cells.indexOf(event.currentTarget as HTMLElement) + step];
		if (!to) return;
		event.preventDefault();
		to.focus();
	}

	// Watched anew for each page, so that a foot that is still in view asks again.
	$effect(() => {
		void shown;
		if (!foot) return;
		const watching = new IntersectionObserver(([seen]) => seen!.isIntersecting && (shown += pageSize), { rootMargin: '400px' });
		watching.observe(foot);
		return () => watching.disconnect();
	});
</script>

<svelte:window onkeydown={pressed} />

<Head title="Icons" description="Every Tabler icon, outline and filled, to search by what it shows and to copy into Compose or Svelte." path="icons" />

<div class="page" bind:this={root}>
	<section aria-label="The icons">
		<header>
			<h1>Icons</h1>
			<LibrarySwitch class="narrow-only" />
		</header>
		<div class="tools">
			<div class="search">
				<!-- What is under it, which the styles change: filled is searched on its own. -->
				<SearchField
					bind:value={text}
					onQuery={ask}
					onSearch={ask}
					placeholder={index ? `Search ${theme.formats.integer(index.in(style).length)} ${style} icons` : 'Search the icons'}
					autocomplete="off"
					autocapitalize="none"
					spellcheck="false"
				/>
			</div>
			<SegmentedControl
				class="styles"
				aria-label="Style"
				options={['outline', 'filled'] as const}
				optionLabel={(option) => styleNames[option]}
				bind:value={style}
				onValueChange={toTop}
			/>
			<div role="status" class="count">{count}</div>
		</div>

		{#if store.failed}
			<ErrorState
				title="The icons did not load"
				message={import.meta.env.DEV
					? 'While developing, they are read from .icon-data. Run python3 docs/checks/icondata.py --out svelte/packages/ui-docs/.icon-data, and try again.'
					: 'They are fetched beside the page. Check the connection, and try again.'}
				onRetry={() => void store.load()}
			>
				{#snippet leading()}<Icon icon={IconWifiOff} />{/snippet}
			</ErrorState>
		{:else if !index}
			<LoadingState title="Loading the icons" />
		{:else if !results.length}
			<EmptyState title="No icon answers “{query.trim()}”" message="Try another word for it: Tabler tags its icons with what they show and what they are for.">
				{#snippet leading()}<Icon icon={IconMoodEmpty} />{/snippet}
			</EmptyState>
		{:else}
			<!-- Safari doesn't call it a list without its bullets, unless it is told. -->
			<!-- svelte-ignore a11y_no_redundant_roles -->
			<ul role="list" bind:this={list}>
				{#each results.slice(0, shown) as entry (entry.name)}
					<IconCell
						{entry}
						{style}
						{store}
						selected={entry === chosen}
						onclick={({ detail }) => void choose(entry === chosen ? undefined : entry.name, detail === 0)}
						onkeydown={moved}
					/>
				{/each}
			</ul>
			{#if shown < results.length}
				<div class="foot" bind:this={foot}><Button variant="secondary" onclick={() => (shown += pageSize)}>More icons</Button></div>
			{/if}
		{/if}
	</section>

	{#if beside && chosen}
		<!-- svelte-ignore a11y_no_noninteractive_tabindex -->
		<aside bind:this={panel} tabindex="-1" aria-label={chosen.name}>
			<IconDetail entry={chosen} {store} onClose={() => void choose(undefined)} />
		</aside>
	{/if}
</div>
{#if size.known && !beside}
	<ModalBottomSheet visible={chosen !== undefined} onDismissRequest={() => void choose(undefined)} paneTitle={kept?.name}>
		{#if kept}<IconDetail entry={kept} {store} onClose={() => void choose(undefined)} />{/if}
	</ModalBottomSheet>
{/if}

<style>
	.page {
		--tools: 88px;
		display: flex;
		align-items: flex-start;
	}
	section {
		flex: 1;
		min-width: 0;
		padding-bottom: var(--k-spacing-xl);
	}
	header {
		display: flex;
		flex-wrap: wrap;
		align-items: center;
		justify-content: space-between;
		gap: var(--k-spacing-sm);
		padding: var(--k-spacing-lg) var(--k-spacing-lg) 0;
	}
	h1 {
		margin: 0;
		font: var(--k-type-headline-small-weight) var(--k-type-headline-small-size) / var(--k-type-headline-small-line-height) var(--k-font-text);
	}
	.tools {
		position: sticky;
		z-index: 1;
		top: calc(var(--bar) + env(safe-area-inset-top, 0px));
		display: grid;
		grid-template-columns: minmax(0, 480px) 200px;
		gap: var(--k-spacing-xs) var(--k-spacing-sm);
		align-items: center;
		padding: var(--k-spacing-sm) var(--k-spacing-lg);
		background: var(--k-colour-background);
	}
	.count {
		grid-column: 1 / -1;
		color: var(--k-colour-content-muted);
		font: var(--k-type-label-small-weight) var(--k-type-label-small-size) / var(--k-type-label-small-line-height) var(--k-font-text);
	}
	.count:empty {
		position: absolute;
	}
	ul {
		display: grid;
		grid-template-columns: repeat(auto-fill, minmax(104px, 1fr));
		margin: 0;
		/* A cell has room round it already, and what is in it lines up with the search. */
		padding: 0 calc(var(--k-spacing-lg) - 4px);
		list-style: none;
	}
	.foot {
		display: flex;
		justify-content: center;
		padding: var(--k-spacing-lg);
	}
	aside {
		position: sticky;
		top: calc(var(--bar) + env(safe-area-inset-top, 0px));
		flex: none;
		box-sizing: border-box;
		width: 360px;
		height: calc(100dvh - var(--bar) - env(safe-area-inset-top, 0px));
		overflow: hidden auto;
		border-inline-start: var(--k-sizing-border-width) solid var(--k-colour-outline-subtle);
		outline: none;
		/* The list gives up the room at once, and lays itself out again once. */
		animation: arrive var(--k-motion-spring-gentle);
	}
	@keyframes arrive {
		from {
			opacity: 0;
			translate: calc(48px * var(--k-direction, 1) * var(--k-motion-amount)) 0;
		}
	}
	@media (width >= 720px) {
		header :global(.narrow-only) {
			display: none;
		}
	}
	@media (width < 600px) {
		.page {
			--tools: 148px;
		}
		header {
			padding: var(--k-spacing-md) var(--k-spacing-md) 0;
		}
		.tools {
			grid-template-columns: minmax(0, 1fr);
			padding-inline: var(--k-spacing-md);
		}
		ul {
			padding-inline: calc(var(--k-spacing-md) - 4px);
		}
	}
	/* A phone on its side has no height to give it. */
	@media (height < 500px) {
		.page {
			--tools: 0px;
		}
		.tools {
			position: static;
		}
	}
</style>
