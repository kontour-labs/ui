<!--
The field and its list, which a Select, a MultiSelect and a Combobox share. Each
says what the field shows and what the rows are.
-->
<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLButtonAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { Rect } from '../../overlay/anchoring.ts';
	import type { NativeOption } from './select.ts';
	import type { SelectState } from './select-state.svelte.ts';
	import type { TextFieldColours, TextFieldMetrics, TextFieldVariant } from './text-field.ts';

	export interface SelectFrameProps extends Omit<HTMLButtonAttributes, 'children' | 'value' | 'type' | 'disabled' | 'name'> {
		uid: string;
		state: SelectState;
		/** What is chosen, in words. */
		valueLabel: string | undefined;
		/** The same, drawn. */
		valueContent: Snippet | undefined;
		/** Nothing, for a field that always has something chosen. */
		placeholder: string;
		disabled: boolean;
		label: string | undefined;
		supporting: string | undefined;
		errorMessage: string | undefined;
		leadingIcon: IconSource | undefined;
		chevron: IconSource | undefined;
		variant: TextFieldVariant;
		colours: Partial<TextFieldColours> | undefined;
		metrics: Partial<TextFieldMetrics> | undefined;
		name: string | undefined;
		required: boolean;
		/** Whether several can be chosen. */
		multiple?: boolean;
		/** The options, for the browser's own select, which a form is sent. */
		native: readonly NativeOption[];
		/** Hears a choice made in that, by where each is in the list: before the page's JavaScript arrived, or by the browser filling in a form. */
		onnative: (chosen: number[]) => void;
		/** A form was reset. */
		onreset: () => void;
		/** What a combobox is searched for. Left out, the field isn't typed in. */
		query?: string;
		onquery?: (query: string) => void;
		rows?: Snippet;
		/** What it opens instead of a list of rows: a wheel. It is given its id, and where the field is. */
		panel?: Snippet<[id: string, field: () => Rect | undefined]>;
		/** Says that nothing matches what was typed. */
		nothing?: string;
		/** What is under the value, within the outline. */
		inside?: Snippet;
	}
</script>

<script lang="ts">
	import { flushSync, onMount, tick, untrack } from 'svelte';
	import Icon from '../../foundation/Icon.svelte';
	import { byKeyboard, focusAgain, hearInput } from '../../input/input-kind.ts';
	import MenuOverlay from '../../overlay/MenuOverlay.svelte';
	import { boundsOf } from '../../overlay/written-in.ts';
	import { animated } from '../../theme/animated.svelte.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import { onFormReset } from '../selection/native-input.ts';
	import FieldScaffold from './FieldScaffold.svelte';
	import { chosenOf } from './select.ts';

	let {
		uid,
		state: held,
		valueLabel,
		valueContent,
		placeholder,
		disabled,
		label,
		supporting,
		errorMessage,
		leadingIcon,
		chevron,
		variant,
		colours,
		metrics,
		name,
		required,
		multiple = false,
		native,
		onnative,
		onreset,
		query,
		onquery,
		rows,
		panel,
		nothing,
		inside,
		id,
		class: className,
		style,
		onclick,
		onkeydown,
		'aria-describedby': describedBy,
		...rest
	}: SelectFrameProps = $props();

	const theme = useTheme();
	const motion = useMotion();
	const searches = $derived(query !== undefined);
	const expanded = $derived(held.expanded && !disabled);
	const list = $derived(`${uid}-list`);
	$effect(hearInput);

	/** Until then the control is the browser's own select, which works without any of this. */
	let ready = $state(false);
	onMount(() => {
		ready = true;
	});

	let select: HTMLSelectElement;
	let trigger = $state<HTMLButtonElement>();
	let editor = $state<HTMLInputElement>();
	let overlay = $state<MenuOverlay>();
	/** How tall the field is while it is closed, which it stays with only a line of typing in it. */
	let resting = $state(0);

	const turn = animated(
		() => (expanded && !panel ? 180 : 0),
		// Past the half turn and back, as every chevron that turns does.
		() => (motion.reduceMotion ? null : motion.spring('bouncy')),
		0.05,
	);

	// The browser's select has what the field shows, whatever has been done to it.
	const hold = () => {
		for (const option of select.options) {
			const chosen = option.dataset['at'] === undefined ? !native.some((each) => each.chosen) : native[Number(option.dataset['at'])]?.chosen === true;
			if (option.selected !== chosen) option.selected = chosen;
		}
	};
	$effect(hold);
	const settle = () => void tick().then(() => select?.isConnected && hold());

	const outline = () => {
		const frame = (trigger ?? editor)?.closest<HTMLElement>('.frame');
		return frame ? boundsOf(frame) : undefined;
	};

	// Closing takes the box that is typed in away, with the focus in it.
	$effect.pre(() => {
		if (held.expanded || !searches) return;
		untrack(() => {
			onquery?.('');
			const { activeElement } = document;
			if (!activeElement || (activeElement !== editor && !document.getElementById(list)?.contains(activeElement))) return;
			void tick().then(() => {
				const now = document.activeElement;
				if (!now || now === document.body || document.getElementById(list)?.contains(now)) focusAgain(trigger);
			});
		});
	});

	function press(event: MouseEvent & { currentTarget: EventTarget & HTMLButtonElement }) {
		onclick?.(event);
		if (event.defaultPrevented) return;
		if (held.expanded) return held.collapse();
		resting = event.currentTarget.offsetHeight;
		held.expand();
		// Now, while it is still the reader's press: a phone brings its keyboard up for nothing else.
		if (searches) flushSync();
	}
	function keydown(event: KeyboardEvent & { currentTarget: EventTarget & HTMLButtonElement }) {
		onkeydown?.(event);
		if (event.defaultPrevented || event.ctrlKey || event.metaKey || expanded) return;
		if (event.key !== 'ArrowDown' && event.key !== 'ArrowUp') return;
		event.preventDefault();
		event.currentTarget.click();
	}
	function edited(event: KeyboardEvent) {
		if (event.isComposing) return;
		if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
			event.preventDefault();
			overlay?.enter();
		} else if (event.key === 'Enter') {
			// Or it would send the form with the choice half made.
			event.preventDefault();
		} else if (event.key === 'Tab') {
			// On from the field, as if it had never opened.
			held.collapse();
			flushSync();
			trigger?.focus({ preventScroll: true });
		}
	}

	const described = $derived([describedBy, (errorMessage ?? supporting) && `${uid}-message`].filter(Boolean).join(' ') || undefined);
	const said = $derived({
		'aria-invalid': errorMessage ? true : undefined,
		'aria-required': required || undefined,
		'aria-describedby': described,
	});
