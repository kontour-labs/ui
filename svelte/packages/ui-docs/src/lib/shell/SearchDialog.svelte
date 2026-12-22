<script lang="ts">
	import site from 'virtual:kontour-docs/site';
	import { goto } from '$app/navigation';
	import { Dialog, SearchField, Text } from '@kontour-labs/ui';
	import { base } from '#content/site-address.ts';
	import type { SearchEntry } from '#content/types.ts';
	import { search, type Result } from './search.ts';

	let { visible = $bindable(false) }: { visible?: boolean } = $props();

	const uid = $props.id();
	let query = $state('');
	let entries = $state.raw<SearchEntry[]>();
	let failed = $state(false);
	let active = $state(0);
	const results = $derived(entries ? search(entries, query) : []);
	const chosen = $derived(Math.min(active, results.length - 1));

	// Only once somebody searches: it is every word of the documentation.
	$effect(() => {
		if (!visible || entries) return;
		failed = false;
		fetch(`${base}/search.json`)
			.then((response) => (response.ok ? response.json() : Promise.reject(new Error(response.statusText))))
			.then((found: SearchEntry[]) => (entries = found))
			.catch(() => (failed = true));
	});

	const address = ({ entry }: Result) => `${base}/${entry.path}${entry.at ? `#${entry.at}` : ''}`;
	const place = ({ entry }: Result) => (entry.at ? site.pages[entry.path]!.label : (site.pages[entry.path]!.family ?? 'Guides'));

	function pressed(event: KeyboardEvent) {
		if (event.isComposing) return;
		const step = event.key === 'ArrowDown' ? 1 : event.key === 'ArrowUp' ? -1 : 0;
		if (step && results.length) {
			event.preventDefault();
			active = (chosen + step + results.length) % results.length;
			document.getElementById(`${uid}-${active}`)?.scrollIntoView({ block: 'nearest' });
		} else if (event.key === 'Enter' && results[chosen]) {
			event.preventDefault();
			visible = false;
			void goto(address(results[chosen]));
		}
	}
	const status = $derived(
		failed ? 'The search didn’t load. Close this and try again.' : !query.trim() ? '' : !entries ? 'Loading…' : results.length ? '' : `Nothing about “${query.trim()}”`,
	);
</script>

<Dialog bind:visible aria-label="Search" class="docs-search">
	<SearchField
		bind:value={() => query, (value) => ((query = value), (active = 0))}
		placeholder="Search the documentation"
		autofocus
		role="combobox"
		aria-expanded={results.length > 0}
		aria-controls="{uid}-results"
		aria-activedescendant={results.length ? `${uid}-${chosen}` : undefined}
		autocomplete="off"
		spellcheck="false"
		onkeydown={pressed}
	/>
	<ul id="{uid}-results" role="listbox" aria-label="Results" hidden={!results.length}>
		{#each results as result, at (address(result))}
			<li role="option" id="{uid}-{at}" aria-selected={at === chosen}>
				<a href={address(result)} tabindex="-1" onclick={() => (visible = false)} onpointermove={() => (active = at)}>
					<Text textStyle="labelLarge">{result.entry.title}</Text>
					<Text textStyle="labelSmall" colour="contentMuted" class="place">{place(result)}</Text>
					<Text textStyle="bodySmall" colour="contentMuted" class="words" maxLines={2}>{result.excerpt}</Text>
				</a>
			</li>
		{/each}
	</ul>
	<div role="status">{#if status}<Text colour="contentMuted">{status}</Text>{/if}</div>
</Dialog>

<style>
	ul {
		display: grid;
		gap: 2px;
		margin: 0;
		padding: 0;
		list-style: none;
	}
	ul[hidden] {
		display: none;
	}
	a {
		display: grid;
		grid-template-columns: 1fr auto;
		gap: var(--k-spacing-xxs) var(--k-spacing-sm);
		align-items: baseline;
		padding: var(--k-spacing-sm);
		border-radius: var(--k-shape-small);
		color: inherit;
		text-decoration: none;
	}
	a :global(.words) {
		grid-column: 1 / -1;
	}
	[aria-selected='true'] a {
		background: var(--k-colour-surface-sunken);
		outline: calc(var(--k-high-contrast) * 2px) solid var(--k-colour-content);
	}
</style>
