<script lang="ts">
	import { IconArrowLeft, IconArrowRight, IconFileText } from '@tabler/icons-svelte-runes';
	import { Callout, Icon, Text } from '@kontour-labs/ui';
	import { base } from '#content/site-address.ts';
	import ApiTable from '#lib/docs/ApiTable.svelte';
	import CodeBlock from '#lib/docs/CodeBlock.svelte';
	import Contents from '#lib/docs/Contents.svelte';
	import DemoCard from '#lib/docs/DemoCard.svelte';
	import Scroller from '#lib/docs/Scroller.svelte';
	import Head from '#lib/shell/Head.svelte';
	import LibrarySwitch from '#lib/shell/LibrarySwitch.svelte';

	let { data } = $props();
	const doc = $derived(data.page);
	// The API's name in the list is one of the page's own only if the page hasn't a heading called that.
	const tables = $derived((['compose', 'svelte'] as const).filter((library) => doc.api[library].length > 0));
	const headings = $derived([
		...doc.blocks.flatMap((block) => (block.kind === 'heading' ? [{ id: block.id, text: block.text, level: block.level, ...(block.library && { library: block.library }) }] : [])),
		...tables.map((library) => ({ id: library === 'svelte' ? 'api-svelte' : 'api', text: 'API', level: 3, ...(doc.inSvelte && { library }) })),
	]);
</script>

<Head title={doc.title} description={doc.summary} path={doc.path} />

<div class="page">
	<article>
		<header>
			<LibrarySwitch class="narrow-only" />
			<h1 data-for={doc.svelteTitle ? 'compose' : undefined}>{doc.title}</h1>
			{#if doc.svelteTitle}<h1 data-for="svelte">{doc.svelteTitle}</h1>{/if}
			<a class="text" href="{base}/md/{doc.path}.md" rel="external"><Icon icon={IconFileText} size={18} />Open as text</a>
		</header>

		{#if !doc.inSvelte}
			<div data-for="svelte"><Callout>Not in the Svelte library yet. It is coming before 0.6.0, and what follows is the Compose one.</Callout></div>
		{/if}
		{#key doc.path}
			{#each data.demos as demo (demo.name)}<DemoCard {demo} titled={data.demos.length > 1} />{/each}
		{/key}

		{#each doc.blocks as block, at (`${doc.path}:${at}`)}
			<div data-for={block.library} class="block">
				{#if block.kind === 'prose'}
					<div class="prose">{@html block.html}</div>
				{:else if block.kind === 'heading'}
					<svelte:element this={`h${Math.min(6, Math.max(2, block.level - 1))}`} id={block.id} class={['heading', `level-${block.level}`]}>
						{@html block.html}
						<a class="to" href="#{block.id}" aria-label="Link to “{block.text}”">#</a>
					</svelte:element>
				{:else if block.kind === 'code'}
					<CodeBlock html={block.html} language={block.language} />
				{:else if block.kind === 'table'}
					<Scroller label="Table" class="prose">{@html block.html}</Scroller>
				{:else}
					<Callout><div class="prose">{@html block.html}</div></Callout>
				{/if}
			</div>
		{/each}

		{#each tables as library (library)}
			<section class="api" data-for={doc.inSvelte ? library : undefined}>
				<h2 id={library === 'svelte' ? 'api-svelte' : 'api'} class="heading level-2">API</h2>
				{#each doc.api[library] as entry, at (at)}<ApiTable {entry} {library} />{/each}
			</section>
		{/each}

		<nav class="beside" aria-label="The pages either side">
			{#if doc.previous}<a rel="prev" href="{base}/{doc.previous.path}"><Icon icon={IconArrowLeft} size={18} />{doc.previous.label}</a>{/if}
			{#if doc.next}<a rel="next" href="{base}/{doc.next.path}">{doc.next.label}<Icon icon={IconArrowRight} size={18} /></a>{/if}
		</nav>
	</article>
	{#if headings.length > 1}<aside><Contents {headings} /></aside>{/if}
</div>

<style>
	.page {
		display: flex;
		justify-content: center;
		gap: var(--k-spacing-xl);
		padding: var(--k-spacing-xl) var(--k-spacing-xl) var(--k-spacing-xxl);
	}
	article {
		display: grid;
		flex: 0 1 760px;
		grid-template-columns: minmax(0, 1fr);
		align-content: start;
		gap: var(--k-spacing-md);
		min-width: 0;
	}
	h1 {
		margin: 0;
		font: var(--k-type-display-small-weight) var(--k-type-display-small-size) / var(--k-type-display-small-line-height) var(--k-font-text);
		letter-spacing: var(--k-type-display-small-tracking);
		overflow-wrap: anywhere;
	}
	header {
		display: grid;
		justify-items: start;
		gap: var(--k-spacing-xs);
	}
	.text,
	.beside a {
		display: inline-flex;
		align-items: center;
		gap: var(--k-spacing-xs);
		min-height: 44px;
		color: var(--k-colour-content-muted);
		text-decoration: none;
	}
	:is(.text, .beside a):hover {
		color: var(--k-colour-content);
	}
	.heading {
		margin: var(--k-spacing-md) 0 0;
		font: var(--k-type-headline-small-weight) var(--k-type-headline-small-size) / var(--k-type-headline-small-line-height) var(--k-font-text);
	}
	.level-3 {
		font-size: var(--k-type-title-large-size);
	}
	.level-4 {
		font-size: var(--k-type-title-medium-size);
	}
	.heading :global(code) {
		font-family: var(--k-font-mono);
		font-size: 0.92em;
	}
	.to {
		margin-inline-start: 0.3em;
		color: var(--k-colour-content-muted);
		text-decoration: none;
		opacity: 0;
	}
	.heading:hover .to,
	.to:focus-visible {
		opacity: 1;
	}
	.api {
		display: grid;
		gap: var(--k-spacing-lg);
	}
	.beside {
		display: flex;
		flex-wrap: wrap;
		justify-content: space-between;
		margin-top: var(--k-spacing-lg);
		border-top: var(--k-sizing-border-width) solid var(--k-colour-outline-subtle);
	}
	[rel='next'] {
		margin-inline-start: auto;
	}
	.beside :global(svg) {
		scale: var(--k-direction, 1) 1;
	}
	aside {
		position: sticky;
		top: calc(var(--bar) + var(--k-spacing-xl));
		flex: none;
		align-self: flex-start;
		width: 220px;
		max-height: calc(100dvh - var(--bar) - 2 * var(--k-spacing-xl));
		overflow-y: auto;
	}
	@media (width < 1280px) {
		aside {
			display: none;
		}
	}
	@media (width < 840px) {
		.page {
			padding-inline: var(--k-spacing-md);
			padding-top: var(--k-spacing-md);
		}
	}
	@media (width >= 720px) {
		header :global(.narrow-only) {
			display: none;
		}
	}
	@media (width < 720px) {
		h1 {
			margin-top: var(--k-spacing-xs);
		}
	}
	@media (hover: none) {
		.to {
			opacity: 1;
		}
	}
</style>
