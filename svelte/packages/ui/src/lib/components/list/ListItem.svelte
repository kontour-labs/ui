<script lang="ts" module>
	import type { HTMLAnchorAttributes, HTMLButtonAttributes, MouseEventHandler } from 'svelte/elements';
	import type { GroupPosition } from '../../foundation/group-position.ts';
	import type { Slot } from '../../foundation/slot.ts';
	import type { Colour, Length, Shape } from '../../theme/css.ts';

	export interface ListItemProps
		extends Omit<HTMLButtonAttributes, 'children' | 'disabled' | 'onclick' | 'type' | 'value' | 'name'>,
			Pick<HTMLAnchorAttributes, 'download' | 'hreflang' | 'referrerpolicy' | 'rel' | 'target'> {
		/** What the row is. It is also the row's name, so a row without one, a glyph in half of a `SplitListItem`, needs an `aria-label`. */
		label?: Slot;
		/** A second line, under the label. */
		supporting?: Slot;
		/** A small line over the label. */
		overline?: Slot;
		/** What comes first: usually an `<Icon>`. */
		leading?: Slot;
		/** What comes last: a value, a chevron, or a control of its own. */
		trailing?: Slot;
		/** What a press does. A row with neither this nor `href` is not a control. */
		onclick?: MouseEventHandler<HTMLElement>;
		/** Where a press goes, which makes the row a link. */
		href?: string;
		/** It is greyed, and can't be pressed. */
		disabled?: boolean;
		/** Whether this is the chosen one. A screen reader hears it as pressed, checked or selected, as the `role` has it. */
		selected?: boolean;
		/** Where the row sits in a run of them, which decides its corners. In a `ListGroup` it knows by itself. */
		position?: GroupPosition;
		/** The corners of a row by itself, and the outer ones of a group. Those between two rows are squarer. */
		shape?: Shape;
		/** Its ground. */
		containerColour?: Colour;
		/** Its ground while it is `selected`. */
		selectedContainerColour?: Colour;
		/** The colour of its title, unless it is selected. */
		contentColour?: Colour;
		/** The least it is tall. 48px, or 64px with a second line, where it is left out. */
		minHeight?: Length;
	}
</script>

<script lang="ts">
	import { provideNamedByContent } from '../../a11y/named-by-content.ts';
	import { inGroup } from '../../foundation/group-context.ts';
	import SlotContent from '../../foundation/SlotContent.svelte';
	import { press } from '../../interaction/press.ts';
	import { colourValue, cornerValue, lengthValue, radiusValue, styles } from '../../theme/css.ts';
	import { takeRail } from './rail-context.ts';

	let {
		label,
		supporting,
		overline,
		leading,
		trailing,
		onclick,
		href,
		disabled = false,
		selected,
		role,
		position,
		shape = 'container',
		containerColour = 'surfaceSunken',
		selectedContainerColour = 'accent.container',
		contentColour = 'content',
		minHeight,
		class: className,
		style,
		...rest
	}: ListItemProps = $props();

	const id = $props.id();
	provideNamedByContent(() => true);
	const grouped = inGroup();
	const rail = takeRail();
	const interactive = $derived(onclick !== undefined || href !== undefined);

	// A row of one line is too short for the theme's smoothed corner, which runs
	// out of side to ease along. A plain round one is nearer to Compose's there.
	const tight = $derived(shape === 'container' && !supporting && !overline);

	/** How ARIA says "this is the chosen one", which depends on what the row is. */
	const chosen = $derived.by(() => {
		if (selected === undefined) return {};
		if (role === 'radio' || role === 'checkbox' || role === 'switch' || role === 'menuitemradio') return { 'aria-checked': selected };
		if (role === 'option' || role === 'tab') return { 'aria-selected': selected };
		if (href !== undefined) return { 'aria-current': selected ? ('page' as const) : undefined };
		return { 'aria-pressed': selected };
	});
</script>

<!--
@component
A row: what it is, and what comes before and after it.

