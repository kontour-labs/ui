<script lang="ts" module>
	import type { TagProps } from './Tag.svelte';
	import type { TagFlow, TagJoin } from './tag-group.ts';

	/** The library's own: a tag, or a part of a group of them. */
	export interface TagBodyProps extends TagProps {
		join?: TagJoin;
		flow?: TagFlow;
		/** Whether it is the colour of the part before it, and needs a line between them. */
		seam?: boolean;
	}
</script>

<script lang="ts">
	import type { HTMLAnchorAttributes } from 'svelte/elements';
	import { provideNamedByContent } from '../../a11y/named-by-content.ts';
	import { contentColour } from '../../foundation/surface-colours.ts';
	import Words from '../../foundation/Words.svelte';
	import { press } from '../../interaction/press.ts';
	import { colourValue, cornerValue, radiusValue, styles } from '../../theme/css.ts';
	import '../../theme/tone.ts';
	import '../../theme/tone.css';

	let {
		children,
		onclick,
		href,
		disabled = false,
		tone = 'neutral',
		containerColour,
		shape,
		join,
		flow,
		seam,
		class: className,
		style,
		'aria-label': label,
		...rest
	}: TagBodyProps = $props();

	provideNamedByContent(() => true);

	const interactive = $derived(onclick !== undefined || href !== undefined);
	const cut = $derived(join === 'diagonal' || join === 'flow');

	const shared = $derived({
		class: ['tag', 'k-type-label-small', interactive && 'k-press k-focus-ring k-touch-target', cut && 'cut', className],
		'data-k-tone': tone,
		'data-ground': containerColour ?? tone,
		'data-join': join,
		'data-flow': flow,
		'data-seam': seam ? '' : undefined,
		style: styles(
			{
				'--_container': colourValue(containerColour),
				'--_ink': containerColour && contentColour(containerColour),
				'--_radius': shape === 0 ? '0px' : radiusValue(shape),
				'--_corner': cornerValue(shape),
			},
			style,
		),
	});
</script>

