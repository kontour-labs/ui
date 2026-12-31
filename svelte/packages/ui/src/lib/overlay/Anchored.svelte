<!--
A panel beside its anchor, following it. It goes in an `Overlay`, and what it is
given is the panel: one element, which scrolls if there is no room for all of it.
-->
<script lang="ts">
	import { onMount, type Snippet } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import { colourValue, type Colour } from '../theme/css.ts';
	import { useTheme } from '../theme/context.svelte.ts';
	import { insetsWithin, isVertical, layoutAnchored, type AnchoredLayout, type OverlayAlignment, type OverlaySide, type PanelBounds, type Point, type Rect } from './anchoring.ts';
	import { arrowDepth, arrowFlanks, arrowInset, arrowTriangle } from './arrow.ts';
	import { enclosingShown } from './overlay-host-state.svelte.ts';
	import { overlayAppearance } from './overlay-maths.ts';
	import { onWindowRoom, windowEdges, windowInsets } from './window-room.ts';

	interface Props {
		/** Where the anchor is in the window now, or nothing once it has gone. */
		anchor: () => Rect | undefined;
		side: OverlaySide;
		alignment: OverlayAlignment;
		/** Between the two, in pixels. */
		gap?: number;
		minWidth?: number;
		minimumPanel?: number;
		fitWhole?: boolean;
		/** The size it grows from. */
		fromScale: number;
		/** The colour of an arrow to its anchor, for one that has one. */
		arrow?: Colour;
		/** Whether the arrow has a line round it at high contrast, as a raised panel has. Not where its colour stands apart by itself. */
		arrowEdged?: boolean;
		/** Drawn at nothing, and still there to go on hearing the pointer that pressed it. */
		hidden?: boolean;
		onLayout?: (layout: AnchoredLayout) => void;
		children: Snippet;
	}
	let { anchor, side, alignment, gap = 0, minWidth, minimumPanel, fitWhole, fromScale, arrow, arrowEdged = true, hidden = false, onLayout, children }: Props = $props();

	const theme = useTheme();
	const enclosing = enclosingShown();
	const shown = $derived(enclosing?.());
	const looks = $derived(overlayAppearance(shown?.progress ?? 1, fromScale, theme.reduceMotion));

	const margin = 8;
	const [arrowWidth, arrowHeight, overlap] = [14, 7, 1];

	let frame: HTMLElement;
	let panel: HTMLElement;
	let layout = $state.raw<AnchoredLayout>();
	/** The arrow's outline, in the window. */
	let points = $state('');
	let flanks = $state('');
	/** Where a raised panel can't be told from the page by its colour, it has a line round it, and so does its arrow. */
	const edged = $derived(arrowEdged && theme.contrast === 'high');
	/** Where the anchor was last, for a panel that is leaving after it has gone. */
	let last: Rect | undefined;

	const sized = (styles: { width?: string; minWidth?: string; maxWidth?: string; maxHeight?: string }) =>
		Object.assign(panel.style, { width: '', minWidth: '', maxWidth: '', maxHeight: '', ...styles });
	const size = () => {
		const { width, height } = getComputedStyle(panel);
		// Up, or the last word on a line would have a hair too little room.
		return { width: Math.ceil(parseFloat(width)), height: Math.ceil(parseFloat(height)) };
	};

	function place(inWindow: Rect) {
		// A host inside something else, in a showcase, has coordinates of its own.
		const over = frame.parentElement!.getBoundingClientRect();
		const at = { left: inWindow.left - over.left, top: inWindow.top - over.top, right: inWindow.right - over.left, bottom: inWindow.bottom - over.top };
		const leaving = shown?.going ? layout : undefined;
		const measured = {
			anchor: at,
			container: { width: frame.offsetWidth, height: frame.offsetHeight },
			side,
			alignment,
			rtl: getComputedStyle(frame).direction === 'rtl',
			gap,
			margin,
			insets: insetsWithin(windowInsets(), windowEdges(over)),
			arrowHeight: arrow === undefined ? 0 : arrowHeight,
			minWidth,
			minimumPanel,
			fitWhole,
			leaving,
			showing: layout,
		};
		// How far a panel has been scrolled is lost if it is ever measured with room for all of it.
		const scrolled = [...panel.querySelectorAll('*')].filter((each) => each.scrollTop > 0).map((each) => [each, each.scrollTop] as const);
		const next = layoutAnchored(measured, {
			heightAt: (width) => (sized({ maxWidth: `${width}px` }), size().height),
			narrowest: () => (sized({ width: 'min-content' }), size().width),
			widest: () => (sized({ width: 'max-content' }), size().width),
			measure: ({ minWidth: least, maxWidth, maxHeight }: PanelBounds) => {
				sized({ minWidth: `${least}px`, maxWidth: `${maxWidth}px`, maxHeight: `${maxHeight}px` });
				return size();
			},
		});
		for (const [element, top] of scrolled) element.scrollTop = top;
		if (arrow !== undefined) {
			const look = getComputedStyle(panel.firstElementChild ?? panel);
			// As a circle's: a browser with a squircle of its own is given a larger radius for the same corner.
			const radius = parseFloat(look.borderTopLeftRadius) / (parseFloat(look.getPropertyValue('--k-corner-scale')) || 1) || undefined;
			const pointer = { width: arrowWidth, height: arrowHeight, overlap };
			const placed = { ...pointer, inset: arrowInset(radius, next.size, pointer) };
			const drawn = (corners: { x: number; y: number }[]) => corners.map(({ x, y }) => `${x},${y}`).join(' ');
			const [one, tip, other] = arrowFlanks(next, next.size, at, placed, radius) as [Point, Point, Point];
			flanks = drawn([one, tip, other]);
			// Over the panel's own line, for one that has a line, only as far as between the two flanks: a line further
			// in, and as much nearer the tip across, or the panel's line would be nicked beside each flank.
			const line = parseFloat(look.getPropertyValue('--k-sizing-border-width')) || 1;
			const towards = (from: number, to: number) => from + Math.sign(to - from) * line * 0.75;
			const deeper = ({ x, y }: Point) =>
				isVertical(next.side) ? { x: towards(x, tip.x), y: y + Math.sign(y - tip.y) * line } : { x: x + Math.sign(x - tip.x) * line, y: towards(y, tip.y) };
			points = drawn(edged ? [tip, other, deeper(other), deeper(one), one] : arrowTriangle(next, next.size, at, placed, arrowDepth(radius, next.size, pointer)));
		}
		layout = next;
		onLayout?.(next);
	}

	// Each frame it is there, since nothing else says that a page has scrolled, or
	// a parent has moved. It costs one measurement while nothing has.
	onMount(() => {
		let before = '';
		let grown = true;
		// At once, for this is heard before the frame is painted. By the next one, a panel over
		// its anchor would have been drawn once at its new height from where it was.
		const watching = new ResizeObserver(() => {
			grown = true;
			follow();
		});
		for (const each of panel.children) watching.observe(each);
		const deaf = onWindowRoom(() => (grown = true));
		const follow = () => {
			const at = anchor() ?? last;
			if (!at) return;
			last = at;
			const now = `${at.left} ${at.top} ${at.right} ${at.bottom} ${window.innerWidth} ${window.innerHeight} ${side} ${alignment} ${shown?.going}`;
			if (now === before && !grown) return;
			[before, grown] = [now, false];
			place(at);
		};
		follow();
		let next = requestAnimationFrame(function again() {
			follow();
			next = requestAnimationFrame(again);
		});
		return () => {
			cancelAnimationFrame(next);
			watching.disconnect();
			deaf();
		};
	});

	const held: Attachment<HTMLElement> = (element) => {
		panel = element;
	};
