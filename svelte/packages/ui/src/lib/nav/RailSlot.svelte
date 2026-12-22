<!-- A rail's header or footer: a column whose narrow children are in the middle of the column its glyphs are in. -->
<script lang="ts">
	import type { Snippet } from 'svelte';
	import { enclosingTheme } from '../theme/context.svelte.ts';
	import { componentDefaults } from '../theme/generated/tokens.ts';
	import { provideRailColumn } from './nav-expansion.ts';

	let { children }: { children: Snippet } = $props();
	const choices = enclosingTheme()?.choices;
	provideRailColumn(() => choices?.tokens.componentDefaults?.navInlineGlyph ?? componentDefaults.navInlineGlyph);
</script>

<div class="slot">{@render children()}</div>

<style>
	.slot {
		display: flex;
		flex: none;
		flex-direction: column;
		align-items: flex-start;
		padding-inline-start: var(--k-spacing-sm);
	}
	/* Moved rather than laid out there, because only a movement can be a share of the child's own width. */
	.slot > :global(*) {
		max-width: 100%;
		translate: calc(var(--k-direction, 1) * max(0px, (var(--k-nav-inline-glyph) - 100%) / 2));
	}
</style>