{#snippet content()}
	{#if cut}<span class="ground" aria-hidden="true"></span>{/if}
	{#if label && !interactive}
		<!-- Something that is only words can't be given a name in place of them, so the words are what is swapped. -->
		<span class="said">{label}</span>
		<span class="content" aria-hidden="true"><Words>{@render children()}</Words></span>
	{:else}
		<span class="content"><Words>{@render children()}</Words></span>
	{/if}
{/snippet}

{#if href !== undefined}
	<a
		{...rest as HTMLAnchorAttributes}
		{...shared}
		aria-label={label}
		href={disabled ? undefined : href}
		role={disabled ? 'link' : undefined}
		aria-disabled={disabled || undefined}
		onclick={disabled ? undefined : onclick}
		{@attach press}
	>
		{@render content()}
	</a>
{:else if onclick}
	<button {...rest} {...shared} aria-label={label} type="button" {disabled} {onclick} {@attach press}>
		{@render content()}
	</button>
{:else}
	<span {...rest as object} {...shared}>{@render content()}</span>
{/if}

<style>
	.tag {
		--_border-width: var(--k-sizing-border-width);
		--_container: var(--k-tone-container);
		--_ink: var(--k-tone-ink);
		--_edge: calc(var(--k-high-contrast) * 100%);
		--_line: var(--k-tone-border);
		/* What a line of it comes to, for a finger's room round it. */
		--_height: calc(var(--k-type-label-small-size) * var(--k-type-label-small-line-height) + 6px);
		--k-icon-size: 12px;
		position: relative;
		display: inline-flex;
		align-items: center;
		justify-content: center;
		box-sizing: border-box;
		min-width: 0;
		max-width: 100%;
		padding-block: calc(3px - var(--_border-width));
		padding-inline: calc(8px + var(--_before, 0px) - var(--_border-width)) calc(8px + var(--_after, 0px) - var(--_border-width));
		border: var(--_border-width) solid color-mix(in srgb, var(--_line) var(--_edge), transparent);
		background-color: var(--_container);
		color: var(--_ink);
		text-align: start;
		text-decoration: none;
		text-transform: var(--k-label-case);
		white-space: nowrap;
		vertical-align: middle;
	}
	/* A group's tags take its corners. One by itself has its own, and not those of the card or the row it is in. */
	.tag:not([data-join]) {
		--_radius: initial;
		--_corner: initial;
	}
	/* Its corners weigh nothing, so that a group can square the ones that meet. */
	:where(.tag) {
		border-radius: var(--_radius, var(--k-shape-control));
		corner-shape: var(--_corner, var(--k-corner-shape-capsule));
	}
	.tag[data-k-tone='accent'] {
		--_line: var(--k-tone-solid);
	}
	.tag:is(:disabled, [aria-disabled='true']) {
		color: var(--k-colour-content-disabled);
	}

	/*
	 * A finger that lands just beside a short one presses it too. Nothing is kept clear for
	 * that, which would be a hole in a line of words, so it is no further than the space
	 * between two tags: past that it would take what was meant for the one before it.
	 */
	.tag:is(a, button)::before {
		inset-inline: calc((clamp(-8px, (100% + 2 * var(--_border-width) - var(--k-sizing-min-touch-target)) / 2, 0px) - var(--_border-width)) * var(--k-target-room, 1));
	}

	/* One line, which ends in an ellipsis where there isn't room for it. */
	.content {
		display: block;
		min-width: 0;
		overflow: hidden;
		text-overflow: ellipsis;
	}
	.content:has(> :global(.icon)) {
		display: flex;
		align-items: center;
		gap: 4px;
	}
	.said {
		position: absolute;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
	}

	/*
	 * In a group. A part starts where the one before it ends, less how far the cut
	 * between them reaches, and a pixel less again where they touch: both soften
	 * the same slanting edge, and the page would show through it.
	 */
	.tag[data-join] {
		--_gap: var(--_spacing);
		--_slant: 0px;
		--_start-radius: var(--_radius);
		--_end-radius: var(--_radius);
		margin: 0;
		/* Its column is narrower than it is, by as much as it lies under the one before. */
		max-width: none;
		border-start-start-radius: var(--_start-radius);
		border-end-start-radius: var(--_start-radius);
		border-start-end-radius: var(--_end-radius);
		border-end-end-radius: var(--_end-radius);
	}
	.tag[data-seam]:not(:first-child) {
		--_gap: max(1px, var(--_spacing));
		--_bleed: 0px;
	}
	.tag[data-join]:not(:first-child) {
		margin-inline-start: calc(var(--_gap) - var(--_slant) - var(--_bleed-by, 0px));
		--_start-radius: min(var(--_inner), var(--_radius));
	}
	.tag[data-join]:not(:last-child) {
		--_end-radius: min(var(--_inner), var(--_radius));
	}
	.tag[data-join]:focus-visible {
		z-index: 1;
	}

	/*
	 * Cut on a slant or to a point. What is cut is a ground behind the words, so
	 * that the ring round one that has the focus is not cut with it.
	 */
	.tag.cut {
		--_slant: 6px;
		--_bleed-by: var(--_bleed);
		--_inner: 0px;
		isolation: isolate;
		border-color: transparent;
		background: none;
	}
	.tag.cut:not(:first-child) {
		--_before: 3px;
	}
	.tag.cut:not(:last-child) {
		--_after: 3px;
	}
	.tag.cut[data-flow='forward']:not(:first-child) {
		--_before: 6px;
	}
	.tag.cut[data-flow='backward']:not(:last-child) {
		--_after: 6px;
	}

	.ground,
	.ground::before,
	.ground::after {
		position: absolute;
		inset: calc(var(--_border-width) * -1);
		corner-shape: inherit;
	}
	/*
	 * By where they are and not by which comes first, since a shape in CSS is drawn
	 * left to right: read the other way, all of this is turned over at once.
	 */
	.ground {
		border-radius: var(--_start-radius) var(--_end-radius) var(--_end-radius) var(--_start-radius);
		z-index: -1;
		background-color: color-mix(in srgb, var(--_line) var(--_edge), var(--_container));
		clip-path: var(--_outline);
	}
	/* The colour, inside the line that high contrast draws round it. */
	.ground::before {
		content: '';
		inset: var(--_line-in);
		border-radius: max(0px, var(--_start-radius) - var(--_line-in)) max(0px, var(--_end-radius) - var(--_line-in))
			max(0px, var(--_end-radius) - var(--_line-in)) max(0px, var(--_start-radius) - var(--_line-in));
		background-color: var(--_container);
		clip-path: var(--_inline);
	}
	/* The wash of a press, cut as the ground is. */
	.ground::after {
		content: '';
		inset: 0;
		border-radius: inherit;
		transition: background-color var(--k-motion-tween-fast);
	}
	.tag.cut::after {
		content: none;
	}
	@media (hover: hover) {
		.tag.cut.k-press:hover:not(:disabled, [aria-disabled='true']) .ground::after {
			background-color: var(--k-colour-overlay-hover);
		}
	}
	.tag.cut.k-press:is(:active, [data-k-pressed]):not(:disabled, [aria-disabled='true']) .ground::after {
		background-color: var(--k-colour-overlay-pressed);
	}

	/*
	 * Each side of the cut, as how far in from the edge it is at its corners and
	 * at its middle, and the same for the shape inside the line. A line of the
	 * same thickness all along is further in, measured across, the more it leans.
	 */
	.cut {
		--_line-in: calc(var(--_border-width) * var(--k-high-contrast));
		--_start: 0px;
		--_start-middle: 0px;
		--_end: 0px;
		--_end-middle: 0px;
		--_start-in: 0px;
		--_start-middle-in: 0px;
		--_end-in: 0px;
		--_end-middle-in: 0px;
	}
	.cut[data-join='diagonal'] > .ground {
		--_outline: polygon(var(--_start) 0, 100% 0, calc(100% - var(--_end)) 100%, 0 100%);
		--_inline: polygon(
			calc(var(--_start) - var(--_start-in)) 0,
			calc(100% - var(--_end-in)) 0,
			calc(100% - var(--_end) + var(--_end-in)) 100%,
			var(--_start-in) 100%
		);
	}
	.cut[data-join='diagonal']:not(:first-child) {
		--_start: 6px;
		--_start-in: calc(var(--_line-in) * 0.3);
	}
	.cut[data-join='diagonal']:not(:last-child) {
		--_end: 6px;
		--_end-in: calc(var(--_line-in) * 0.3);
	}

	/* The points are blunt: each side turns through a small curve, and the notch it sits in by the same one. */
	.cut[data-join='flow'] > .ground {
		--_outline: polygon(
			var(--_start) 0,
			calc(100% - var(--_end)) 0,
			calc(100% - var(--_end) * 0.12 - var(--_end-middle) * 0.88) 44%,
			calc(100% - var(--_end) * 0.075 - var(--_end-middle) * 0.925) 47%,
			calc(100% - var(--_end) * 0.06 - var(--_end-middle) * 0.94) 50%,
			calc(100% - var(--_end) * 0.075 - var(--_end-middle) * 0.925) 53%,
			calc(100% - var(--_end) * 0.12 - var(--_end-middle) * 0.88) 56%,
			calc(100% - var(--_end)) 100%,
			var(--_start) 100%,
			calc(var(--_start) * 0.12 + var(--_start-middle) * 0.88) 56%,
			calc(var(--_start) * 0.075 + var(--_start-middle) * 0.925) 53%,
			calc(var(--_start) * 0.06 + var(--_start-middle) * 0.94) 50%,
			calc(var(--_start) * 0.075 + var(--_start-middle) * 0.925) 47%,
			calc(var(--_start) * 0.12 + var(--_start-middle) * 0.88) 44%
		);
		--_inline: polygon(
			var(--_start-in) 0,
			calc(100% - var(--_end-in)) 0,
			calc(100% - var(--_end-in) * 0.12 - var(--_end-middle-in) * 0.88) 44%,
			calc(100% - var(--_end-in) * 0.06 - var(--_end-middle-in) * 0.94) 50%,
			calc(100% - var(--_end-in) * 0.12 - var(--_end-middle-in) * 0.88) 56%,
			calc(100% - var(--_end-in)) 100%,
			var(--_start-in) 100%,
			calc(var(--_start-in) * 0.12 + var(--_start-middle-in) * 0.88) 56%,
			calc(var(--_start-in) * 0.06 + var(--_start-middle-in) * 0.94) 50%,
			calc(var(--_start-in) * 0.12 + var(--_start-middle-in) * 0.88) 44%
		);
	}
	.cut[data-flow='forward']:not(:first-child) {
		--_start-middle: 6px;
		--_start-in: calc(var(--_line-in) * 0.68);
		--_start-middle-in: calc(6px + var(--_line-in) * 0.14);
	}
	.cut[data-flow='forward']:not(:last-child) {
		--_end: 6px;
		--_end-in: calc(6px - var(--_line-in) * 0.41);
		--_end-middle-in: calc(var(--_line-in) * 0.14);
	}
	.cut[data-flow='backward']:not(:first-child) {
		--_start: 6px;
		--_start-in: calc(6px - var(--_line-in) * 0.41);
		--_start-middle-in: calc(var(--_line-in) * 0.14);
	}
	.cut[data-flow='backward']:not(:last-child) {
		--_end-middle: 6px;
		--_end-in: calc(var(--_line-in) * 0.68);
		--_end-middle-in: calc(6px + var(--_line-in) * 0.14);
	}

	.cut > .ground {
		scale: var(--k-direction, 1) 1;
	}
</style>
