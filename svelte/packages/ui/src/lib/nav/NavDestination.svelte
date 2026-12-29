<!--
A destination, or a group's own row, as a surface draws it: a glyph in a circle,
one with its name under it, or a row. Which it is was settled by who is asking.
-->
<script lang="ts">
	import type { Snippet } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import type { HTMLAnchorAttributes, HTMLButtonAttributes } from 'svelte/elements';
	import { provideNamedByContent } from '../a11y/named-by-content.ts';
	import Icon from '../foundation/Icon.svelte';
	import Words from '../foundation/Words.svelte';
	import type { IconSource } from '../icons/icon-data.ts';
	import { press } from '../interaction/press.ts';
	import { useTheme } from '../theme/context.svelte.ts';
	import { badgeCentreInside, cornerInset } from './destination-fit.ts';

	interface Props extends Omit<HTMLButtonAttributes, 'children' | 'disabled' | 'type'> {
		label: string;
		icon?: IconSource;
		href?: string;
		disabled?: boolean;
		/** Whether the marker is on it. */
		marked: boolean;
		badge?: Snippet;
		trailing?: Snippet;
		layout: 'stacked' | 'row';
		/** Whether its name is for reading, and not only for a screen reader. */
		named: boolean;
		/** Whether the name is drawn at all, which it still is on its way out. */
		drawn?: boolean;
		/** Whether the marker is all of it, so that a press washes all of it too. */
		covers?: boolean;
		/** How many groups it is in. */
		nest?: number;
	}
	let {
		label,
		icon,
		href,
		disabled = false,
		marked,
		badge,
		trailing,
		layout,
		named,
		drawn = named,
		covers = false,
		nest = 0,
		class: className,
		...rest
	}: Props = $props();

	const theme = useTheme();
	provideNamedByContent(() => true);

	const stacked = $derived(layout === 'stacked');
	/** With its name inside the marker too, everything is drawn in. */
	const compact = $derived(stacked && covers && named);
	/** A row that is only words has no empty box where a glyph would be, once there is room for the words. */
	const hasGlyph = $derived(icon !== undefined || stacked || !named);
	const initial = $derived(theme.formats.uppercase(theme.formats.firstGrapheme(label.trim())));

	/** Clear of the marker's edge, and so of the bar. */
	const margin = 2;
	/** What the marker's corners take off the line the name is on, at each end, and how far in the badge has to come. */
	let corner = $state(cornerInset(24, 6));
	let shift = $state.raw({ x: 0, y: 0 });

	const fits: Attachment<HTMLElement> = (cell) => {
		if (!compact) return;
		const measure = () => {
			const inset = parseFloat(getComputedStyle(cell).getPropertyValue('--k-nav-marker-inset')) || 0;
			const marker = { width: cell.offsetWidth - 2 * inset, height: cell.offsetHeight - 2 * inset };
			const radius = Math.min(parseFloat(getComputedStyle(cell).borderTopLeftRadius) || 0, marker.width / 2, marker.height / 2);
			const [words, glyph, mark] = ['words', 'glyph', 'mark'].map((name) => cell.querySelector<HTMLElement>(`[data-k-nav-part='${name}']`));
			if (!words || !glyph || marker.width <= 0) return;
			corner = cornerInset(radius, cell.offsetHeight - inset - (words.offsetTop + words.offsetHeight));
			if (!mark?.offsetWidth) return;
			const at = { x: (cell.offsetWidth + glyph.offsetWidth) / 2 - inset, y: glyph.offsetTop - inset };
			const to = badgeCentreInside(at, { width: mark.offsetWidth, height: mark.offsetHeight }, marker, radius, margin);
			// From where CSS has it: on the glyph's corner, and no nearer the top than the margin.
			const resting = Math.max(at.y, margin + mark.offsetHeight / 2);
			const next = { x: Math.round(to.x - at.x), y: Math.round(to.y - resting) };
			if (next.x !== shift.x || next.y !== shift.y) shift = next;
		};
		const watching = new ResizeObserver(measure);
		watching.observe(cell);
		const mark = cell.querySelector(`[data-k-nav-part='mark']`);
		if (mark) watching.observe(mark);
		return () => watching.disconnect();
	};

	const look = $derived({
		class: ['destination', 'k-press', 'k-focus-ring', className],
		'data-layout': compact ? 'compact' : layout,
		'data-covers': covers || undefined,
		'data-marked': marked ? '' : undefined,
		'data-named': named ? '' : undefined,
		'data-off': disabled ? '' : undefined,
	});
