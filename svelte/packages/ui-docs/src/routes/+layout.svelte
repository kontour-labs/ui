<script lang="ts">
	import { onMount } from 'svelte';
	import { afterNavigate, goto } from '$app/navigation';
	import { navigating, page } from '$app/state';
	import { IconAdjustmentsHorizontal, IconApi, IconIcons, IconLayoutGrid, IconMenu2, IconSearch } from '@tabler/icons-svelte-runes';
	import { IconButton, KontourTheme, ModalNavRail, NavDivider, NavItem, NavRail, OverlayHost, Popover, squareShapes } from '@kontour-labs/ui';
	import '@kontour-labs/ui/fonts.css';
	import { base } from '#content/site-address.ts';
	import { provideSettings, Settings } from '#lib/settings.svelte.ts';
	import Index from '#lib/shell/Index.svelte';
	import LibrarySwitch from '#lib/shell/LibrarySwitch.svelte';
	import SearchDialog from '#lib/shell/SearchDialog.svelte';
	import SettingsPanel from '#lib/shell/SettingsPanel.svelte';
	import '#lib/site.css';

	let { children } = $props();

	const settings = new Settings();
	provideSettings(settings);

	let menu = $state(false);
	let display = $state(false);
	let searching = $state(false);
	let running = $state(false);

	const pathOf = (url: { pathname: string }) => url.pathname.slice(base.length + 1).replace(/\/$/, '');
	const at = $derived(pathOf(page.url));
	/** The page that was asked for, which the bars mark at once, though it may still be on its way. */
	const asked = $derived(navigating.to ? pathOf(navigating.to.url) : at);
	// The icons and the gallery want the whole width, and are of no family.
	const wide = $derived(at === 'icons' || at === 'gallery');

	onMount(() => {
		settings.start(new URL(location.href));
		settings.show();
		running = true;
		// For the tests, which have to know when a press will be heard.
		document.documentElement.dataset['hydrated'] = '';
	});
	afterNavigate(() => (menu = false));
	// The library goes in the address, so that a link copied from it opens the same.
	$effect(() => {
		if (!running) return;
		// Heard again for each page, but read from the window: a page puts things of its own in
		// the address without leaving, and `page.url` stays what it was opened with.
		void page.url;
		const to = settings.address(location.href);
		if (to.href !== location.href) queueMicrotask(() => void goto(to, { state: page.state, shallow: true, replace: true }));
	});

	function pressed(event: KeyboardEvent) {
		const typing = (event.target as HTMLElement).closest?.('input, textarea, select, [contenteditable]');
		if ((event.key === 'k' && (event.metaKey || event.ctrlKey)) || (event.key === '/' && !typing && !event.metaKey && !event.ctrlKey)) {
			event.preventDefault();
			searching = true;
		}
	}
	const { choices } = $derived(settings);
</script>

<svelte:window onkeydown={pressed} />

<KontourTheme
	darkTheme={choices.dark}
	contrast={choices.highContrast ? 'high' : undefined}
	reduceMotion={choices.reduceMotion ? true : undefined}
	shapes={choices.square ? squareShapes({ corner: 4 }) : undefined}
	hapticsLevel={choices.haptics}
>
	<OverlayHost>
		<a class="skip" href="#the-page">Skip to the page</a>
		<header>
			<div class={['menu', wide && 'always']}>
				<IconButton icon={IconMenu2} aria-label="Every page" onclick={() => (menu = true)} />
			</div>
			<a class="brand" href="{base}/">Kontour UI</a>
			<div class="space"></div>
			<LibrarySwitch class="wide-only" />
			<IconButton icon={IconSearch} aria-label="Search" aria-keyshortcuts="/ Meta+K Control+K" onclick={() => (searching = true)} />
			<div class="wide-only links">
				<IconButton icon={IconLayoutGrid} aria-label="Gallery" href="{base}/gallery" variant={asked === 'gallery' ? 'tertiary' : 'ghost'} />
				<IconButton icon={IconIcons} aria-label="Icons" href="{base}/icons" variant={asked === 'icons' ? 'tertiary' : 'ghost'} />
				<IconButton icon={IconApi} aria-label="API reference for Compose" href="{base}/api/index.html" rel="external" />
			</div>
			<div class="anchor">
				<IconButton icon={IconAdjustmentsHorizontal} aria-label="Display settings" aria-expanded={display} onclick={() => (display = !display)} />
				<Popover bind:visible={display} alignment="end" maxWidth={360} aria-label="Display settings"><SettingsPanel /></Popover>
			</div>
		</header>
		<div class="body">
			{#if !wide}
				<div class="index">
					<NavRail expanded expandedWidth={320} colours={{ container: 'background' }}><Index path={asked || undefined} /></NavRail>
				</div>
			{/if}
			<main id="the-page" tabindex="-1">{@render children()}</main>
		</div>
		<ModalNavRail bind:visible={menu} width={320}>
			<NavItem label="Gallery" icon={IconLayoutGrid} href="{base}/gallery" match="page" selected={asked === 'gallery'} />
			<NavItem label="Icons" icon={IconIcons} href="{base}/icons" match="page" selected={asked === 'icons'} />
			<NavItem label="API reference for Compose" icon={IconApi} href="{base}/api/index.html" rel="external" />
			<NavDivider />
			<Index path={asked || undefined} />
		</ModalNavRail>
		<SearchDialog bind:visible={searching} />
	</OverlayHost>
</KontourTheme>

<style>
	header {
		position: sticky;
		z-index: 2;
		top: 0;
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xs);
		box-sizing: border-box;
		height: calc(var(--bar) + env(safe-area-inset-top, 0px));
		padding: env(safe-area-inset-top, 0px) max(var(--k-spacing-md), env(safe-area-inset-right, 0px)) 0 max(var(--k-spacing-md), env(safe-area-inset-left, 0px));
		border-bottom: var(--k-sizing-border-width) solid var(--k-colour-outline-subtle);
		background: var(--k-colour-background);
	}
	.brand {
		color: inherit;
		font: var(--k-type-title-medium-weight) var(--k-type-title-medium-size) / 1.4 var(--k-font-text);
		text-decoration: none;
		white-space: nowrap;
	}
	.space {
		flex: 1;
	}
	.links {
		display: flex;
		gap: var(--k-spacing-xs);
	}
	.anchor {
		position: relative;
	}
	.body {
		display: flex;
		align-items: flex-start;
	}
	.index {
		position: sticky;
		top: calc(var(--bar) + env(safe-area-inset-top, 0px));
		flex: none;
		height: calc(100dvh - var(--bar) - env(safe-area-inset-top, 0px));
		border-inline-end: var(--k-sizing-border-width) solid var(--k-colour-outline-subtle);
	}
	main {
		flex: 1;
		min-width: 0;
		outline: none;
	}
	.skip {
		position: fixed;
		z-index: 3;
		top: var(--k-spacing-xs);
		inset-inline-start: var(--k-spacing-xs);
		padding: var(--k-spacing-xs) var(--k-spacing-md);
		border-radius: var(--k-shape-small);
		background: var(--k-colour-surface-inverse);
		color: var(--k-colour-on-surface-inverse);
	}
	.skip:not(:focus) {
		clip-path: inset(50%);
	}
	/* By the window and in CSS, because these are files: nothing knew how wide it is. */
	@media (width >= 840px) {
		.menu:not(.always) {
			display: none;
		}
	}
	@media (width < 840px) {
		.index {
			display: none;
		}
	}
	@media (width < 720px) {
		header :global(.wide-only) {
			display: none;
		}
	}
</style>
