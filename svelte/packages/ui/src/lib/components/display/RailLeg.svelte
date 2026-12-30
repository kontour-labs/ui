<script lang="ts">
	import type { Attachment } from 'svelte/attachments';
	import { enclosingTheme } from '../../theme/context.svelte.ts';
	import { colourValue, lengthValue, styles } from '../../theme/css.ts';
	import './rail.css';
	import type { RailLeg } from './timeline.ts';

	let { leg, across = false }: { leg: RailLeg; across?: boolean } = $props();

	const theme = enclosingTheme();
	/** A dot is a point, and a point with no end to it is nothing at all. */
	const dots = $derived(theme?.choices.tokens.shapes?.lineCap === 'butt' ? 'square' : undefined);

	const up = $derived(leg.side === 'above');
	const bends = $derived(leg.from !== leg.to);
	/** The lanes at its top and its bottom. */
	const [top, bottom] = $derived(up ? [leg.to, leg.from] : [leg.from, leg.to]);
	const seams = $derived(leg.side === 'through' ? 'start end' : leg.whole ? undefined : up ? 'start' : 'end');

	// From the node's end, which is where its dots and dashes are counted from.
	const path = $derived.by(() => {
		if (across) return 'M0 0H100';
		// A line that goes on in the next row runs over the seam, or a row that ends between two pixels would leave a hair of a gap.
		const on = seams && leg.style === 'solid' ? 3 : 0;
		if (!bends) return up ? `M0 ${100 + (seams === 'start end' ? on : 0)}V${-on}` : `M0 ${seams === 'start end' ? -on : 0}V${100 + on}`;
		const [first, last] = leg.from > leg.to ? [100, 0] : [0, 100];
		return up ? `M${first} 100C${first} 50 ${last} 50 ${last} 0` : `M${first} 0C${first} 50 ${last} 50 ${last} 100`;
	});

	const travel = $derived(leg.travel);
	const moves = $derived(travel?.band ? travel.motion : undefined);
	const places = $derived(travel && (up ? { top: travel.to, bottom: travel.from } : { top: travel.from, bottom: travel.to }));

	/** A stretch of the connector, as how far down this piece of it that starts and ends, or `undefined` where none of it is here. */
	function stretch(from: number, to: number): { '--_low': number; '--_high': number } | undefined {
		if (!places) return undefined;
		const down = (at: number) => (at - places.top) / (places.bottom - places.top);
		const [low, high] = [down(from), down(to)].sort((a, b) => a - b) as [number, number];
		// Past an end that it reaches, for the line's own end there.
		return high > 0 && low < 1 ? { '--_low': low <= 0 ? -9 : low, '--_high': high >= 1 ? 9 : high } : undefined;
	}
	const travelled = $derived(travel && travel.passed > 0 ? (travel.reversed ? stretch(1 - travel.passed, 1) : stretch(0, travel.passed)) : undefined);
	/** Being travelled, with no saying how far along: a piece as long as the band, at the end the journey came in at. */
	const stub = $derived(travel?.band && travel.passed === 0 ? (travel.reversed ? stretch(0.65, 1) : stretch(0, 0.35)) : undefined);
	/** What of the connector is still to cover. */
	const left = $derived(!travel ? [0, 1] : travel.reversed ? [0, 1 - travel.passed] : [travel.passed, 1]) as [number, number];

	/** Enough for a leg 88px long before it has been measured. CSS knows how many it has room for. */
	let room = $state(8);
	const arrows = $derived(moves === 'arrows' ? room : moves === 'arrow' ? 1 : 0);

	const lively: Attachment<HTMLElement> = (element) => {
		const watching = new ResizeObserver(() => {
			const needed = Math.ceil((element.offsetHeight + element.offsetWidth) / 11);
			if (needed > room) room = needed;
		});
		watching.observe(element);
		return () => watching.disconnect();
	};
</script>

{#snippet line(name: string, colour: string | undefined, part?: Record<string, number>)}
	<svg class={['k-rail-path', name]} viewBox="0 0 100 100" preserveAspectRatio="none" style={styles({ '--_colour': colour, ...part })}>
		<path d={path} />
	</svg>
{/snippet}
{#snippet chevrons()}
	{#each { length: arrows }, nth (nth)}
		<svg class="k-rail-arrow" viewBox="-1 -1 2 2" style:--_nth={nth}><path d="M-1 -0.4L0 0.4L1 -0.4" /></svg>
	{/each}
{/snippet}

{#if leg.style !== 'none'}
	<span
		class="k-rail-leg"
		aria-hidden="true"
		data-style={leg.style}
		data-seams={seams}
		data-bends={bends ? '' : undefined}
		data-across={across ? '' : undefined}
		data-moves={moves}
		style={styles({
			'--_leg-width': lengthValue(leg.width),
			'--_dots': dots,
			'--_lane-from': Math.min(leg.from, leg.to),
			'--_lanes': bends ? Math.abs(leg.from - leg.to) : undefined,
			'--_starts-over': bends ? (top > bottom ? 1 : 0) : undefined,
			...(places && moves
				? {
						'--_top': places.top,
						'--_bottom': places.bottom,
						'--_since': Math.min(places.top, places.bottom),
						'--_until': Math.max(places.top, places.bottom),
						'--_facing': places.bottom > places.top ? '0deg' : '180deg',
						'--_left-from': left[0],
						'--_left-to': left[1],
						'--_stands': (left[0] + left[1]) / 2,
					}
				: undefined),
		})}
		{@attach moves === 'arrows' && lively}
	>
		{@render line('k-rail-under', colourValue(leg.colour))}
		{#if travelled}
			{@render line(moves ? 'k-rail-part k-rail-still' : 'k-rail-part', colourValue(travel!.colour), travelled)}
		{/if}
		{#if moves === 'band'}
			{#if stub}{@render line('k-rail-part k-rail-still', colourValue(travel!.ink), stub)}{/if}
			{@render line('k-rail-part k-rail-band k-rail-moving', colourValue(travel!.ink))}
		{:else if moves}
			<span class="k-rail-moving k-rail-arrows" style:--_colour={colourValue(travel!.ink)}>{@render chevrons()}</span>
			<span class="k-rail-still k-rail-arrows" style:--_colour={colourValue(travel!.ink)}>
				{@render chevrons()}
				{#if moves === 'arrows'}<svg class="k-rail-arrow k-rail-lone" viewBox="-1 -1 2 2"><path d="M-1 -0.4L0 0.4L1 -0.4" /></svg>{/if}
			</span>
		{/if}
	</span>
{/if}
