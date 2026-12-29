<script lang="ts" module>
	import type { HTMLAnchorAttributes, HTMLButtonAttributes, MouseEventHandler } from 'svelte/elements';
	import type { Slot } from '../foundation/slot.ts';
	import type { IconSource } from '../icons/icon-data.ts';

	export interface MenuItemProps
		extends Omit<HTMLButtonAttributes, 'children' | 'disabled' | 'onclick' | 'type' | 'value' | 'name'>,
			Pick<HTMLAnchorAttributes, 'download' | 'hreflang' | 'referrerpolicy' | 'rel' | 'target'> {
		/** What it does. It is the row's name too, and what typing finds it by. */
		label: Slot;
		/** What comes before the label: an `<Icon>`, or anything as small. */
		leading?: Slot;
		/** What comes after it, in the muted colour. */
		trailing?: Slot;
		/** A glyph before the label, for a row that needs no more than one. */
		leadingIcon?: IconSource;
		/** A glyph after the label. `trailing` is used instead where there is one. */
		trailingIcon?: IconSource;
		/** The key that does the same, "⌘S", drawn as one. It is a hint: listening for the key is the page's to do. */
		shortcut?: string;
		/** What a press does, once the menu has closed. */
		onclick?: MouseEventHandler<HTMLElement>;
		/** Where a press goes, which makes the row a link. */
		href?: string;
		/** It stays in the menu, and can't be chosen. */
		disabled?: boolean;
		/** Whether it is ticked, in a menu that shows which of a set is on. Leave it out of a row that never is. */
		selected?: boolean;
		/** Whether several of the set can be on at once. The room for a tick is then always kept. */
		multiple?: boolean;
		/** Drawn in the danger colour, for what can't be undone. */
		destructive?: boolean;
		/** Whether the menu closes as it is pressed. Not for one that is likely to be pressed again: a set of filters. */
		closeOnClick?: boolean;
	}
</script>

<script lang="ts">
	import { provideNamedByContent } from '../a11y/named-by-content.ts';
	import Kbd from '../components/display/Kbd.svelte';
	import Icon from '../foundation/Icon.svelte';
	import SlotContent from '../foundation/SlotContent.svelte';
	import { press } from '../interaction/press.ts';
	import { menuStop } from './menu-keys.ts';
	import { enclosingMenu } from './menu-levels.svelte.ts';

	let {
		label,
		leading,
		trailing,
		leadingIcon,
		trailingIcon,
		shortcut,
		onclick,
		href,
		disabled = false,
		selected,
		multiple = false,
		destructive = false,
		closeOnClick = true,
		role,
		class: className,
		...rest
	}: MenuItemProps = $props();

	const menu = enclosingMenu();
	provideNamedByContent(() => true);

	/** What a row is, which depends on what it is in. */
	const said = $derived.by(() => {
		if (menu?.options) return { role: 'option', 'aria-selected': selected === true } as const;
		if (!menu) return selected === undefined ? {} : ({ 'aria-pressed': selected } as const);
		if (multiple) return { role: 'menuitemcheckbox', 'aria-checked': selected === true } as const;
		if (selected !== undefined) return { role: 'menuitemradio', 'aria-checked': selected } as const;
		return { role: 'menuitem' } as const;
	});

	const pressed: MouseEventHandler<HTMLElement> = (event) => {
		// First, so that what it does can put the focus, or the page, somewhere else.
		if (closeOnClick) menu?.dismiss();
		onclick?.(event);
	};
	/** The key drawn at the end of the row is only a picture of one. Svelte's types don't know the attribute yet. */
	const hint = $derived(shortcut === undefined ? {} : { 'aria-description': shortcut });
	const look = $derived({
		...menuStop,
		class: ['item', 'k-press', className],
		'data-destructive': destructive ? '' : undefined,
		'data-off': disabled ? '' : undefined,
	});
</script>

<!--
@component
A row of a menu: one thing to do, or one of a set to choose. Pressed, it closes
the menu and then does what it is for.

