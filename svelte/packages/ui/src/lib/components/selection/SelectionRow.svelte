<script lang="ts" module>
	import type { HTMLAnchorAttributes, HTMLInputAttributes, MouseEventHandler } from 'svelte/elements';
	import type { GroupPosition } from '../../foundation/group-position.ts';
	import type { Slot } from '../../foundation/slot.ts';

	export interface SelectionRowProps
		extends Omit<HTMLInputAttributes, 'checked' | 'children' | 'disabled' | 'onclick' | 'role' | 'type'>,
			Pick<HTMLAnchorAttributes, 'download' | 'hreflang' | 'referrerpolicy' | 'rel' | 'target'> {
		/** What is being chosen. It is also the row's name. */
		label: Slot;
		/** A second line, under the label. */
		supporting?: Slot;
		/** A small line over the label. */
		overline?: Slot;
		/** What comes first: usually an `<Icon>`. */
		leading?: Slot;
		/** What comes last: the `Checkbox`, `RadioButton` or `Switch` that draws the row's state, or the value a choice has now. */
		trailing?: Slot;
		/** What kind of choice the row is. Left out, it isn't one itself, and opens one: see `onclick`. */
		role?: 'checkbox' | 'radio' | 'switch';
		/** Whether it is chosen. `bind:selected` keeps yours in step. */
		selected?: boolean;
		/** Hears each change the reader makes. From a radio, only ever `true`. */
		onSelectedChange?: (selected: boolean) => void;
		/** For a row with no `role`: opens whatever has the choice in it. With neither this nor `href`, the row is only words. */
		onclick?: MouseEventHandler<HTMLElement>;
		/** For a row with no `role`: where the choice is, which makes the row a link. */
		href?: string;
		/** The row and its control stay as they are. */
		disabled?: boolean;
		/** Where the row sits in a run of them, which gives it a ground and decides its corners. Left out, it has no ground. */
		position?: GroupPosition;
	}
</script>

<script lang="ts">
	import { hapticPress } from '@kontour-labs/haptics';
	import { onMount, tick, untrack } from 'svelte';
	import type { HTMLButtonAttributes } from 'svelte/elements';
	import { inGroup } from '../../foundation/group-context.ts';
	import SlotContent from '../../foundation/SlotContent.svelte';
	import { press } from '../../interaction/press.ts';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import { checkedEarly, onFormReset } from './native-input.ts';
	import { provideSelectionRow } from './selection-row.ts';

	const uid = $props.id();

	let {
		label,
		supporting,
		overline,
		leading,
		trailing,
		role,
		selected = $bindable(false),
		onSelectedChange,
		onclick,
		href,
		disabled = false,
		position,
		id: given,
		onchange,
		class: className,
		style,
		...rest
	}: SelectionRowProps = $props();

	const feedback = useFeedback();
	const grouped = inGroup();
	const id = $derived(given ?? uid);
	let input: HTMLInputElement | undefined = $state();
	let element: HTMLElement | undefined = $state();
	let mixed = $state(false);
	/** A switch and a radio have no such thing. */
	const half = $derived(mixed && role === 'checkbox');

	// Whether a row is a choice at all is settled when it is made.
	provideSelectionRow(
		untrack(() => role) && {
			get selected() {
				return selected;
			},
			get disabled() {
				return disabled;
			},
			get input() {
				return input;
			},
			get element() {
				return element;
			},
			get mixed() {
				return mixed;
			},
			set mixed(now) {
				mixed = now;
			},
		},
	);

	const initial = untrack(() => selected);
	const early = untrack(() => (role ? checkedEarly(given ?? uid) : undefined));
	const news = untrack(() => early !== undefined && early !== selected);
	if (early !== undefined) selected = early;
	let mounted = $state(false);
	onMount(() => {
		mounted = true;
		if (news && early !== undefined && (early || role !== 'radio')) onSelectedChange?.(early);
	});

	// Half ticked is only a property, which HTML has no way to write.
	$effect(() => {
		if (input) input.indeterminate = half;
	});

	async function change(now: boolean, asked = false) {
		if (now === selected && !(asked && half)) return;
		selected = now;
		onSelectedChange?.(now);
		// A caller may have turned it down, and the browser's own has changed already.
		await tick();
		if (!input) return;
		if (input.checked !== selected) input.checked = selected;
		// A press has taken this off, whatever came of it.
		input.indeterminate = half;
	}

	const shared = $derived({
		class: ['row', 'k-group-row', className],
		style,
		'data-position': position ?? (grouped ? 'grouped' : undefined),
		'data-lines': supporting || overline ? 'two' : 'one',
	});
