<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { GroupPosition } from '../../foundation/group-position.ts';
	import type { Slot } from '../../foundation/slot.ts';
	import type { Colour, Length, Shape } from '../../theme/css.ts';

	/** Who said it: somebody else, or the reader. */
	export type BubbleSide = 'incoming' | 'outgoing';

	export interface ChatBubbleProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** What was said. */
		children: Snippet;
		/** Whether the reader sent it or was sent it, which is the side it is on and its colour. */
		side: BubbleSide;
		/** Where it sits among the bubbles from one sender: `groupPosition()` says. Corners that meet are squarer, and only the last has a tail. */
		position?: GroupPosition;
		/** Whether it has a tail. In a run from one person, only the last should. */
		showTail?: boolean;
		/** Its ground. By which side it is on, where it is left out. */
		containerColour?: Colour;
		/** The colour of its words. */
		contentColour?: Colour;
		/** Its corners, except those between two bubbles of a run. */
		shape?: Shape;
		/** The corner where two bubbles from one sender meet. */
		joinedCorner?: Length;
		/** The most of the width it takes, from 0 to 1. */
		maxWidthFraction?: number;
		/** Under the words, at the end: when it was sent, and whether it was read. */
		meta?: Slot;
	}
</script>

<script lang="ts">
	import SlotContent from '../../foundation/SlotContent.svelte';
	import Words from '../../foundation/Words.svelte';
	import { clamp } from '../../interaction/clamp.ts';
	import { colourValue, cornerValue, lengthValue, radiusValue, styles } from '../../theme/css.ts';

	let {
		children,
		side,
		position = 'only',
		showTail = true,
		containerColour = side === 'outgoing' ? 'primary' : 'surfaceSunken',
		contentColour = side === 'outgoing' ? 'onPrimary' : 'content',
		shape = 'capsule',
		joinedCorner = 4,
		maxWidthFraction = 0.8,
		meta,
		class: className,
		style,
		...rest
	}: ChatBubbleProps = $props();

	const tail = $derived(showTail && (position === 'last' || position === 'only'));
</script>

<!--
@component
Something said in a conversation, on the side of whoever said it. It takes the
whole width, and the bubble what it needs of it.

```svelte
<ChatBubble side="incoming" position="first">Is the 950 running tonight?</ChatBubble>
<ChatBubble side="incoming" position="last" meta="9:41">The app says it’s delayed</ChatBubble>
```
-->
<div
	{...rest}
	class={['line', className]}
	data-side={side}
	data-position={position}
	data-tail={tail ? '' : undefined}
	style={styles(
		{
			'--_container': colourValue(containerColour),
			'--_content': colourValue(contentColour),
			'--_radius': shape === 0 ? '0px' : radiusValue(shape),
			'--_corner': cornerValue(shape),
			'--_joined': joinedCorner === 0 ? '0px' : lengthValue(joinedCorner),
			'--_share': `${clamp(maxWidthFraction) * 100}%`,
		},
		style,
	)}
