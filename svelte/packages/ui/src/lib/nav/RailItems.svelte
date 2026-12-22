<!-- The destinations of a rail, which scroll where they don't fit, and the marker that goes between them. -->
<script lang="ts">
	import { onMount, type Snippet } from 'svelte';
	import SelectionIndicatorBox from '../foundation/SelectionIndicatorBox.svelte';
	import { SelectionIndicatorState } from '../foundation/selection-indicator.ts';
	import { MarkerDrag, type NavMarkerDrag } from './marker-drag.svelte.ts';
	import { NavKeys, provideNavSurface } from './nav-surface.svelte.ts';

	interface Props {
		children: Snippet;
		itemAlignment?: 'top' | 'centre' | 'bottom';
		markerDrag: NavMarkerDrag;
		revealSelected: boolean;
		/** Whether there is room for words. */
		room?: boolean;
		words?: boolean;
		settled?: boolean;
		reveal?: number;
		afterClick?: () => void;
	}
	let { children, itemAlignment = 'top', markerDrag, revealSelected, room = true, words = true, settled = true, reveal = 1, afterClick }: Props = $props();

	let scroller = $state<HTMLElement>();
	const marked = new SelectionIndicatorState();
	const drag = new MarkerDrag({ vertical: true, mode: () => markerDrag, indicator: marked, scroller: () => scroller, afterChoice: () => afterClick?.() });
	provideNavSurface({
		kind: 'rail',
		keys: new NavKeys(),
		drag,
		nest: 0,
		hidden: false,
		get room() {
			return room;
		},
		get words() {
			return words;
		},
		get settled() {
			return settled;
		},
		get reveal() {
			return reveal;
		},
		get afterClick() {
			return afterClick;
		},
	});

	// Once, as it arrives: after that where it is scrolled to is the reader's.
	onMount(() => {
		const box = scroller;
		const row = box?.querySelector<HTMLElement>('[data-k-indicator-selected]');
		if (!revealSelected || !box || !row) return;
		const [outer, inner] = [box.getBoundingClientRect(), row.getBoundingClientRect()];
		const margin = inner.height / 2;
		if (inner.top - margin < outer.top) box.scrollTop += inner.top - margin - outer.top;
		else if (inner.bottom + margin > outer.bottom) box.scrollTop += inner.bottom + margin - outer.bottom;
	});
</script>

<div class="scroller" bind:this={scroller} data-align={itemAlignment}>
	<div class="fit">
		<SelectionIndicatorBox state={marked} sizing={{ inset: { horizontal: 4, vertical: 0 } }}>
			{#snippet indicator()}<div class="marker"></div>{/snippet}
			<div class="rows" {@attach drag.row}>{@render children()}</div>
		</SelectionIndicatorBox>
	</div>
</div>

<style>
	.scroller {
		display: flex;
		flex: 1;
		flex-direction: column;
		min-height: 0;
		/* As far as the rail's own edges, so that a focus ring isn't cut off. */
		margin-inline: calc(var(--_edge) * -1);
		padding-inline: var(--_edge);
		overflow: hidden auto;
		overscroll-behavior: contain;
		/* One that took room would push the glyphs off the middle of a narrow rail. */
		scrollbar-width: none;
	}
	.fit {
		flex: none;
	}
	.scroller[data-align='centre'] > .fit {
		margin-block: auto;
	}
	.scroller[data-align='bottom'] > .fit {
		margin-block-start: auto;
	}
	.rows {
		display: flex;
		flex-direction: column;
		gap: var(--k-spacing-xxs);
	}
	.marker {
		box-sizing: border-box;
		border: calc(var(--k-high-contrast) * var(--k-sizing-border-width)) solid var(--k-colour-accent-solid);
		border-radius: var(--k-shape-capsule);
		corner-shape: var(--k-corner-shape-capsule);
		background-color: var(--k-nav-indicator);
	}
</style>
