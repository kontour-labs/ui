<!--
A bar whose title is in the middle of the bar, and not of what its controls left.
A sheet's header and a page's top bar are both one.

A title that doesn't fit in the middle is laid out as one that was never centred,
against what leads it, rather than in the middle of the room that is left, which
only looks like a mistake. What has to fit is its first line: one under it is cut
to the room the first has.

The first element in `title` is that line. Until the script runs, CSS puts the
title in the middle wherever there is room, which is right for nearly all of them.
-->
<script lang="ts">
	import type { Snippet } from 'svelte';

	interface Props {
		centred?: boolean;
		/** Room at each edge, inside the bar. Put round the bar instead, two that differ would move its middle. */
		startInset?: string;
		endInset?: string;
		/** Kept between the title and the controls, on a side that has any. */
		gap?: string;
		leading?: Snippet;
		title: Snippet;
		trailing?: Snippet;
	}
	let { centred = false, startInset = '0px', endInset = '0px', gap = '0px', leading, title, trailing }: Props = $props();

	let bar = $state<HTMLElement>();
	let lead = $state<HTMLElement>();
	let words = $state<HTMLElement>();
	let trail = $state<HTMLElement>();
	/** The room on each side of a title in the middle, or `false` where there isn't enough between them. Nothing until it is measured. */
	let side = $state<number | false>();

	/** As it is laid out, whatever it is scaled by. */
	const widthOf = (element: HTMLElement) => parseFloat(getComputedStyle(element).width);

	function measure() {
		const heading = words?.firstElementChild;
		if (!bar || !lead || !trail || !(heading instanceof HTMLElement)) return;
		const { width, maxWidth } = heading.style;
		Object.assign(heading.style, { width: 'max-content', maxWidth: 'none' });
		const wish = Math.ceil(widthOf(heading));
		Object.assign(heading.style, { width, maxWidth });
		const each = Math.max(widthOf(lead), widthOf(trail));
		side = wish <= widthOf(bar) - 2 * each && each;
	}
	$effect(() => {
		if (!centred || !bar || !lead || !words || !trail) return;
		const watching = new ResizeObserver(measure);
		for (const each of [bar, lead, trail, ...words.children]) watching.observe(each);
		return () => watching.disconnect();
	});

	const columns = $derived.by(() => {
		if (!centred || side === false) return 'auto minmax(0, 1fr) auto';
		return side === undefined ? 'minmax(max-content, 1fr) auto minmax(max-content, 1fr)' : `${side}px minmax(0, 1fr) ${side}px`;
	});
</script>

<div bind:this={bar} class="bar" data-centred={centred && side !== false ? '' : undefined} style:grid-template-columns={columns}>
	<div bind:this={lead} class="lead" style:padding-inline-start={startInset} style:padding-inline-end={leading ? gap : undefined}>{@render leading?.()}</div>
	<div bind:this={words} class="title">{@render title()}</div>
	<div bind:this={trail} class="trail" style:padding-inline-start={trailing ? gap : undefined} style:padding-inline-end={endInset}>{@render trailing?.()}</div>
</div>

<style>
	.bar {
		display: grid;
		align-items: center;
		width: 100%;
	}
	.lead,
	.trail {
		box-sizing: border-box;
		width: max-content;
	}
	.trail {
		justify-self: end;
	}
	.title {
		display: flex;
		flex-direction: column;
		align-items: flex-start;
		min-width: 0;
	}
	.title > :global(*) {
		box-sizing: border-box;
		max-width: 100%;
	}
	[data-centred] > .title {
		align-items: center;
		text-align: center;
	}
</style>
