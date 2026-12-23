<script lang="ts">
	import { Tag, Text } from '@kontour-labs/ui';
	import type { ApiEntry, Library } from '#content/types.ts';

	let { entry, library }: { entry: ApiEntry; library: Library } = $props();
	const kinds: Record<string, string> = { composable: '@Composable', component: 'Component', class: 'Class' };
</script>

<section class="entry">
	<div class="head">
		<Text as="h3" textStyle="titleSmall" style="font-family: var(--k-font-mono)">{entry.name}</Text>
		{#if kinds[entry.kind]}<Tag tone="accent">{kinds[entry.kind]}</Tag>{/if}
		{#if entry.reference}<a href={entry.reference} rel="external">reference</a>{/if}
	</div>
	{#if entry.about}<Text colour="contentMuted">{entry.about}</Text>{/if}
	{#if entry.params.length}
		<dl>
			{#each entry.params as param (param.name)}
				<div class="row">
					<dt>{param.name}</dt>
					<dd class="type"><code>{param.type}</code></dd>
					<dd class="fallback">
						{#if param.default !== null}<code>= {param.default}</code>{:else}{param.optional ? 'optional' : 'required'}{/if}
					</dd>
					{#if param.doc}<dd class="doc">{param.doc}</dd>{/if}
				</div>
			{/each}
		</dl>
	{:else}
		<Text colour="contentMuted">{library === 'svelte' ? 'No props of its own.' : 'No parameters.'}</Text>
	{/if}
	{#each entry.choices as choice (choice.name)}
		<p class="choices"><code>{choice.name}: {choice.values.map((value) => (library === 'svelte' ? `'${value}'` : value)).join(', ')}</code></p>
	{/each}
</section>

<style>
	.entry {
		display: grid;
		gap: var(--k-spacing-xs);
		container-type: inline-size;
	}
	.head {
		display: flex;
		flex-wrap: wrap;
		align-items: center;
		gap: var(--k-spacing-xs) var(--k-spacing-sm);
	}
	a {
		color: var(--k-colour-accent-solid);
		font-size: var(--k-type-label-medium-size);
	}
	dl {
		margin: 0;
		padding: var(--k-spacing-xxs) var(--k-spacing-sm);
		border-radius: var(--k-shape-small);
		background: var(--k-colour-surface-sunken);
		font-size: var(--k-type-body-small-size);
		line-height: 1.5;
	}
	.row {
		display: grid;
		gap: 2px var(--k-spacing-sm);
		padding-block: var(--k-spacing-xs);
		overflow-wrap: anywhere;
	}
	.row + .row {
		border-top: var(--k-sizing-border-width) solid var(--k-colour-outline-subtle);
	}
	dt,
	code {
		font-family: var(--k-font-mono);
		font-size: 0.95em;
	}
	dt {
		font-weight: 600;
	}
	dd {
		margin: 0;
	}
	.doc,
	.choices,
	.fallback:not(:has(code)) {
		color: var(--k-colour-content-muted);
	}
	.choices {
		margin: 0;
		font-size: var(--k-type-body-small-size);
	}
	/* Under this three columns can't hold a phrase, and a list of names is read down. */
	@container (width >= 560px) {
		.row {
			grid-template-columns: 1fr 1.7fr 1.3fr;
		}
		.doc {
			grid-column: 1 / -1;
		}
	}
</style>