</script>

<FieldScaffold
	control={id ?? uid}
	messageId="{uid}-message"
	{label}
	{supporting}
	{errorMessage}
	{disabled}
	lit={expanded}
	{leadingIcon}
	{trailing}
	{inside}
	{variant}
	{colours}
	{metrics}
	class={className}
	{style}
	{@attach onFormReset(() => {
		onreset();
		settle();
	})}
>
	<select
		bind:this={select}
		id={ready ? undefined : id}
		aria-label={rest['aria-label']}
		aria-describedby={ready ? undefined : described}
		aria-hidden={ready ? true : undefined}
		tabindex={ready ? -1 : undefined}
		class={['native', 'k-type-body-medium', { 'k-field-picker': !ready, shown: !ready }]}
		{name}
		{required}
		{disabled}
		{multiple}
		size={multiple ? 1 : undefined}
		onchange={(event) => {
			onnative(chosenOf(event.currentTarget));
			settle();
		}}
		onfocus={() => {
			// The browser goes to it when a form is sent without it. A moment later than that, or
			// Firefox isn't yet waiting for the focus to leave, and what it says about the field
			// stays over the list, and takes the next click.
			if (ready) setTimeout(() => document.activeElement === select && (trigger ?? editor)?.focus());
		}}
	>
		{#if !multiple && placeholder}<option value="" selected={!native.some((each) => each.chosen)}>{valueLabel !== undefined && !native.some((each) => each.chosen) ? valueLabel : placeholder}</option>{/if}
		{#each native as each, index (index)}
			<option value={each.value} data-at={index} disabled={each.disabled} selected={each.chosen}>{each.label}</option>
		{/each}
	</select>
	{#if ready && searches && expanded}
		<input
			{...rest as object}
			{...said}
			bind:this={editor}
			{id}
			type="text"
			role="combobox"
			class="typed k-field-input k-type-body-medium"
			style:min-height="{resting}px"
			value={query}
			placeholder={valueLabel ?? placeholder}
			autocomplete="off"
			autocapitalize="none"
			spellcheck={false}
			aria-expanded="true"
			aria-controls={list}
			aria-autocomplete="list"
			oninput={(event) => onquery?.(event.currentTarget.value)}
			onkeydown={edited}
			{@attach (element) => element.focus({ preventScroll: true })}
		/>
	{:else if ready}
		<button
			{...rest}
			{...said}
			bind:this={trigger}
			{id}
			type="button"
			role="combobox"
			class="trigger k-field-picker k-type-body-medium"
			{disabled}
			aria-haspopup={panel ? 'dialog' : 'listbox'}
			aria-expanded={expanded}
			aria-controls={expanded ? list : undefined}
			onclick={press}
			onkeydown={keydown}
		>
			{#if valueLabel !== undefined && valueContent}
				<span class="said">{valueLabel}</span>
				<span class="drawn" aria-hidden="true">{@render valueContent()}</span>
			{:else}
				<span class={['words', { empty: valueLabel === undefined }]}>{valueLabel ?? placeholder}</span>
			{/if}
		</button>
	{/if}
	<!-- The focus stays in the field, so nothing else tells a screen reader that the rows have gone. -->
	{#if searches}<span class="said" role="status">{expanded ? nothing : ''}</span>{/if}
</FieldScaffold>

{#snippet trailing()}
	{#if searches && expanded}
		<button
			type="button"
			class="turn closes"
			tabindex="-1"
			aria-label={theme.strings.closeMenu}
			style:rotate="{turn.value}deg"
			onclick={() => {
				held.collapse();
				flushSync();
				focusAgain(trigger);
			}}><Icon icon={chevron ?? theme.icons.chevronDown} /></button
		>
	{:else}
		<span class="turn" style:rotate="{turn.value}deg"><Icon icon={chevron ?? theme.icons.chevronDown} /></span>
	{/if}
{/snippet}

{#if panel}
	{@render panel(list, outline)}
{:else if rows}
	<MenuOverlay
		bind:this={overlay}
		id={list}
		aria-label={label ?? rest['aria-label'] ?? placeholder}
		aria-multiselectable={multiple || undefined}
		visible={expanded && ready}
		anchor={outline}
		ondismiss={() => held.collapse()}
		matchAnchorWidth
		options
		anchorTakesPresses={searches}
		focus={searches ? 'leave' : undefined}
		typeInto={searches
			? (typed) => {
					editor?.focus({ preventScroll: true });
					onquery?.((query ?? '') + typed);
				}
			: undefined}
		opener={searches ? () => trigger : undefined}
		children={rows}
	/>
{/if}

<style>
	/*
	 * The browser's own, which is what a form sends and what `required` is asked
	 * of. It is the control until this has loaded, and under it from then on.
	 */
	.native {
		position: absolute;
		inset: 0;
		box-sizing: border-box;
		width: 100%;
		height: 100%;
		margin: 0;
		border: 0;
		opacity: 0;
		pointer-events: none;
	}
	.native.shown {
		position: static;
		z-index: 1;
		flex: 1;
		align-self: stretch;
		min-width: 0;
		height: auto;
		/* Over the chevron, which is not a control yet. */
		margin-inline-end: calc((var(--k-sizing-icon-medium) + var(--_gap)) * -1);
		padding: 0;
		padding-inline-end: calc(var(--k-sizing-icon-medium) + var(--_gap));
		outline: 0;
		background: none;
		color: inherit;
		appearance: none;
		opacity: 1;
		pointer-events: auto;
		cursor: pointer;
	}
	.native[multiple].shown {
		height: var(--_min-height);
		overflow-y: auto;
	}
	.native:disabled {
		opacity: 1;
		cursor: default;
	}
	.native:not(.shown) {
		opacity: 0;
	}

	.trigger {
		flex: 1;
		align-self: stretch;
		display: flex;
		align-items: center;
		min-width: 0;
		margin: 0;
		padding: var(--_vertical-padding) 0;
		border: 0;
		border-radius: inherit;
		corner-shape: inherit;
		outline: 0;
		background: none;
		color: inherit;
		text-align: start;
		cursor: pointer;
		-webkit-tap-highlight-color: transparent;
	}
	/* The whole field is the button. */
	.trigger::after {
		content: '';
		position: absolute;
		inset: 0;
		border-radius: inherit;
		corner-shape: inherit;
		transition: background-color var(--k-motion-tween-fast);
	}
	.trigger:disabled {
		cursor: default;
	}
	@media (hover: hover) {
		.trigger:enabled:hover::after {
			background-color: var(--k-colour-overlay-hover);
		}
	}
	.trigger:enabled:active::after {
		background-color: var(--k-colour-overlay-pressed);
	}

	.typed {
		box-sizing: border-box;
	}
	.words {
		flex: 1;
		min-width: 0;
		overflow: hidden;
		padding-block: 4px;
		margin-block: -4px;
		text-overflow: ellipsis;
		white-space: nowrap;
		text-box: var(--k-text-box, trim-both text);
	}
	.empty {
		color: var(--_hint);
	}
	.drawn {
		flex: 1;
		display: flex;
		align-items: center;
		gap: var(--_gap);
		min-width: 0;
		overflow: hidden;
		white-space: nowrap;
	}
	.said {
		position: absolute;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}

	.turn {
		display: flex;
		flex: none;
		color: var(--_icon-now);
	}
	.closes {
		position: relative;
		margin: 0;
		padding: 0;
		border: 0;
		border-radius: var(--k-shape-capsule);
		background: none;
		cursor: pointer;
	}
	.closes::after {
		content: '';
		position: absolute;
		inset: calc((var(--k-sizing-icon-medium) - max(28px, var(--k-sizing-min-touch-target))) / 2);
	}
	.closes:focus-visible {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
	}
</style>