</script>

{#snippet drawing()}
	{#if icon}<Icon {icon} />{:else}<span class={compact ? 'initial k-type-title-small' : 'initial k-type-title-medium'} aria-hidden="true">{initial}</span>{/if}
{/snippet}
{#snippet name()}
	{#if drawn}
		<span class={stacked ? 'label k-type-label-small' : 'label k-type-body-medium'} data-k-nav-part="words"><span class="line"><Words>{label}</Words></span></span>
	{:else}
		<span class="said">{label}</span>
	{/if}
{/snippet}
{#snippet content()}
	<!-- The name first, so that it is read before what the badge says, though it is drawn after. -->
	{@render name()}
	{#if hasGlyph}
		<span class="glyph" data-k-nav-part="glyph" data-letter={icon ? undefined : ''}>
			<span class="drawn">{@render drawing()}</span>
			{#if badge}
				<span class="badge"><span class="mark" data-k-nav-part="mark" style:translate={compact && (shift.x || shift.y) ? `calc(var(--k-direction, 1) * ${shift.x}px) ${shift.y}px` : undefined}>{@render badge()}</span></span>
			{/if}
		</span>
	{/if}
	{#if !hasGlyph && badge}{@render badge()}{/if}
	{#if trailing && drawn}<span class="trailing" aria-hidden={named ? undefined : 'true'}>{@render trailing()}</span>{/if}
{/snippet}

{#if href !== undefined}
	<a
		{...rest as HTMLAnchorAttributes}
		{...look}
		href={disabled ? undefined : href}
		role={disabled ? 'link' : undefined}
		aria-disabled={disabled || undefined}
		onclick={disabled ? undefined : (rest.onclick as HTMLAnchorAttributes['onclick'])}
		style:--_corner={compact ? `${corner}px` : undefined}
		style:--_nest={nest || undefined}
		{@attach press}
		{@attach fits}
	>
		{@render content()}
	</a>
{:else}
	<button {...rest} {...look} type="button" {disabled} style:--_corner={compact ? `${corner}px` : undefined} style:--_nest={nest || undefined} {@attach press} {@attach fits}>
		{@render content()}
	</button>
{/if}

<style>
	:where(.destination) {
		/* What is pressed is about to have the marker on it, and a marker doesn't shrink. */
		--_press-scale: 1;
		--_height: max(var(--k-sizing-min-touch-target), var(--k-nav-glyph-height));
		--k-icon-size: var(--k-sizing-icon-large);
		position: relative;
		display: flex;
		box-sizing: border-box;
		min-width: 0;
		min-height: var(--_height);
		margin: 0;
		padding: 0;
		border: 0;
		border-radius: var(--k-nav-radius);
		corner-shape: var(--k-nav-corner);
		background: none;
		color: var(--k-nav-content);
		font: inherit;
		text-align: start;
		text-decoration: none;
		transition: color var(--k-motion-tween-fast);
	}
	:where(.destination[data-marked]) {
		color: var(--k-nav-selected);
	}
	:where(.destination[data-off]) {
		color: var(--k-nav-disabled);
	}
	.destination.k-press:is(:active, :global([data-k-pressed])) {
		scale: none;
	}

	/* A press that has become a drag of the marker isn't one of the destination it began on. */
	:global([data-k-dragging]) .destination::after {
		background-color: transparent;
	}

	.glyph,
	.drawn,
	.mark,
	.trailing {
		display: flex;
		flex: none;
		align-items: center;
		justify-content: center;
	}
	.glyph {
		position: relative;
		order: -1;
	}
	.drawn {
		transition: scale var(--k-motion-spring-bouncy);
	}
	.destination[data-marked] .drawn {
		scale: var(--k-nav-selected-icon-scale);
	}
	.initial {
		white-space: nowrap;
		text-box: var(--k-text-box, trim-both text);
	}

	/* The badge is on the glyph's top corner, by its own middle, and never past the box round the glyph. */
	.badge {
		position: absolute;
		inset-block-start: 0;
		inset-inline-end: 0;
		display: flex;
		flex-direction: row-reverse;
		align-items: safe center;
		justify-content: safe center;
		width: calc(var(--_box-width) - var(--k-icon-size));
		height: calc(var(--_box-height) - var(--k-icon-size));
		pointer-events: none;
	}

	.label {
		min-width: 0;
	}
	.line {
		display: block;
		overflow: hidden;
		white-space: nowrap;
		text-box: var(--k-text-box, trim-both text);
	}
	.said {
		position: absolute;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}

	/* In a bar. */
	.destination[data-layout='stacked'] {
		--_box-width: var(--k-nav-glyph-width);
		--_box-height: var(--k-nav-glyph-height);
		flex-direction: column;
		align-items: center;
		justify-content: center;
		gap: var(--k-spacing-xxs);
		min-width: max(var(--k-sizing-min-touch-target), var(--k-nav-glyph-width));
	}
	.destination[data-layout='stacked'][data-named] {
		padding-bottom: var(--k-spacing-xxs);
	}
	.destination[data-layout='stacked'] .glyph {
		width: var(--_box-width);
		height: var(--_box-height);
	}
	.destination[data-layout='stacked'] .label {
		max-width: 100%;
	}
	/* The marker goes round the glyph alone, so the wash does too. */
	.destination[data-layout='stacked']:not([data-covers])::after {
		inset: 0 auto auto 50%;
		width: var(--k-nav-glyph-width);
		height: var(--k-nav-glyph-height);
		translate: -50% 0;
	}
	.destination[data-layout='stacked']:not([data-covers], [data-named])::after {
		top: 50%;
		translate: -50% -50%;
	}

	.destination[data-layout='compact'] {
		--_padding: 6px;
		--_margin: 2px;
		/* What the marker's round corners take off the name's line at each end. A cell as wide as its name has room for that too. */
		--_taken: calc(var(--k-nav-marker-inset) + var(--_corner) + var(--_margin));
		--k-icon-size: var(--k-sizing-icon-medium);
		flex-direction: column;
		align-items: center;
		justify-content: center;
		gap: 2px;
		padding: var(--_padding) max(var(--_padding), var(--_taken));
	}
	.destination[data-layout='compact'] .glyph {
		width: var(--k-icon-size);
		height: var(--k-icon-size);
		position: static;
	}
	.destination[data-layout='compact'] .label {
		display: flex;
		align-items: center;
		/* No wider than the marker is there, between its round corners. */
		max-width: calc(100% + 2 * max(0px, var(--_padding) - var(--_taken)));
		height: 1lh;
	}
	.destination[data-layout='compact'] .line {
		text-overflow: ellipsis;
	}
	.destination[data-layout='compact'] .badge {
		inset-block-start: calc(var(--k-nav-marker-inset) + var(--_margin));
		inset-inline: calc(50% + var(--k-icon-size) / 2 - 20px) auto;
		align-items: flex-start;
		justify-content: center;
		width: 40px;
		height: auto;
	}

	/* In a rail. */
	.destination[data-layout='row'] {
		--_box-width: var(--k-nav-inline-glyph);
		--_box-height: var(--k-sizing-icon-large);
		align-items: center;
		gap: var(--k-spacing-xs);
		width: calc(100% - var(--k-nav-nest-indent) * var(--_nest, 0) * var(--k-nav-reveal, 1));
		min-height: var(--k-sizing-min-touch-target);
		margin-inline-start: calc(var(--k-nav-nest-indent) * var(--_nest, 0) * var(--k-nav-reveal, 1));
		padding: var(--k-spacing-sm);
	}
	/* The pill the marker will be, which is drawn in from the ends of the row. */
	.destination[data-layout='row']::after {
		inset-inline: var(--k-spacing-xxs);
	}
	.destination[data-layout='row'] .glyph {
		width: var(--_box-width);
		height: var(--_box-height);
	}
	.destination[data-layout='row'] .glyph[data-letter] > .drawn {
		opacity: var(--k-nav-initial, 1);
	}
	.destination[data-layout='row'] .label {
		flex: 1;
	}
	.destination[data-layout='row'] .line {
		text-overflow: ellipsis;
	}
	.destination[data-layout='row'] :is(.label, .trailing) {
		opacity: var(--k-nav-fade, 1);
	}
</style>