</script>

<div
	bind:this={frame}
	class="frame"
	style:opacity={hidden ? 0 : looks.opacity}
	style:scale={looks.scale === 1 ? undefined : looks.scale}
	style:transform-origin={layout && `${layout.origin.x * 100}% ${layout.origin.y * 100}%`}
>
	<div class="panel" style:translate={layout ? `${layout.x}px ${layout.y}px` : undefined} {@attach held}>
		{@render children()}
	</div>
	{#if arrow !== undefined && points}
		<svg class="arrow" aria-hidden="true">
			<polygon {points} fill={colourValue(arrow)} />
			{#if edged}<polyline points={flanks} />{/if}
		</svg>
	{/if}
</div>

<style>
	.frame {
		position: absolute;
		inset: 0;
		isolation: isolate;
	}
	.panel {
		position: absolute;
		inset: 0 auto auto 0;
		display: flex;
		flex-direction: column;
		box-sizing: border-box;
		width: fit-content;
	}
	.panel > :global(*) {
		flex: 0 1 auto;
		min-height: 0;
		pointer-events: auto;
	}
	.arrow {
		position: absolute;
		inset: 0;
		width: 100%;
		height: 100%;
		pointer-events: none;
	}
	/* Over the panel, or its shadow would be on it. It breaks the line round one that has a line. */
	.arrow polyline {
		fill: none;
		stroke: var(--k-colour-outline-subtle);
		stroke-width: var(--k-sizing-border-width);
		stroke-linecap: round;
	}
</style>