>
	<div class="bubble">
		<div class="words k-type-body-medium"><Words>{@render children()}</Words></div>
		{#if meta}<div class="meta k-type-label-small"><SlotContent content={meta} /></div>{/if}
	</div>
</div>

<style>
	.line {
		/* The room a tail has. A bubble without one keeps it clear too, so that a run of them has one edge. */
		--_tail: 6px;
		--_line-width: 0px;
		display: flex;
		width: 100%;
	}
	.line[data-side='outgoing'] {
		justify-content: flex-end;
	}
	/* Someone else's is close to the page's own colour, so high contrast gives it an edge. */
	.line[data-side='incoming'] {
		--_line-width: calc(var(--k-sizing-border-width) * var(--k-high-contrast));
	}

	.bubble {
		position: relative;
		display: flex;
		flex-direction: column;
		box-sizing: border-box;
		min-width: 0;
		max-width: max(0px, calc(var(--_share) - var(--_tail)));
		padding: calc(var(--k-spacing-xs) - var(--_line-width)) calc(var(--k-spacing-sm) - var(--_line-width));
		border: var(--_line-width) solid var(--k-colour-outline);
		border-radius: var(--_radius);
		corner-shape: var(--_corner);
		background-color: var(--_container);
		color: var(--_content);
		--k-ground: var(--_container);
	}
	.line[data-side='outgoing'] > .bubble {
		margin-inline-end: var(--_tail);
	}
	.line[data-side='incoming'] > .bubble {
		margin-inline-start: var(--_tail);
	}

	/* The corners that meet another from the same sender, on the sender's side. */
	.line[data-side='outgoing']:is([data-position='middle'], [data-position='last']) > .bubble {
		border-start-end-radius: min(var(--_joined), var(--_radius));
	}
	.line[data-side='outgoing']:is([data-position='first'], [data-position='middle']) > .bubble {
		border-end-end-radius: min(var(--_joined), var(--_radius));
	}
	.line[data-side='incoming']:is([data-position='middle'], [data-position='last']) > .bubble {
		border-start-start-radius: min(var(--_joined), var(--_radius));
	}
	.line[data-side='incoming']:is([data-position='first'], [data-position='middle']) > .bubble {
		border-end-start-radius: min(var(--_joined), var(--_radius));
	}

	.words {
		overflow-wrap: anywhere;
		text-box: var(--k-text-box, trim-both text);
	}
	.meta {
		--k-icon-size: var(--k-sizing-icon-small);
		display: flex;
		align-items: center;
		align-self: flex-end;
		max-width: 100%;
		overflow-x: clip;
		/* Quieter than the words, but not at high contrast, where nothing is faint. */
		color: color-mix(in srgb, var(--_content) calc(70% + 30% * var(--k-high-contrast)), transparent);
		white-space: nowrap;
	}

	/*
	 * The tail: the bubble's side comes down straight and bends out to a point at
	 * the foot. Drawn for a bubble on the right, and turned over for one on the
	 * left. The second is the bubble's own colour, over the first by the thickness
	 * of the line that high contrast draws.
	 */
	.line[data-tail][data-side='outgoing'] > .bubble {
		border-end-end-radius: 0;
	}
	.line[data-tail][data-side='incoming'] > .bubble {
		border-end-start-radius: 0;
	}
	.line[data-tail] > .bubble::before,
	.line[data-tail] > .bubble::after {
		--_from: 1px;
		--_tip: calc(var(--_from) + var(--_tail));
		content: '';
		position: absolute;
		inset-block-end: calc(var(--_line-width) * -1);
		width: var(--_tip);
		height: max(var(--_radius), 9.6px);
		max-height: calc(50% + var(--_line-width));
		background-color: var(--k-colour-outline);
		clip-path: polygon(
			0 0,
			var(--_from) 0%,
			calc(var(--_from) + 0.03px) calc(14.95% - 0.211px),
			calc(var(--_from) + 0.134px) calc(29.6% - 0.749px),
			calc(var(--_from) + 0.332px) calc(43.65% - 1.474px),
			calc(var(--_from) + 0.643px) calc(56.8% - 2.246px),
			calc(var(--_from) + 1.087px) calc(68.75% - 2.925px),
			calc(var(--_from) + 1.685px) calc(79.2% - 3.37px),
			calc(var(--_from) + 2.455px) calc(87.85% - 3.44px),
			calc(var(--_from) + 3.418px) calc(94.4% - 2.995px),
			calc(var(--_from) + 4.593px) calc(98.55% - 1.895px),
			calc(var(--_from) + 6px) 100%,
			0 100%
		);
		pointer-events: none;
	}
	.line[data-tail] > .bubble::before {
		display: none;
	}
	.line[data-tail][data-side='incoming'] > .bubble::before {
		display: block;
	}
	.line[data-tail] > .bubble::after {
		--_from: calc(1px + var(--_line-width));
		inset-block-end: 0;
		background-color: var(--_container);
	}
	.line[data-side='outgoing'] > .bubble::before,
	.line[data-side='outgoing'] > .bubble::after {
		inset-inline-end: calc((var(--_tail) + var(--_line-width)) * -1);
	}
	.line[data-side='incoming'] > .bubble::before {
		inset-inline-start: calc((var(--_tail) + var(--_line-width)) * -1);
	}
	.line[data-side='incoming'] > .bubble::after {
		inset-inline-start: calc((var(--_tail) - var(--_line-width) * 0.6) * -1);
	}
	.line[data-side='incoming'] > .bubble::before,
	.line[data-side='incoming'] > .bubble::after {
		scale: calc(-1 * var(--k-direction, 1)) 1;
	}
	.line[data-side='outgoing'] > .bubble::after {
		scale: var(--k-direction, 1) 1;
	}
</style>
