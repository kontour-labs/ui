<script lang="ts" module>
	import type { TimelineRowProps } from './TimelineRow.svelte';

	export interface TimelineListRowProps extends TimelineRowProps {
		/** How many nodes are bunched in its node. */
		bunch?: number;
	}
</script>

<script lang="ts">
	import { styles } from '../../theme/css.ts';
	import ListItem from '../list/ListItem.svelte';
	import { provideRail } from '../list/rail-context.ts';
	import { useLeadingColumn } from './leading-column.svelte.ts';
	import RailLeg from './RailLeg.svelte';
	import RailNode from './RailNode.svelte';
	import { useRows } from './timeline-places.svelte.ts';

	let {
		nodeColour,
		filled,
		loading = false,
		icon,
		iconColour,
		connector = 'solid',
		connectorColour,
		connectorWidth,
		bunch = 1,
		disabled = false,
		label,
		class: className,
		style,
		...rest
	}: TimelineListRowProps = $props();

	const rows = useRows('TimelineRow');
	const itself = rows.add({
		get nodeColour() {
			return nodeColour;
		},
		get filled() {
			return filled ?? rows.filledByDefault;
		},
		get connector() {
			return connector;
		},
		get connectorColour() {
			return connectorColour;
		},
		get connectorWidth() {
			return connectorWidth;
		},
	});
	const clear = $derived(rows.style === 'plain');
	const legsOn = $derived.by(() => {
		const on = (side: 'through' | 'above' | 'below') => itself.legs.filter((leg) => leg.side === side);
		return { through: on('through'), above: on('above'), below: on('below') };
	});
	/** A line of the label as its font makes it, for the legs to end clear of its middle. */
	let line = $state<ResizeObserverSize[]>();
	const drawsIcon = $derived(icon !== undefined && !loading);

	provideRail({
		get clear() {
			return clear;
		},
		rail,
		leading: useLeadingColumn()?.row,
	});
</script>

{#snippet rail()}
	{#each ['through', 'above', 'below'] as const as side (side)}
		{#if legsOn[side].length || (side === 'below' && itself.leadOut)}
			<span class={['k-rail-cell', 'cell', side]} aria-hidden="true">
				{#each legsOn[side] as leg, nth (nth)}<RailLeg {leg} />{/each}
				{#if side === 'below' && itself.leadOut}
					<span class="out"><RailLeg leg={itself.leadOut} /></span>
				{/if}
			</span>
		{/if}
	{/each}
	<span class="at k-type-body-medium" aria-hidden="true" bind:borderBoxSize={line}>
		<RailNode node={itself.node} {bunch} {loading} {icon} {iconColour} ring={connectorWidth} class="node" />
	</span>
{/snippet}

<li
	class={['row', 'k-rail', className]}
	data-k-stop
	data-ends={rows.ends ? '' : undefined}
	data-bare={label ? undefined : ''}
	data-centred={rows.nodeAlignment === 'centre' ? '' : undefined}
	style={styles({ '--_size': drawsIcon ? 'max(var(--_node-size), 20px)' : undefined, '--_bunch': bunch, '--_node-lane': itself.lane, '--_first': label && line?.[0] ? `${line[0].blockSize / 2}px` : undefined }, style)}
	{@attach itself.place}
>
	<ListItem
		{...rest}
		{label}
		disabled={disabled || rows.disabled}
		position={clear ? 'only' : undefined}
		containerColour={clear ? 'transparent' : (rows.containerColour ?? 'surfaceSunken')}
	/>
</li>

<style>
	.row {
		--_size: var(--_node-size);
		/* Half of the label's first line, whose box is from its font's ascent to its descent: Outfit's, until it has been measured. */
		--_first: calc(var(--k-type-body-medium-size) * 0.63);
		--_rail-width: calc(var(--k-spacing-xs) + var(--_gutter) + var(--_lane) * (var(--_lanes, 1) - 1));
		margin: 0;
		padding: 0;
		list-style: none;
	}
	@supports not (text-box: trim-both text) {
		.row {
			--_first: calc(var(--k-type-body-medium-size) * var(--k-type-body-medium-line-height) / 2);
		}
	}
	.row[data-bare] {
		--_first: 0px;
	}

	/* From the row's own edges, which are the padding's beyond the grid. */
	.cell {
		--_base: calc(var(--k-spacing-xs) + var(--_gutter) / 2);
		align-self: stretch;
		grid-column: 1;
		justify-self: start;
		margin-block: calc(-1 * var(--k-spacing-xs));
		margin-inline-start: calc(-1 * var(--_rail-width));
	}
	.through {
		grid-row: 1 / -1;
	}
	.above {
		grid-row: 1 / label;
		margin-bottom: calc(var(--_clear) - var(--_first));
	}
	.below {
		grid-row: label / -1;
		margin-top: calc(var(--_first) + var(--_clear));
	}
	/* On over the hairline between two rows of a group. */
	.row:not(:last-child) :is(.below, .through) {
		margin-bottom: calc(-1 * var(--k-spacing-xs) - var(--_between, 0px));
	}

	/* Or from the middle of the row, which is half of the grid and the padding beyond it. */
	.row[data-centred] :is(.above, .below) {
		grid-row: 1 / -1;
		height: calc(50% + var(--k-spacing-xs) - var(--_clear));
	}
	.row[data-centred] .above {
		align-self: start;
		margin-bottom: 0;
	}
	.row[data-centred] .below {
		align-self: end;
		margin-top: 0;
	}
	.row[data-centred]:not(:last-child) .below {
		height: calc(50% + var(--k-spacing-xs) + var(--_between, 0px) - var(--_clear));
	}

	/* Which row is last is only known here, in the server's HTML too. */
	.row:not(:last-child) .out,
	.row[data-ends]:last-child .below > :global(.k-rail-leg) {
		display: none;
	}

	/* A line of the label's own, so that the node is in the middle of the first whatever the font. */
	.at {
		position: relative;
		align-self: start;
		grid-area: label / 1;
		justify-self: start;
		width: 0;
		text-box: var(--k-text-box, trim-both text);
		user-select: none;
		margin-inline-start: calc(-1 * var(--_rail-width));
	}
	.at::before {
		content: '\200b';
	}
	.row[data-bare] .at::before {
		content: none;
	}
	.row[data-centred] .at {
		align-self: center;
		grid-row: 1 / -1;
	}
	.at > :global(.node) {
		top: calc(50% - var(--_half));
		inset-inline-start: calc(var(--k-spacing-xs) + var(--_gutter) / 2 + var(--_node-lane) * var(--_lane) - var(--_size) / 2);
	}
</style>
