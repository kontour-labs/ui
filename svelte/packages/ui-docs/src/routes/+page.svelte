<script lang="ts">
	import site from 'virtual:kontour-docs/site';
	import { afterNavigate, goto } from '$app/navigation';
	import { Button, groupPosition, ListItem, Text } from '@kontour-labs/ui';
	import { base } from '#content/site-address.ts';
	import Head from '#lib/shell/Head.svelte';
	import LibrarySwitch from '#lib/shell/LibrarySwitch.svelte';

	const guides = site.families[0]!.pages.map((path) => site.pages[path]!);
	const ported = Object.values(site.pages).filter((page) => page.kind === 'component' && page.inSvelte).length;

	// `/ui/#tokens`, which was an address too, before 0.6.0. `app.html` sends on the ones with a slash.
	afterNavigate(({ to }) => {
		const path = to?.url.hash.slice(1).replace(/\/$/, '') ?? '';
		if (path in site.pages || path === 'gallery' || path === 'icons') void goto(`${base}/${path}`, { replace: true });
	});
</script>

<Head description="A design system for Compose Multiplatform and SvelteKit: {site.components} components, each running on its own page." path="" />

<div class="home">
	<LibrarySwitch class="narrow-only" />
	<h1>Kontour UI</h1>
	<Text as="p" textStyle="bodyLarge" colour="contentMuted" data-for="compose">
		A design system for Compose Multiplatform, built on Compose Foundation with no Material. {site.components} components, each with a page of its own.
	</Text>
	<Text as="p" textStyle="bodyLarge" colour="contentMuted" data-for="svelte">
		A design system for SvelteKit, in native HTML. {ported} of its {site.components} components are here so far, and each runs on its own page. The rest arrive before 0.6.0.
	</Text>
	<div class="ways">
		<Button href="{base}/installing">Install it</Button>
		<Button variant="secondary" href="{base}/components">All components</Button>
		<Button variant="secondary" href="{base}/gallery">Open the gallery</Button>
		<Button variant="secondary" href="{base}/icons">Browse the icons</Button>
	</div>
	<h2>Guides</h2>
	<div class="guides">
		{#each guides as page, at (page.path)}
			<ListItem label={page.title} supporting={page.summary} href="{base}/{page.path}" position={groupPosition(at, guides.length)} />
		{/each}
	</div>
</div>

<style>
	.home {
		display: grid;
		gap: var(--k-spacing-md);
		justify-items: start;
		max-width: 760px;
		padding: var(--k-spacing-xl);
	}
	h1 {
		margin: 0;
		font: var(--k-type-display-small-weight) var(--k-type-display-small-size) / var(--k-type-display-small-line-height) var(--k-font-text);
	}
	h2 {
		margin: var(--k-spacing-lg) 0 0;
		font: var(--k-type-title-medium-weight) var(--k-type-title-medium-size) / 1.4 var(--k-font-text);
	}
	.ways {
		display: flex;
		flex-wrap: wrap;
		gap: var(--k-spacing-sm);
	}
	.guides {
		display: grid;
		gap: var(--k-list-item-spacing);
		width: 100%;
	}
	@media (width < 840px) {
		.home {
			padding: var(--k-spacing-md);
		}
	}
	@media (width >= 720px) {
		.home :global(.narrow-only) {
			display: none;
		}
	}
</style>
