<script lang="ts" module>
	import type { DayMarks } from './activity-marks.ts';

	/** The library's own: what a day of an `ActivityCalendar` has drawn on it. */
	export interface ActivityMarksProps {
		marks: DayMarks;
	}
</script>

<script lang="ts">
	import Icon from '../../foundation/Icon.svelte';
	import { colourValue, styles } from '../../theme/css.ts';

	let { marks }: ActivityMarksProps = $props();

	/** Smaller the more of them there are. */
	const shrink = [1, 0.85, 0.72, 0.62];
	const corners = ['top-end', 'top-start', 'bottom-end', 'bottom-start'];
	const halves = $derived(marks.icons.length > 1 || (marks.icons.length === 1 && marks.text !== undefined));
</script>

<span class="marks" aria-hidden="true" style={styles({ color: colourValue(marks.contentColour) })}>
	{#each marks.corners as colour, index (index)}<span class="corner" data-at={corners[index]} style:--_colour={colourValue(colour)}></span>{/each}
	{#if marks.dots.length}
		<span class="dots" style:--_shrink={shrink[marks.dots.length - 1]}>
			{#each marks.dots as colour, index (index)}<span style:background-color={colourValue(colour)}></span>{/each}
		</span>
	{/if}
	{#each marks.outlines as colour, index (index)}<span class="ring" style:--_ring={index} style:border-color={colourValue(colour)}></span>{/each}
	{#if marks.icons.length || marks.text !== undefined}
		<span class="content" data-halves={halves ? '' : undefined}>
			{#each marks.icons as icon, index (index)}<Icon {icon} class="mark-icon" />{/each}
			{#if marks.text !== undefined}<span class="room"><span class="text k-type-label-small" style:--_characters={[...marks.text].length}>{marks.text}</span></span>{/if}
		</span>
	{/if}
</span>

<style>
	.marks,
	.ring,
	.content {
		position: absolute;
		inset: 0;
	}
	.marks {
		container-type: size;
		overflow: hidden;
		border-radius: inherit;
		corner-shape: inherit;
		pointer-events: none;
	}

	/* The half of a square beyond its diagonal, which is a corner folded over. */
	.corner {
		position: absolute;
		width: 42%;
		height: 42%;
		background: linear-gradient(calc(var(--_angle) * var(--k-direction, 1)), transparent calc(50% - 0.4px), var(--_colour) calc(50% + 0.4px));
	}
	.corner[data-at='top-end'] {
		--_angle: 45deg;
		top: 0;
		inset-inline-end: 0;
	}
	.corner[data-at='top-start'] {
		--_angle: -45deg;
		top: 0;
		inset-inline-start: 0;
	}
	.corner[data-at='bottom-end'] {
		--_angle: 135deg;
		bottom: 0;
		inset-inline-end: 0;
	}
	.corner[data-at='bottom-start'] {
		--_angle: -135deg;
		bottom: 0;
		inset-inline-start: 0;
	}

	.dots {
		position: absolute;
		inset-inline: 0;
		top: 80%;
		display: flex;
		justify-content: center;
		gap: calc(6% * var(--_shrink));
		translate: 0 -50%;
	}
	.dots > span {
		width: calc(20% * var(--_shrink));
		aspect-ratio: 1;
		border-radius: var(--k-shape-pill);
		corner-shape: var(--k-corner-shape-capsule);
	}

	/*
	 * Centred on a line 2px in, and a second inside the first with a pixel between
	 * them. One with no room for a middle isn't drawn: in a cell of 8px the second
	 * was a blob, and off to one side.
	 */
	.ring {
		--_width: calc(var(--k-sizing-border-width) * 1.5);
		--_inset: calc(2px - var(--_width) / 2 + var(--_ring) * (var(--_width) + 1px));
		inset: var(--_inset);
		border: clamp(0px, (100cqw - 2 * (var(--_inset) + var(--_width))) * 1000, var(--_width)) solid;
		border-radius: inherit;
		corner-shape: inherit;
	}

	.content {
		display: grid;
		place-items: center;
	}
	.content[data-halves] {
		grid-template-columns: 1fr 1fr;
	}
	.content :global(.mark-icon) {
		width: 60%;
		height: auto;
		aspect-ratio: 1;
	}
	.content[data-halves] :global(.mark-icon) {
		width: 84%;
	}

	/*
	 * Smaller where there is more of it than there is room for. Its width isn't
	 * known, but figures are near enough 0.6 of their size, and it is mostly them.
	 */
	.room {
		container-type: inline-size;
		justify-self: stretch;
		margin-inline: 2px;
	}
	.content[data-halves] .room {
		margin-inline-start: 0;
	}
	.text {
		display: block;
		font-size: min(var(--k-type-label-small-size), 100cqi / (var(--_characters) * 0.62));
		text-align: center;
		text-box: var(--k-text-box, trim-both text);
		white-space: nowrap;
	}
</style>
