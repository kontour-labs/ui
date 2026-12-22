<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { SheetState } from './sheet-state.svelte.ts';

	export interface DragHandleProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** The sheet it moves. The one it is in, where this is left out. */
		state?: SheetState;
		/** What a screen reader hears it will do, for a sheet that can be taller. */
		expandLabel?: string;
		/** The same for one that is as tall as it goes. */
		collapseLabel?: string;
	}
</script>

<script lang="ts">
	import type { MouseEventHandler } from 'svelte/elements';
	import { useTheme } from '../theme/context.svelte.ts';
	import { isHidden } from './sheet-detent.ts';
	import { handleKey, handleMoves } from './sheet-handle.ts';
	import { enclosingSheet } from './sheet-state.svelte.ts';

	const theme = useTheme();
	const round = enclosingSheet();
	let { state: sheet = round, expandLabel = theme.strings.expandSheet, collapseLabel = theme.strings.collapseSheet, ...rest }: DragHandleProps = $props();

	const moves = $derived(sheet && handleMoves(sheet));
	/** By what it was given and not where it is, or it would lose the focus as it got to its tallest. */
	const steps = $derived(sheet !== undefined && sheet.detents.filter((each) => !isHidden(each)).length > 1);
	const tallest = $derived(sheet !== undefined && sheet.currentDetent.id === sheet.detents.at(-1)!.id);
	const label = $derived(steps ? (tallest ? collapseLabel : expandLabel) : moves?.dismiss ? theme.strings.close : undefined);

	const onkeydown = (event: KeyboardEvent) => {
		if (!sheet || !steps || event.altKey || event.ctrlKey || event.metaKey) return;
		const to = handleKey(event.key, sheet);
		if (to === undefined) return;
		event.preventDefault();
		if (to) void sheet.animateTo(to);
	};

	// A finger or a mouse on the handle is there to drag it, and its click does
	// nothing. A screen reader's is a click with no press before it, or one of no size.
	let byHand = false;
	const onpointerdown = (event: PointerEvent) => (byHand = event.width > 0 && event.height > 0 && !(event.pointerType === 'mouse' && event.width === 1 && event.pressure === 0));
	const onclick: MouseEventHandler<HTMLElement> = (event) => {
		const pressed = byHand && event.detail > 0;
		byHand = false;
		if (pressed || !sheet || !moves) return;
		if (!steps) {
			if (moves.dismiss) void sheet.hide();
		} else if (tallest || !moves.expand) {
			if (moves.collapse) void sheet.partialExpand();
		} else {
			void sheet.expand();
		}
	};
</script>

<!--
@component
The bar at the top of a sheet that says it can be dragged. Every sheet has one
already, so this is for a sheet's `dragHandle`, to put another in its place.

It isn't what is dragged: the whole sheet is. For a reader who can't drag, it is a
button that makes the sheet taller or shorter, and the arrow keys take it from
one of its places to the next.
-->
{#if sheet}
	<!-- The same element whatever it can do now, because one that a finger is on can't be changed for another. -->
	<button
		{...rest}
		type="button"
		class={['handle', rest.class]}
		data-k-sheet-handle
		tabindex={steps ? 0 : -1}
		aria-label={label}
		aria-hidden={label === undefined || undefined}
		{onkeydown}
		{onpointerdown}
		{onclick}
	>
		<span class="bar"></span>
	</button>
{:else}
	<div {...rest} class={['handle', rest.class]} data-k-sheet-handle><span class="bar"></span></div>
{/if}

<style>
	.handle {
		display: flex;
		align-items: center;
		justify-content: center;
		box-sizing: border-box;
		width: 100%;
		min-height: 24px;
		margin: 0;
		padding: 0;
		border: 0;
		outline: none;
		background: none;
		color: inherit;
		appearance: none;
		cursor: ns-resize;
		touch-action: none;
		user-select: none;
		-webkit-user-select: none;
		-webkit-tap-highlight-color: transparent;
	}
	.bar {
		width: 36px;
		height: 4px;
		border-radius: var(--k-shape-capsule);
		background-color: var(--k-colour-outline-strong);
		transition:
			width var(--k-motion-spring-bouncy),
			background-color var(--k-motion-tween-fast);
	}
	.handle:active > .bar {
		width: 48px;
		background-color: var(--k-colour-content-muted);
	}
	@media (hover: hover) {
		.handle:hover > .bar {
			width: 48px;
			background-color: var(--k-colour-content-muted);
		}
	}
	/* Round the bar. Round the band, it would say that the sheet has the focus. */
	.handle:focus-visible > .bar {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}
</style>
