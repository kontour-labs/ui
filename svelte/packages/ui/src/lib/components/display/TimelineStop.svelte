<script lang="ts" module>
	import type { TimelineItemProps } from './TimelineItem.svelte';

	export interface TimelineStopProps extends TimelineItemProps {
		/** How many nodes are bunched in its node. */
		bunch?: number;
	}
</script>

<script lang="ts">
	import SlotContent from '../../foundation/SlotContent.svelte';
	import { lengthValue, styles } from '../../theme/css.ts';
	import RailLeg from './RailLeg.svelte';
	import RailNode from './RailNode.svelte';
	import { enclosingTimeline } from './timeline-places.svelte.ts';
	import { stopLeg, stopNode, timelineColours, type Journey } from './timeline.ts';

	let {
		label,
		supporting,
		overline,
		trailing,
		connector = 'solid',
		nodeColour,
		connectorColour,
		filled = true,
		loading = false,
		icon,
		iconColour,
		nodeSize = 12,
		gutterWidth = 28,
		connectorWidth,
		bunch = 1,
		class: className,
		style,
		...rest
	}: TimelineStopProps = $props();

	const timeline = enclosingTimeline();
	const itself = {};
	timeline?.places.add(itself);

	const across = $derived(timeline?.across ?? false);
	const index = $derived(timeline?.places.indexOf(itself) ?? 0);
	const still: Journey = { progress: undefined, motion: 'band', reversed: false, colours: timelineColours(undefined) };
	const journey = $derived<Journey>(timeline ?? still);
	const stop = $derived({ nodeColour, filled, connector, connectorColour, connectorWidth });
	const node = $derived(stopNode(stop, index, journey));
	const leg = $derived(stopLeg(stop, index, journey, ['below', 0, 1]));
	const size = $derived(icon && !loading ? `max(${lengthValue(nodeSize)}, 20px)` : lengthValue(nodeSize));
</script>

<li
	{...rest}
	class={['stop', 'k-rail', className]}
	data-k-stop
	data-across={across ? '' : undefined}
	data-icon={icon && !loading ? '' : undefined}
	style={styles({ '--_size': size, '--_bunch': bunch, '--_gutter': lengthValue(gutterWidth), '--_nth': across ? index : undefined }, style)}
	{@attach timeline?.places.of(itself)}
>
	<div class="rail" aria-hidden="true">
		<div class="k-rail-cell leg" data-across={across ? '' : undefined}><RailLeg {leg} {across} /></div>
		<RailNode {node} {bunch} {loading} {icon} {iconColour} ring={connectorWidth} {across} class="node" />
	</div>
	<div class="words">
		{#if overline}<div class="overline k-type-label-small"><SlotContent content={overline} /></div>{/if}
		{#if !across && trailing}
			<div class="line">
				<div class="label k-type-title-small">{#if label}<SlotContent content={label} />{/if}</div>
				<div class="trailing k-type-body-small"><SlotContent content={trailing} /></div>
			</div>
		{:else if label}
			<div class="label k-type-title-small"><SlotContent content={label} /></div>
		{/if}
		{#if supporting}<div class="supporting k-type-body-small"><SlotContent content={supporting} /></div>{/if}
		{#if across && trailing}<div class="trailing k-type-body-small"><SlotContent content={trailing} /></div>{/if}
	</div>
</li>

<style>
	.stop {
		display: flex;
		margin: 0;
		padding: 0;
		list-style: none;
	}

	.rail {
		position: relative;
		flex: none;
		width: var(--_gutter);
		min-height: calc(var(--_half) * 2 + var(--_gap) * 2);
	}
	.rail > :global(.node) {
		top: var(--_gap);
		inset-inline-start: calc(50% - var(--_size) / 2);
	}
	/* From clear of the node to the end of the row, whatever its height, where the next node's own gap begins. */
	.leg {
		position: absolute;
		top: calc(var(--_half) * 2 + var(--_gap) * 2);
		bottom: 0;
		inset-inline-start: 50%;
	}

	.words {
		display: flex;
		flex: 1;
		flex-direction: column;
		gap: 2px;
		min-width: 0;
		padding-bottom: var(--k-spacing-md);
		color: var(--k-colour-content);
	}
	.words > *,
	.line > * {
		min-width: 0;
		overflow-wrap: break-word;
		text-box: var(--k-text-box, trim-both text);
	}
	.line {
		display: flex;
		gap: var(--k-spacing-sm);
		text-box: normal;
	}
	.line > .label {
		flex: 1;
	}
	.overline,
	.supporting,
	.trailing {
		color: var(--k-colour-content-muted);
	}
	.overline,
	.trailing {
		--k-icon-size: var(--k-sizing-icon-small);
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
	}
	.line > .trailing {
		flex: none;
		max-width: 50%;
	}

	/*
	 * Across, an item is the timeline's rows, with its rail in the middle one, so that
	 * every node is on one line whatever its size and whichever side its words are.
	 */
	.stop[data-across] {
		display: grid;
		grid-row: 1 / -1;
		grid-template-rows: subgrid;
		pointer-events: none;
	}
	.stop[data-across] > .rail {
		grid-row: 2;
		align-self: center;
		width: 100%;
		min-height: 0;
		height: calc(var(--_size) + var(--_gap) * 2);
		/* The whole of it is turned round from right to left, so what is in it needn't be. */
		scale: var(--k-direction, 1) 1;
	}
	.stop[data-across] > .rail > :global(.node) {
		right: auto;
		left: var(--_gap);
	}
	/* But not what is drawn in a node. */
	.stop[data-across] > .rail > :global(.node:not([data-bunch])) {
		scale: var(--k-direction, 1) 1;
	}
	.stop[data-across] > .rail > .leg {
		top: 50%;
		right: 0;
		bottom: auto;
		left: calc(var(--_half) * 2 + var(--_gap) * 2);
	}
	.stop[data-across] > .words {
		grid-row: 3;
		box-sizing: border-box;
		/* Never so narrow that the leg has nowhere to run. */
		min-width: calc(var(--_half) * 2 + var(--_gap) * 2 + 24px);
		max-width: 200px;
		padding-block: var(--k-spacing-xs) 0;
		padding-inline: var(--_gap) var(--k-spacing-md);
		pointer-events: auto;
	}
</style>
