<script lang="ts" module>
	export interface PaneSeamProps {
		/** The first pane's share of the width. */
		share: number;
		/** The width of the panes together, in pixels, and 0 until it is known. */
		total: number;
		resizable: boolean;
		showDivider: boolean;
		/** The first pane's id. */
		controls: string;
		onShareChange: (share: number) => void;
		opacity?: number;
	}
</script>

<script lang="ts">
	import VerticalDivider from '../foundation/VerticalDivider.svelte';
	import { clamp } from '../interaction/clamp.ts';
	import { EndStopLatch } from '../interaction/detents.ts';
	import { useTheme } from '../theme/context.svelte.ts';
	import { paneRange, seamKeyTarget } from './pane-seam.ts';
	import { spokenName } from '../interaction/spoken-name.ts';
	import '../interaction/press.css';

	let { share, total, resizable, showDivider, controls, onShareChange, opacity }: PaneSeamProps = $props();

	const theme = useTheme();
	const range = $derived(paneRange(total));
	const at = $derived(clamp(share, ...range));

	const stop = new EndStopLatch();
	/** How far a drag has to come clear of a pane's least before meeting it again counts. */
	const release = 12;
	let held: { pointer: number; x: number; clear: number } | undefined;
	let dragging = $state(false);

	const isRtl = (element: Element) => getComputedStyle(element).direction === 'rtl';

	const down = (event: PointerEvent & { currentTarget: HTMLElement }) => {
		if (held || event.button !== 0) return;
		held = { pointer: event.pointerId, x: event.clientX, clear: 0 };
		dragging = true;
		event.currentTarget.setPointerCapture(event.pointerId);
		stop.arm();
	};
	const move = (event: PointerEvent & { currentTarget: HTMLElement }) => {
		if (!held || event.pointerId !== held.pointer || total <= 0) return;
		// Towards the end of the line, which is where the first pane grows.
		const along = (event.clientX - held.x) * (isRtl(event.currentTarget) ? -1 : 1);
		held.x = event.clientX;
		if (along === 0) return;
		const asked = share + along / total;
		const to = clamp(asked, ...range);
		onShareChange(to);
		if (to !== asked) {
			stop.reached(along > 0 ? 1 : -1);
			held.clear = 0;
		} else if ((held.clear += Math.abs(along)) >= release) stop.clear();
	};
	const up = (event: PointerEvent) => {
		if (event.pointerId !== held?.pointer) return;
		held = undefined;
		dragging = false;
		stop.arm();
	};
	const key = (event: KeyboardEvent & { currentTarget: HTMLElement }) => {
		if (event.ctrlKey || event.metaKey || event.altKey) return;
		const to = seamKeyTarget(event.key, at, range, isRtl(event.currentTarget));
		if (to === undefined) return;
		event.preventDefault();
		onShareChange(to);
	};
	const percent = (share: number) => Math.round(share * 1000) / 10;
</script>

{#if resizable}
	<!-- A separator that takes the focus is a control, ARIA's window splitter, which the compiler doesn't know. -->
	<!-- svelte-ignore a11y_no_noninteractive_tabindex, a11y_no_noninteractive_element_interactions -->
	<div
		class="seam k-focus-ring"
		role="separator"
		tabindex="0"
		aria-label={theme.strings.resizePanes}
		aria-orientation="vertical"
		aria-controls={controls}
		aria-valuemin={percent(range[0])}
		aria-valuemax={percent(range[1])}
		aria-valuenow={percent(at)}
		aria-valuetext={theme.formats.percent(at)}
		{@attach spokenName}
		data-dragging={dragging ? '' : undefined}
		style:opacity
		onpointerdown={down}
		onpointermove={move}
		onpointerup={up}
		onpointercancel={up}
		onkeydown={key}
	></div>
{:else if showDivider}
	<VerticalDivider style="display: var(--_beside); opacity: {opacity ?? 1}" />
{/if}

<style>
	.seam {
		position: relative;
		z-index: 1;
		display: var(--_beside);
		flex: none;
		width: 12px;
		cursor: col-resize;
		touch-action: none;
		user-select: none;
		-webkit-user-select: none;
		-webkit-tap-highlight-color: transparent;
	}
	/* Plenty for a mouse, and a miss for a thumb. */
	@media (pointer: coarse) {
		.seam {
			width: var(--k-sizing-min-touch-target);
		}
	}
	.seam:focus-visible {
		outline-offset: calc(var(--k-sizing-focus-ring-width) * -1);
	}
	/* A divider's weight, so it thickens at high contrast as they do. */
	.seam::before {
		content: '';
		position: absolute;
		inset-block: 0;
		inset-inline: calc(50% - var(--k-sizing-divider-thickness) / 2);
		background-color: var(--k-colour-outline);
		transition:
			inset-inline var(--k-motion-tween-fast),
			background-color var(--k-motion-tween-fast);
	}
	.seam[data-dragging]::before {
		inset-inline: calc(50% - var(--k-sizing-divider-thickness) * 1.5);
		background-color: var(--k-colour-accent-solid);
	}
	@media (hover: hover) {
		.seam:hover::before {
			inset-inline: calc(50% - var(--k-sizing-divider-thickness) * 1.5);
			background-color: var(--k-colour-accent-solid);
		}
	}
</style>