```svelte
<DropdownMenu bind:visible={open}>
	<MenuItem label="Share" leadingIcon={IconShare} shortcut="⌘S" onclick={share} />
	<MenuItem label="Remove favourite" destructive onclick={remove} />
</DropdownMenu>
```
-->
{#snippet content()}
	{#if leading}
		<span class="leading"><SlotContent content={leading} /></span>
	{:else if leadingIcon}
		<span class="leading"><Icon icon={leadingIcon} /></span>
	{/if}
	<span class="label k-type-body-medium" data-k-menu-label><SlotContent content={label} /></span>
	{#if trailing || trailingIcon || shortcut}
		<span class="trailing k-type-label-small">
			{#if trailing}<SlotContent content={trailing} />{:else if trailingIcon}<Icon icon={trailingIcon} />{/if}
			{#if shortcut}<Kbd colour={disabled ? 'contentDisabled' : 'contentMuted'}>{shortcut}</Kbd>{/if}
		</span>
	{/if}
	{#if multiple || selected}
		<svg class="mark" viewBox="0 0 16 16" aria-hidden="true" data-on={selected ? '' : undefined}><path pathLength="1" d="M1.344 8.512L6.208 13.12L14.656 3.392" /></svg>
	{/if}
{/snippet}

{#if href !== undefined}
	<a
		{...hint}
		{...rest as HTMLAnchorAttributes}
		{...said as HTMLAnchorAttributes}
		{...look}
		role={role ?? said.role ?? (disabled ? 'link' : undefined)}
		href={disabled ? undefined : href}
		aria-disabled={disabled || undefined}
		onclick={disabled ? undefined : pressed}
		{@attach press}
	>
		{@render content()}
	</a>
{:else}
	<button {...hint} {...rest} {...said} {...look} role={role ?? said.role} type="button" {disabled} onclick={pressed} {@attach press}>
		{@render content()}
	</button>
{/if}

<style>
	:where(.item) {
		/* A row is wide, and a wide thing that shrinks reads as the whole menu moving. */
		--_press-scale: 1;
		--_ink: var(--k-colour-content);
		--_muted: var(--k-colour-content-muted);
		--_tick: var(--k-colour-accent-solid);
		display: flex;
		align-items: center;
		gap: var(--k-spacing-sm);
		box-sizing: border-box;
		width: 100%;
		min-height: var(--k-sizing-min-touch-target);
		margin: 0;
		padding: var(--k-spacing-xs) var(--k-spacing-sm);
		border: 0;
		/* The panel's corner, less the panel's padding, so that the two run parallel. */
		border-radius: max(0px, calc(var(--k-shape-container) - var(--k-spacing-xxs) * var(--k-corner-scale)));
		corner-shape: var(--k-corner-shape);
		background: none;
		color: var(--_ink);
		font: inherit;
		text-align: start;
		text-decoration: none;
	}
	:where(.item[data-destructive]) {
		--_ink: var(--k-colour-danger-solid);
	}
	:where(.item[data-off]) {
		--_ink: var(--k-colour-content-disabled);
		--_muted: var(--k-colour-content-disabled);
		--_tick: var(--k-colour-content-disabled);
	}
	.item.k-press:is(:active, :global([data-k-pressed])) {
		scale: none;
	}
	/* Inside the row: the list cuts off anything drawn round it. */
	.item.k-press:focus-visible {
		outline: none;
	}
	.item.k-press:focus-visible:not(:global([data-k-press-focus]))::after {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: calc(var(--k-sizing-focus-ring-width) * -1);
	}

	.leading,
	.trailing {
		display: flex;
		flex: none;
		align-items: center;
	}
	.leading {
		--k-icon-size: var(--k-sizing-icon-medium);
	}
	.trailing {
		--k-icon-size: var(--k-sizing-icon-small);
		color: var(--_muted);
		white-space: nowrap;
	}
	.label {
		flex: 1;
		min-width: 0;
		overflow: hidden;
		text-overflow: ellipsis;
		white-space: nowrap;
		text-box: var(--k-text-box, trim-both text);
	}
	/* With very large type a line of a menu is a dozen letters, so there is a second. */
	:global([data-large]) .label {
		display: -webkit-box;
		-webkit-box-orient: vertical;
		-webkit-line-clamp: 2;
		line-clamp: 2;
		white-space: normal;
	}

	.mark {
		flex: none;
		width: var(--k-sizing-icon-small);
		height: var(--k-sizing-icon-small);
		overflow: visible;
		fill: none;
		stroke: var(--_tick);
		stroke-width: var(--k-sizing-border-width-strong);
		stroke-linecap: round;
		stroke-linejoin: round;
	}
	/* Written from where a pen would start it. No dash is still a dot, with round ends. */
	.mark path {
		stroke-dasharray: 0 2;
		opacity: 0;
		transition:
			stroke-dasharray var(--k-motion-tween-default),
			opacity var(--k-motion-tween-default);
	}
	.mark[data-on] path {
		stroke-dasharray: 1 2;
		opacity: 1;
		transition: stroke-dasharray var(--k-motion-tween-default);
	}
</style>
