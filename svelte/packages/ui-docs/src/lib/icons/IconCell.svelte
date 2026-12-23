<script lang="ts">
	import { pressable } from '@kontour-labs/ui';
	import Glyph from './Glyph.svelte';
	import type { IconEntry, IconStyle } from './icon-index.ts';
	import type { IconStore } from './icon-store.svelte.ts';

	let {
		entry,
		style,
		store,
		selected,
		onclick,
		onkeydown,
	}: {
		entry: IconEntry;
		style: IconStyle;
		store: IconStore;
		selected: boolean;
		onclick: (event: MouseEvent) => void;
		onkeydown: (event: KeyboardEvent) => void;
	} = $props();

	/** Near enough to being seen for its paths to be fetched. */
	let near = $state(false);
	$effect(() => {
		if (near) void store.ask(style, entry);
	});
	function watched(element: HTMLElement) {
		const watching = new IntersectionObserver(([seen]) => (near = seen!.isIntersecting), { rootMargin: '200px' });
		watching.observe(element);
		return () => watching.disconnect();
	}
</script>

<li {@attach watched}>
	<button type="button" data-icon={entry.name} aria-expanded={selected} {onclick} {onkeydown} {@attach pressable({ minimumTouchTarget: false })}>
		<span class="glyph"><Glyph paths={store.paths(style, entry)} /></span>
		<span class="name">{entry.name}</span>
	</button>
</li>

<style>
	/* One that is out of sight isn't laid out or drawn, which is most of them once a reader
	   has scrolled. That cuts off what reaches outside it, so the room for the focus ring is its own. */
	li {
		display: flex;
		padding: 4px;
		content-visibility: auto;
		contain-intrinsic-size: auto 92px;
	}
	button {
		display: flex;
		flex: 1;
		flex-direction: column;
		align-items: center;
		gap: var(--k-spacing-xs);
		min-width: 0;
		/* The search stays at the top, over what is scrolled to. */
		scroll-margin-top: var(--tools, 0px);
		padding: var(--k-spacing-sm) var(--k-spacing-xs);
		border: 0;
		border-radius: var(--k-shape-medium);
		background: none;
		color: var(--k-colour-content);
		font: inherit;
	}
	.glyph {
		flex: none;
		width: 28px;
		height: 28px;
	}
	.name {
		display: -webkit-box;
		overflow: hidden;
		max-width: 100%;
		-webkit-box-orient: vertical;
		-webkit-line-clamp: 2;
		line-clamp: 2;
		color: var(--k-colour-content-muted);
		font: var(--k-type-label-small-weight) var(--k-type-label-small-size) / var(--k-type-label-small-line-height) var(--k-font-text);
		overflow-wrap: anywhere;
	}
	[aria-expanded='true'],
	[aria-expanded='true'] .name {
		color: var(--k-colour-accent-on-container);
	}
	[aria-expanded='true'] {
		background: var(--k-colour-accent-container);
		outline: calc(var(--k-high-contrast) * 2px) solid currentColor;
	}
</style>
