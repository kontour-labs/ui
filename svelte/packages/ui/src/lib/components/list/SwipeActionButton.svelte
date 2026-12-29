<script lang="ts" module>
	import type { Shape } from '../../theme/css.ts';
	import type { SwipeAction } from './swipe-actions.ts';

	export interface SwipeActionButtonProps {
		action: SwipeAction;
		shape: Shape;
		/** Whether its side is uncovered. Where it isn't, the button is there for a keyboard and a screen reader to find. */
		showing: boolean;
		/** How far in from the edge it is, and how wide, in pixels. */
		along: number;
		width: number;
		/** How far into its entrance it is, 0 to 1. */
		arrival: number;
		/** How far its icon has turned into a tick, 0 to 1. */
		confirmation: number;
		describedby: string;
		onclick: () => void;
	}
</script>

<script lang="ts">
	import Icon from '../../foundation/Icon.svelte';
	import { contentColour } from '../../foundation/surface-colours.ts';
	import { clamp } from '../../interaction/clamp.ts';
	import { press } from '../../interaction/press.ts';
	import { colourValue, cornerValue, radiusValue } from '../../theme/css.ts';

	let { action, shape, showing, along, width, arrival, confirmation, describedby, onclick }: SwipeActionButtonProps = $props();

	/** The share of the confirmation that the icon takes to leave, and that the tick waits for. */
	const iconOutBy = 0.35;
	const tickFrom = 0.3;

	let height = $state(0);
	/** What the icon, the gap and a line of the label take up, which grow with the reader's text. */
	let needs = $state.raw<{ icon: number; least: number; gap: number; line: number }>();

	const measure = (words: HTMLElement) => {
		const { height: icon } = getComputedStyle(words.querySelector('.glyph')!);
		const { width: least } = getComputedStyle(words.querySelector('.least')!);
		const { lineHeight } = getComputedStyle(words.querySelector('.label')!);
		const { paddingTop } = getComputedStyle(words);
		needs = { icon: parseFloat(icon), least: parseFloat(least), gap: parseFloat(paddingTop), line: parseFloat(lineHeight) };
	};

	/** What there is room for. All of it until it is measured, so that a row drawn open is whole in the server's HTML. */
	const room = $derived.by(() => {
		if (!needs || !height || !showing) return 'label';
		const [wide, tall] = [width - needs.gap * 2, height - needs.gap * 2];
		if (tall >= needs.icon + needs.gap + needs.line && wide >= needs.icon * 2) return 'label';
		return wide >= needs.least && tall >= needs.least ? 'icon' : 'none';
	});
	const gone = $derived(clamp(confirmation / iconOutBy));
	const drawn = $derived(clamp((confirmation - tickFrom) / (1 - tickFrom)));
</script>

<!--
	Its own `style:` for each, since they change with every frame of a finger, and
	one string would have the browser read all of them again.
-->
<button
	type="button"
	class="button k-press"
	data-showing={showing ? '' : undefined}
	data-room={room}
	aria-describedby={describedby}
	style:--_ground={colourValue(action.containerColour)}
	style:--_ink={contentColour(action.containerColour)}
	style:--_radius={radiusValue(shape)}
	style:--_corner={cornerValue(shape)}
	style:--_along="{along}px"
	style:--_width="{width}px"
	style:--_arrival={arrival}
	{onclick}
	bind:offsetHeight={height}
	{@attach press}
>
	<span class="words" {@attach measure}>
		<span class="least"></span>
		<span class="both">
			<span class="glyph" style:--_gone={gone}>
				<span class="icon"><Icon icon={action.icon} /></span>
				{#if drawn > 0}
					<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4.8 12.48 10.08 17.28 19.2 7.2" pathLength="1" stroke-dashoffset={1 - drawn} /></svg>
				{/if}
			</span>
			<span class="line"><span class="label k-type-label-small">{action.label}</span></span>
		</span>
	</span>
</button>

<style>
	.button {
		position: absolute;
		inset-block: 0;
		inset-inline-start: var(--_along);
		box-sizing: border-box;
		width: var(--_width);
		height: min(100%, var(--_width), var(--_max-height));
		margin: auto 0;
		padding: 0;
		overflow: clip;
		border: 0;
		border-radius: var(--_radius);
		corner-shape: var(--_corner);
		background: var(--_ground);
		color: var(--_ink);
	}
	:global([data-side='end']) > .button {
		inset-inline: auto var(--_along);
	}

	/* Covered by the row: still there to be tabbed to and to be read out, and nothing to be seen or touched. */
	.button:not([data-showing]) {
		width: 1px;
		height: 1px;
		clip-path: inset(50%);
		pointer-events: none;
	}

	/*
	 * Inside, and in its own ink: round it, the next along would paint over it, and
	 * the row clips it. Clear of the edge as well, where white on a white page would
	 * only look like a smaller button.
	 */
	.button:focus-visible {
		outline: var(--k-sizing-focus-ring-width) solid currentColor;
		outline-offset: calc((var(--k-sizing-focus-ring-width) + var(--k-sizing-focus-ring-offset)) * -1);
	}

	.words {
		display: grid;
		place-items: center;
		box-sizing: border-box;
		width: 100%;
		height: 100%;
		padding: var(--k-spacing-xxs);
		opacity: var(--_arrival);
		scale: calc(1 - 0.4 * (1 - var(--_arrival)) * var(--k-motion-amount));
	}

	/* The least room an icon is worth drawing in, as something to measure. */
	.least {
		position: absolute;
		width: var(--k-sizing-icon-medium);
		visibility: hidden;
	}

	.both {
		display: flex;
		flex-direction: column;
		align-items: center;
		width: 100%;
		min-width: 0;
		transition:
			opacity var(--k-motion-tween-fast),
			scale var(--k-motion-spring-snappy);
	}
	.button[data-room='none'] .both {
		opacity: 0;
		scale: calc(1 - 0.4 * var(--k-motion-amount));
	}

	.glyph {
		--k-icon-size: var(--k-sizing-icon-large);
		position: relative;
		width: var(--k-sizing-icon-large);
		height: var(--k-sizing-icon-large);
	}
	.icon {
		display: block;
		height: 100%;
		opacity: calc(1 - var(--_gone));
		scale: calc(1 - 0.4 * var(--_gone) * var(--k-motion-amount));
	}
	.icon > :global(*) {
		display: flex;
	}

	svg {
		position: absolute;
		inset: 0;
		width: 100%;
		height: 100%;
		overflow: visible;
		fill: none;
		stroke: currentColor;
		stroke-width: calc(var(--k-sizing-border-width-strong) + 0.5px);
		stroke-linecap: round;
		stroke-linejoin: round;
		stroke-dasharray: 1;
	}
	path {
		vector-effect: non-scaling-stroke;
	}

	/* The label opens and closes under the icon, and fades, rather than being cut. */
	.line {
		display: grid;
		grid-template-rows: 1fr;
		justify-items: center;
		width: 100%;
		margin-top: var(--k-spacing-xxs);
		transition:
			grid-template-rows var(--k-motion-spring-snappy),
			margin-top var(--k-motion-spring-snappy),
			opacity var(--k-motion-tween-fast);
	}
	.button:not([data-room='label']) .line {
		grid-template-rows: 0fr;
		margin-top: 0;
		opacity: 0;
	}
	.label {
		min-height: 0;
		max-width: 100%;
		overflow-x: clip;
		text-overflow: ellipsis;
		white-space: nowrap;
	}
</style>
