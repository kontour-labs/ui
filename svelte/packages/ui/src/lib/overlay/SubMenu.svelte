<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLButtonAttributes } from 'svelte/elements';
	import type { Slot } from '../foundation/slot.ts';
	import type { IconSource } from '../icons/icon-data.ts';

	export interface SubMenuProps extends Omit<HTMLButtonAttributes, 'children' | 'disabled' | 'type' | 'value' | 'name'> {
		/** What its rows have in common: "Sort by". */
		label: Slot;
		/** What comes before the label: an `<Icon>`. */
		leading?: Slot;
		/** A glyph before the label, for one that needs no more than that. */
		leadingIcon?: IconSource;
		/** It stays in the menu, and doesn't open. */
		disabled?: boolean;
		/** The rows of its own menu. */
		children: Snippet;
	}
</script>

<script lang="ts">
	import { onDestroy } from 'svelte';
	import Icon from '../foundation/Icon.svelte';
	import { byKeyboard, byTouch, focusAgain, hearInput } from '../input/input-kind.ts';
	import { useTheme } from '../theme/context.svelte.ts';
	import { enclosingMenu } from './menu-levels.svelte.ts';
	import MenuItem from './MenuItem.svelte';
	import MenuOverlay from './MenuOverlay.svelte';
	import { enclosingShown } from './overlay-host-state.svelte.ts';
	import { boundsOf } from './written-in.ts';

	let { label, leading, leadingIcon, disabled = false, children, onclick, onkeydown, ...rest }: SubMenuProps = $props();

	const theme = useTheme();
	const id = $props.id();
	const menu = enclosingMenu();
	const enclosing = enclosingShown();

	/** How long after the pointer has left both the row and the panel it closes: enough to cross from one to the other. */
	const closeDelay = 220;

	let row = $state.raw<HTMLElement>();
	let overlay = $state.raw<MenuOverlay>();
	let open = $state(false);
	/** Only what a pointer resting on the row opened does its leaving close. */
	let byHover = false;
	let enters = $state(false);
	let closing: ReturnType<typeof setTimeout> | undefined;
	onDestroy(() => clearTimeout(closing));
	$effect(hearInput);

	const visible = $derived(open && !disabled && !enclosing?.()?.going);
	const inPlace = $derived(menu?.levels.open.some((each) => each.options.row === row) ?? false);

	const over = (event: PointerEvent) => {
		if (event.pointerType !== 'mouse' || disabled) return;
		clearTimeout(closing);
		if (open) return;
		[open, byHover, enters] = [true, true, false];
	};
	const away = (event: PointerEvent) => {
		if (event.pointerType !== 'mouse' || !byHover) return;
		clearTimeout(closing);
		closing = setTimeout(() => (open = byHover = false), closeDelay);
	};
	/** Escape, or the arrow back: the row has the focus again, so that the keyboard is still in the menu. */
	const back = () => {
		open = false;
		focusAgain(row);
	};
	/** A row in it was pressed, which is the end of every menu it is in. */
	const dismissAll = () => {
		open = false;
		menu?.dismiss();
	};

	function openInPlace(): boolean {
		const root = menu?.levels.root;
		// A finger's menu stays one while a level is open, whatever is pressed next.
		if (!menu || !root || !row || !(byTouch() || menu.levels.top)) return false;
		const inset = parseFloat(getComputedStyle(row.parentElement!).paddingTop) || 0;
		const panel = root.parentElement;
		menu.levels.push({
			row,
			top: row.getBoundingClientRect().top - root.getBoundingClientRect().top - inset,
			height: row.offsetHeight + inset * 2,
			room: parseFloat(panel?.style.maxHeight ?? '') || Infinity,
			get label() {
				return label;
			},
			get leading() {
				return leading ?? (leadingIcon ? glyph : undefined);
			},
			get children() {
				return children;
			},
		});
		return true;
	}
	function show() {
		if (openInPlace()) return;
		clearTimeout(closing);
		[byHover, enters] = [false, byKeyboard()];
		// Resting on the row had opened it, and now a key goes into it.
		if (open && enters) overlay?.enter();
		open = true;
	}

	function keydown(event: KeyboardEvent & { currentTarget: EventTarget & HTMLButtonElement }) {
		onkeydown?.(event);
		if (event.defaultPrevented || event.ctrlKey || event.metaKey || event.altKey) return;
		const forward = getComputedStyle(event.currentTarget).direction === 'rtl' ? 'ArrowLeft' : 'ArrowRight';
		if (event.key !== forward || disabled) return;
		event.preventDefault();
		show();
	}
	function press(event: MouseEvent & { currentTarget: EventTarget & HTMLButtonElement }) {
		onclick?.(event);
		if (event.defaultPrevented) return;
		if (open && !byHover) open = false;
		else show();
	}
</script>

<!--
@component
A row that opens a menu of its own. With a mouse or the keyboard that is beside
the row. For a finger it opens in place, over the row, which stays at the top of
it as the way back.

```svelte
<SubMenu label="Sort by">
	<MenuItem label="Departure" selected={sort === 'departure'} onclick={() => (sort = 'departure')} />
	<MenuItem label="Duration" selected={sort === 'duration'} onclick={() => (sort = 'duration')} />
</SubMenu>
```

Two levels is a category and three is a filing system: by then a longer menu
with a `MenuSectionHeader` or two is easier to look through.
-->
{#snippet glyph()}{#if leadingIcon}<Icon icon={leadingIcon} />{/if}{/snippet}
{#snippet chevron()}<span class="chevron"><Icon icon={theme.icons.chevronRight} /></span>{/snippet}

<MenuItem
	{...rest}
	{label}
	leading={leading ?? (leadingIcon ? glyph : undefined)}
	trailing={chevron}
	{disabled}
	closeOnClick={false}
	aria-haspopup="menu"
	aria-expanded={visible || inPlace}
	aria-controls={visible ? `${id}-menu` : undefined}
	onclick={press as never}
	onkeydown={keydown}
	onpointerenter={over}
	onpointerleave={away}
	{@attach (element: HTMLElement) => {
		row = element;
	}}
/>
<MenuOverlay
	bind:this={overlay}
	id="{id}-menu"
	aria-label={typeof label === 'string' ? label : undefined}
	{visible}
	anchor={() => boundsOf(row)}
	side="end"
	scrim="none"
	focus={enters ? 'enter' : 'leave'}
	ondismiss={back}
	ondismissall={dismissAll}
	onback={back}
	opener={menu?.opener}
	onpointerenter={over}
	onpointerleave={away}
	{children}
/>

<style>
	/* On along the row, whichever way the row runs. */
	.chevron {
		display: flex;
		transform: scaleX(var(--k-direction, 1));
	}
</style>
