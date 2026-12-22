<script lang="ts">
	import type { DialGeometry } from './dial.ts';
	import { colourPieces, type ColourStop } from './scale-colours.ts';

	/** The arc of a dial, filled as far as `at`. For inside an `<svg>`. */
	let { geometry, thickness, stops, at }: { geometry: DialGeometry; thickness: number; stops: readonly ColourStop[]; at: number } = $props();

	const pieces = $derived(at > 0 ? colourPieces(stops, at, 3 / geometry.sweep) : []);
	/** Each runs a little under the next, or the page would show in a line between them. */
	const under = $derived(2 / geometry.sweep);
	const nothing = 1e-4;
</script>

<path class="track" d={geometry.arc(0, 1)} stroke-width={thickness} />
{#if pieces.length === 1}
	<path class="fill" d={geometry.arc(0, at)} stroke-width={thickness} style:stroke={pieces[0]!.colour} />
{:else if pieces.length}
	<path class="fill" d={geometry.arc(0, nothing)} stroke-width={thickness} style:stroke={pieces[0]!.colour} />
	<path class="fill" d={geometry.arc(at - nothing, at)} stroke-width={thickness} style:stroke={pieces.at(-1)!.colour} />
	{#each pieces as piece, i (i)}
		<path class="piece" d={geometry.arc(piece.from, Math.min(at, piece.to + under))} stroke-width={thickness} style:stroke={piece.colour} />
	{/each}
{/if}

<style>
	path {
		fill: none;
		stroke-linecap: var(--k-line-cap);
	}
	.track {
		stroke: var(--_track);
	}
	.piece {
		stroke-linecap: butt;
	}
</style>
