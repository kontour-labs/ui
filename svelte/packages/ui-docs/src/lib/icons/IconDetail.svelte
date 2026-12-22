<!-- One icon, large, in each style it has, with the lines that use it. -->
<script lang="ts">
	import { SheetHeader } from '@kontour-labs/ui';
	import { useSettings } from '#lib/settings.svelte.ts';
	import CodeLine from './CodeLine.svelte';
	import Glyph from './Glyph.svelte';
	import { styleNames, type IconEntry, type IconStyle } from './icon-index.ts';
	import type { IconStore } from './icon-store.svelte.ts';
	import { usage } from './usage.ts';

	let { entry, store, onClose }: { entry: IconEntry; store: IconStore; onClose: () => void } = $props();

	const settings = useSettings();
	const styles = $derived<IconStyle[]>(entry.at.filled === undefined ? ['outline'] : ['outline', 'filled']);
	$effect(() => {
		for (const style of styles) void store.ask(style, entry);
	});
</script>

<SheetHeader label={entry.name} {onClose} />
<div class="detail">
	<div class="tiles">
		{#each styles as style (style)}
			<figure>
				<div class="tile"><div class="glyph"><Glyph paths={store.paths(style, entry)} /></div></div>
				<figcaption>{styleNames[style]}</figcaption>
			</figure>
		{/each}
	</div>
	{#each styles as style (style)}
		<div class="lines">
			{#each usage(settings.library, entry.name, style) as { what, code } (code)}<CodeLine {what} {code} />{/each}
		</div>
	{/each}
	{#if entry.category}<p>Category: {entry.category}</p>{/if}
	{#if entry.tags.length}<p>Tagged: {entry.tags.join(', ')}</p>{/if}
</div>

<style>
	.detail {
		display: grid;
		grid-template-columns: minmax(0, 1fr);
		gap: var(--k-spacing-md);
		padding: 0 var(--k-spacing-md) max(var(--k-spacing-lg), var(--k-sheet-bottom, 0px));
	}
	.tiles {
		display: flex;
		gap: var(--k-spacing-md);
	}
	figure {
		display: grid;
		justify-items: center;
		gap: var(--k-spacing-xs);
		margin: 0;
	}
	.tile {
		display: grid;
		place-items: center;
		width: 96px;
		height: 96px;
		border-radius: var(--k-shape-large);
		background: var(--k-colour-surface-sunken);
	}
	.glyph {
		width: 48px;
		height: 48px;
	}
	.lines {
		display: grid;
		grid-template-columns: minmax(0, 1fr);
		gap: var(--k-spacing-xs);
	}
	figcaption,
	p {
		margin: 0;
		color: var(--k-colour-content-muted);
		font: var(--k-type-body-small-weight) var(--k-type-body-small-size) / var(--k-type-body-small-line-height) var(--k-font-text);
	}
</style>