</script>

<!--
@component
A row that is a choice, all of which can be pressed.

```svelte
<SelectionRow role="checkbox" label="Notify me about delays" bind:selected={notify} name="notify">
	{#snippet trailing()}<Checkbox />{/snippet}
</SelectionRow>
```

The row has the state, the `name` and the form's value. The `Checkbox`,
`RadioButton` or `Switch` in it only draws them. For one of several, `RadioGroup`
makes the rows. A `TriStateCheckbox` that is half ticked makes the row so too: a
screen reader hears it, and a press asks for `true`.

A choice that opens somewhere else has no `role`, and its value at the end:

```svelte
<SelectionRow label="Distances" trailing="Kilometres" onclick={openDistances} />
```
-->
{#snippet words()}
	{#if leading}<span class="leading"><SlotContent content={leading} /></span>{/if}
	<span class="words">
		{#if overline}<span class="overline k-type-label-small"><SlotContent content={overline} /></span>{/if}
		<span class="label k-type-body-medium"><SlotContent content={label} /></span>
		{#if supporting}<span class="supporting k-type-body-small"><SlotContent content={supporting} /></span>{/if}
	</span>
	{#if trailing}<span class="trailing k-type-body-medium"><SlotContent content={trailing} /></span>{/if}
{/snippet}

{#if role}
	<!-- By its id, for a label is otherwise the first input's in it, and a switch has one of its own on an iPhone. -->
	<label bind:this={element} {...shared} for={id} data-k-selection-row {@attach press}>
		<!-- After what is in it, which on the server has by then said whether it is half ticked. -->
		{@render words()}
		<input
			{...rest}
			bind:this={input}
			data-k-covers
			{id}
			type={role === 'radio' ? 'radio' : 'checkbox'}
			role={role === 'switch' ? 'switch' : undefined}
			defaultChecked={initial}
			checked={selected}
			aria-checked={half && !mounted ? 'mixed' : undefined}
			{disabled}
			onchange={(event) => {
				// Half ticked, a press asks for all of it, whichever way the caller counts it until then.
				const now = event.currentTarget.checked || half;
				// Dragged there, a switch has said so already.
				if (event.isTrusted) {
					if (role === 'radio') feedback.tap();
					else feedback.toggle(now);
				}
				void change(now, true);
				onchange?.(event);
			}}
			{@attach press}
			{@attach hapticPress}
			{@attach onFormReset(() => input && void change(input.checked))}
		/>
	</label>
{:else if href !== undefined}
	<a
		{...rest as unknown as HTMLAnchorAttributes}
		{...shared}
		id={given}
		href={disabled ? undefined : href}
		role={disabled ? 'link' : undefined}
		aria-disabled={disabled || undefined}
		onclick={disabled ? undefined : onclick}
		data-pressable
		{@attach press}
	>
		{@render words()}
	</a>
{:else if onclick}
	<button {...rest as unknown as HTMLButtonAttributes} {...shared} id={given} type="button" {disabled} {onclick} data-pressable {@attach press}>
		{@render words()}
	</button>
{:else}
	<div {...rest as object} {...shared} id={given} data-disabled={disabled ? '' : undefined}>
		{@render words()}
	</div>
{/if}

<style>
	.row {
		--_ink: var(--k-colour-content);
		--_muted: var(--k-colour-content-muted);
		--_radius: var(--k-shape-container);
		position: relative;
		isolation: isolate;
		display: flex;
		align-items: center;
		gap: var(--k-spacing-sm);
		box-sizing: border-box;
		width: 100%;
		margin: 0;
		padding: var(--k-spacing-sm);
		border: 0;
		border-radius: var(--_radius);
		corner-shape: var(--k-corner-shape);
		background: none;
		color: var(--_ink);
		font: inherit;
		text-align: start;
		text-decoration: none;
		-webkit-tap-highlight-color: transparent;
	}
	/* Too short for the smoothed corner, which runs out of side to ease along. `ListItem` has the same. */
	.row[data-lines='one'] {
		--_radius: var(--k-shape-container-round);
		corner-shape: round;
	}
	.row:is([data-k-selection-row], [data-pressable]) {
		cursor: pointer;
		touch-action: manipulation;
		user-select: none;
		-webkit-user-select: none;
	}

	/* In a run of them it looks as `ListItem` does. */
	.row[data-position] {
		--_edge: calc(var(--k-high-contrast) * 100%);
		gap: var(--k-spacing-md);
		min-height: max(var(--k-list-item-min-height), var(--k-sizing-min-touch-target));
		padding: var(--k-spacing-xs) var(--k-spacing-md);
		background-color: var(--k-colour-surface-sunken);
	}
	.row[data-position][data-lines='two'] {
		min-height: max(var(--k-list-item-two-line-min-height), var(--k-sizing-min-touch-target));
	}
	.row:is([data-disabled], :disabled, [aria-disabled='true'], :has(> input:disabled)) {
		--_ink: var(--k-colour-content-disabled);
		--_muted: var(--k-colour-content-disabled);
		cursor: default;
	}
	.row[data-position]:is([data-disabled], :disabled, [aria-disabled='true'], :has(> input:disabled)) {
		background-color: color-mix(in srgb, var(--k-colour-surface-sunken) 50%, transparent);
	}

	/* The wash, and the edge at high contrast, over the row and not round it. */
	.row::after {
		content: '';
		position: absolute;
		inset: 0;
		border-radius: inherit;
		corner-shape: inherit;
		pointer-events: none;
		transition: background-color var(--k-motion-tween-fast);
	}
	.row[data-position]::after {
		border: var(--k-sizing-border-width) solid color-mix(in srgb, var(--k-colour-outline) var(--_edge), transparent);
	}
	@media (hover: hover) {
		.row:is([data-k-selection-row], [data-pressable]):hover:not(:disabled, [aria-disabled='true'], :has(> input:disabled))::after {
			background-color: var(--k-colour-overlay-hover);
		}
	}
	.row:is([data-k-selection-row], [data-pressable]):is(:active, [data-k-pressed], :has(> input[data-k-pressed])):not(
			:disabled,
			[aria-disabled='true'],
			:has(> input:disabled)
		)::after {
		background-color: var(--k-colour-overlay-pressed);
	}
	.row:is(:focus-visible, :has(> input:focus-visible)) {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}

	/* The input is the whole row, for a finger and for a screen reader that is asked what is under one. It is under what is in the row, though it comes after. */
	input {
		position: absolute;
		z-index: -1;
		inset: 0;
		width: 100%;
		height: 100%;
		margin: 0;
		opacity: 0;
		cursor: inherit;
		touch-action: inherit;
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
		gap: 2px;
		min-width: 0;
	}
	.row[data-position] .words {
		gap: 0;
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
	.overline {
		-webkit-line-clamp: 1;
		line-clamp: 1;
	}
	.supporting,
	.overline {
		color: var(--_muted);
	}
	.trailing {
		display: flex;
		flex: none;
		align-items: center;
		max-width: 50%;
		color: var(--_muted);
	}

	/* A press on any of it is a press on the input underneath, but for a switch, which can be dragged. */
	label > :is(.leading, .words, .trailing) {
		position: relative;
		pointer-events: none;
	}
	label :global([data-k-switch]) {
		pointer-events: auto;
	}
</style>
