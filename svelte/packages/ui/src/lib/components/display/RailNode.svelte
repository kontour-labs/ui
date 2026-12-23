<script lang="ts">
	import Icon from '../../foundation/Icon.svelte';
	import type { IconSource } from '../../icons/icon-data.ts';
	import { colourValue, lengthValue, styles, type Colour, type Length } from '../../theme/css.ts';
	import './rail.css';
	import Spinner from './Spinner.svelte';
	import type { RailNode } from './timeline.ts';

	interface Props {
		node: RailNode;
		/** How many are bunched together. */
		bunch?: number;
		loading?: boolean;
		icon?: IconSource;
		iconColour?: Colour;
		/** The weight of a ring, which is that of the leg leaving it. */
		ring?: Length;
		across?: boolean;
		class?: string;
	}

	let { node, bunch = 1, loading = false, icon, iconColour, ring, across = false, class: className }: Props = $props();

	const id = $props.id();
	const line = $derived(lengthValue(ring) ?? 'var(--k-sizing-border-width-strong)');
</script>

<span
	class={['k-rail-node', className]}
	aria-hidden="true"
	data-across={across ? '' : undefined}
	data-bunch={bunch > 1 ? '' : undefined}
	data-here={node.here ? '' : undefined}
	style={styles({
		'--_node': colourValue(node.colour),
		'--_node-icon': colourValue(iconColour),
		// By another name, since a spinner has a `--_size` of its own.
		'--_dot': loading ? 'var(--_size)' : undefined,
		'--_ring': line,
		'--_filled': node.filled ? 1 : 0,
		'--_ahead': node.reached ? 0 : 1,
	})}
>
	{#if loading}
		<Spinner size="var(--_dot)" colour={node.colour} strokeWidth={line} />
	{:else}
		{#if node.here}
			<span class="k-rail-halo"></span>
			<span class="k-rail-halo k-rail-pulse"></span>
		{/if}
		{#if bunch > 1}
			<svg class="k-rail-bunch">
				{#each { length: bunch - 1 }, nth (nth)}
					<mask id="{id}-{nth}" maskUnits="userSpaceOnUse" x="-50" y="-50" width="1000" height="1000">
						<rect class="all" />
						<rect style:--_nth={nth + 1} />
					</mask>
				{/each}
				{#each { length: bunch }, nth (nth)}
					<g mask={nth < bunch - 1 ? `url(#${id}-${nth})` : undefined}><rect style:--_nth={nth} /></g>
				{/each}
			</svg>
		{:else}
			<span class="k-rail-dot">
				{#if icon}<Icon {icon} size={12} />{/if}
			</span>
		{/if}
	{/if}
</span>