```svelte
<ListItem label="Perth Station" supporting="Platform 4" onclick={open}>
	{#snippet leading()}<Icon icon={IconTrain} />{/snippet}
	{#snippet trailing()}2 min{/snippet}
</ListItem>
```
-->
{#snippet words()}
	{@render rail?.rail()}
	{#if leading}
		<span class="leading">
			{#if rail}<span class="own" {@attach rail.leading}><SlotContent content={leading} /></span>{:else}<SlotContent content={leading} />{/if}
		</span>
	{/if}
	{#if label || overline || supporting}
		<span class="words">
			{#if overline}<span class="overline k-type-label-small"><SlotContent content={overline} /></span>{/if}
			{#if label}<span class="label k-type-body-medium"><SlotContent content={label} /></span>{/if}
			{#if supporting}<span class="supporting k-type-body-small"><SlotContent content={supporting} /></span>{/if}
		</span>
	{/if}
{/snippet}

<div
	class={['row', 'k-group-row', className]}
	data-position={position ?? (grouped ? 'grouped' : 'only')}
	data-lines={supporting || overline ? 'two' : 'one'}
	data-selected={selected ? '' : undefined}
	data-disabled={disabled ? '' : undefined}
	data-interactive={interactive ? '' : undefined}
	data-rail={rail ? (rail.clear ? 'clear' : 'on') : undefined}
	style={styles(
		{
			'--_container': colourValue(containerColour),
			'--_container-selected': colourValue(selectedContainerColour),
			'--_content': colourValue(contentColour),
			'--_radius': tight ? 'var(--k-shape-container-round)' : radiusValue(shape),
			'corner-shape': tight ? 'round' : cornerValue(shape),
			'--_min-height': lengthValue(minHeight),
		},
		style,
	)}
>
	<!--
		The control is the words, and its press reaches over the whole row. It is
		not the row itself, because a row may hold a switch or a button of its own
		at the end, and HTML allows no control inside another.
	-->
	{#if href !== undefined}
		<a
			{...rest as HTMLAnchorAttributes}
			{...chosen}
			class="action k-press"
			data-k-covers
			href={disabled ? undefined : href}
			role={role ?? (disabled ? 'link' : undefined)}
			aria-disabled={disabled || undefined}
			aria-describedby={typeof trailing === 'string' ? `${id}-trailing` : undefined}
			onclick={disabled ? undefined : onclick}
			{@attach press}
		>
			{@render words()}
		</a>
	{:else if onclick}
		<button
			{...rest}
			{...chosen}
			class="action k-press"
			data-k-covers
			type="button"
			{role}
			{disabled}
			aria-describedby={typeof trailing === 'string' ? `${id}-trailing` : undefined}
			{onclick}
			{@attach press}
		>
			{@render words()}
		</button>
	{:else}
		<div {...rest as object} class="action" data-k-covers {role}>
			{@render words()}
		</div>
	{/if}
	{#if trailing}
		<span class="trailing k-type-body-medium" id="{id}-trailing"><SlotContent content={trailing} /></span>
	{/if}
</div>

<style>
	.row {
		--_ink: var(--_content);
		--_muted: var(--k-colour-content-muted);
		--_ground: var(--_container);
		--_edge: calc(var(--k-high-contrast) * 100%);
		--_line: color-mix(in srgb, var(--k-colour-outline) var(--_edge), transparent);
		/* What is over what in here is its own affair, and never over what covers the page. */
		isolation: isolate;
		position: relative;
		display: flex;
		align-items: center;
		gap: var(--k-spacing-md);
		box-sizing: border-box;
		width: 100%;
		min-height: var(--_min-height, var(--k-list-item-min-height));
		padding: var(--k-spacing-xs) var(--k-spacing-md);
		border-radius: var(--_radius);
		background-color: var(--_ground);
		color: var(--_ink);
	}

	/*
	 * The edge is drawn over the row rather than round it, so that a row at high
	 * contrast is the same size as one that isn't.
	 */
	.row::after {
		content: '';
		position: absolute;
		inset: 0;
		border: var(--k-sizing-border-width) solid var(--_line);
		border-radius: inherit;
		corner-shape: inherit;
		pointer-events: none;
	}

	.row[data-lines='two'] {
		min-height: var(--_min-height, var(--k-list-item-two-line-min-height));
	}

	.row[data-interactive] {
		min-height: max(var(--_min-height, var(--k-list-item-min-height)), var(--k-sizing-min-touch-target));
	}
	.row[data-interactive][data-lines='two'] {
		min-height: max(var(--_min-height, var(--k-list-item-two-line-min-height)), var(--k-sizing-min-touch-target));
	}

	.row[data-selected] {
		--_ground: var(--_container-selected);
		--_ink: var(--k-colour-accent-on-container);
		--_line: color-mix(in srgb, var(--k-colour-accent-solid) var(--_edge), transparent);
	}

	.row[data-disabled] {
		--_ground: color-mix(in srgb, var(--k-colour-surface-sunken) 50%, transparent);
		--_ink: var(--k-colour-content-disabled);
		--_muted: var(--k-colour-content-disabled);
		--_line: color-mix(in srgb, var(--k-colour-outline) var(--_edge), transparent);
	}

	.action {
		/* A row is wide, and a wide thing that shrinks reads as the page moving. */
		--_press-scale: 1;
		display: flex;
		flex: 1;
		align-items: center;
		gap: var(--k-spacing-md);
		min-width: 0;
		margin: 0;
		padding: 0;
		border: 0;
		background: none;
		color: inherit;
		font: inherit;
		text-align: start;
		text-decoration: none;
	}

	/*
	 * The press, its wash and its ring are the whole row's. Any `scale`, even of
	 * 1, would make this box what they are measured from while it is pressed, and
	 * a press on the end of the row would be let go of somewhere else.
	 */
	.action.k-press {
		position: static;
		scale: none;
	}
	.action.k-press::after {
		inset: 0;
	}
	.action.k-press:focus-visible {
		outline: none;
	}
	.action.k-press:focus-visible::after {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}
	/* The row's own, by the variables: this is measured from the row, and is no child of it. */
	.row > .action.k-press::after {
		border-radius: var(--_radius-start, var(--_radius)) var(--_radius-start, var(--_radius)) var(--_radius-end, var(--_radius)) var(--_radius-end, var(--_radius));
		pointer-events: auto;
	}

	/* The square half of a split: what it holds is in its middle, and its words are as wide as they are. */
	:global([data-k-square='start']) > .row:first-child,
	:global([data-k-square='end']) > .row:last-child {
		padding-inline: var(--k-spacing-xs);
		gap: var(--k-spacing-xs);
		& > .action {
			justify-content: center;
			gap: var(--k-spacing-xs);
			& > .words {
				flex: 0 1 auto;
			}
		}
	}

	/*
	 * A timeline's row, with its rail down the start. The rail starts and stops at the
	 * middle of the label's first line, wherever that is, so the words' lines are lines of
	 * a grid that the rail's cells are in too, and it is as tall as the row.
	 */
	.row[data-rail] {
		padding-inline-start: 0;
	}
	/* With no ground there is nothing to edge, but the chosen one has its tint. */
	.row[data-rail='clear']:is(:not([data-selected]), [data-disabled]) {
		--_edge: 0%;
	}
	.row[data-rail='clear'][data-disabled] {
		--_ground: transparent;
	}
	.row[data-rail] > .action {
		display: grid;
		/* Never less than nothing, and not `1fr`: Chromium makes that room for a leg's margins, and a big node's row grew. */
		grid-template: minmax(0, 1fr) [overline] auto [label] auto [supporting] auto minmax(0, 1fr) / auto minmax(0, 1fr);
		align-self: stretch;
		align-items: start;
		gap: 0;
		padding-inline-start: var(--_rail-width);
		& > .leading {
			grid-area: 1 / 1 / -1;
			align-self: center;
			min-width: var(--_leading, 0px);
			margin-inline-end: var(--k-spacing-md);
			/* Times and numbers are read down the rows. */
			font-variant-numeric: tabular-nums;
		}
		& > .leading > .own {
			display: flex;
			align-items: center;
			min-width: 0;
		}
		& > .words {
			display: contents;
			& > * {
				grid-column: 2;
			}
			& > .overline {
				grid-row: overline;
			}
			& > .label {
				grid-row: label;
			}
			& > .supporting {
				grid-row: supporting;
			}
		}
	}

	.leading {
		--k-icon-size: var(--k-sizing-icon-large);
		display: flex;
		flex: none;
		align-items: center;
		color: var(--_muted);
	}

	.words {
		display: flex;
		flex: 1;
		flex-direction: column;
		min-width: 0;
	}

	.label,
	.supporting,
	.overline {
		display: -webkit-box;
		overflow: hidden;
		-webkit-box-orient: vertical;
		-webkit-line-clamp: 2;
		line-clamp: 2;
		overflow-wrap: break-word;
		text-box: var(--k-text-box, trim-both text);
	}

	.label {
		-webkit-line-clamp: var(--k-label-lines, 2);
		line-clamp: var(--k-label-lines, 2);
	}
	.overline {
		-webkit-line-clamp: 1;
		line-clamp: 1;
	}

	.supporting,
	.overline {
		color: var(--_muted);
	}

	/*
	 * Over the press, for a control of its own to be reached, and letting a
	 * press on anything else through to the row.
	 */
	.trailing {
		position: relative;
		z-index: 1;
		display: flex;
		flex: none;
		align-items: center;
		max-width: 50%;
		color: var(--_muted);
		pointer-events: none;
	}
	.trailing :global(:is(a, button, input, select, textarea, label, [role], [tabindex])) {
		pointer-events: auto;
	}
</style>
