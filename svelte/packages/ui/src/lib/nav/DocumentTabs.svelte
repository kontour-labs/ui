<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { IconSource } from '../icons/icon-data.ts';
	import type { DocumentTabsColours } from './document-tabs.ts';

	export interface DocumentTabsProps<T> extends Omit<HTMLAttributes<HTMLDivElement>, 'children' | 'role'> {
		/** What is open, in order. The strip never changes it: it says what the reader asked for, and draws what you give it. */
		items: readonly T[];
		/** Which one an item is, whatever its place: a document's id. */
		key: (item: T) => string;
		/** What each is called, on its tab and to a screen reader. */
		itemLabel: (item: T) => string;
		/** What the strip is called: "Open documents". */
		'aria-label': string;
		/** The chosen one, if any is. Bind it, or give it and listen to `onValueChange`. */
		value?: T;
		/** A tab was chosen: pressed, picked up by a pointer, or with the keyboard. */
		onValueChange?: (item: T) => void;
		disabled?: boolean;
		/**
		 * A tab was put down somewhere else: take `payload` out of your list, and put
		 * it back in at `index`. Without it, tabs stay where they are.
		 */
		onDrop?: (drop: { payload: T; index: number }) => void;
		/** Closes a tab, by its ×, a middle click, or Delete. Without it, none can be closed. */
		onClose?: (item: T) => void;
		/** Opens another, by the "+" after the last tab. Without it there is no "+". */
		onAdd?: () => void;
		/** Whether a middle click closes a tab, as a browser's does. */
		closeOnMiddleClick?: boolean;
		/** What a screen reader calls a tab's ×, given what the tab is called. `theme.strings.closeTab` where it is left out. */
		closeLabel?: (tab: string) => string;
		/** What it calls the "+". `theme.strings.newTab` where it is left out. */
		addLabel?: string;
		closeIcon?: IconSource;
		addIcon?: IconSource;
		/** As narrow as a tab gets, in pixels. With more than fit at that, the strip scrolls. */
		minTabWidth?: number;
		/** As wide as a tab gets, in pixels. */
		maxTabWidth?: number;
		colours?: Partial<DocumentTabsColours>;
		/** The rows of a tab's menu, which opens on a mouse's other button, a finger held on the tab, or Shift+F10. */
		tabMenu?: Snippet<[item: T]>;
		/** The rows of the "+"'s menu, which opens the same ways. */
		addMenu?: Snippet;
		/** What comes before a tab's title: a document's `<Icon>`, or a spinner while it loads. */
		leading?: Snippet<[item: T]>;
		/** The `id` of the panel a tab shows, which has `role="tabpanel"`. */
		panelId?: (item: T) => string;
	}
</script>

<script lang="ts" generics="T">
	import { tick, untrack } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import type { TransitionConfig } from 'svelte/transition';
	import IconButton from '../components/action/IconButton.svelte';
	import Words from '../foundation/Words.svelte';
	import { clamp } from '../interaction/clamp.ts';
	import { press } from '../interaction/press.ts';
	import { holds } from '../interaction/pressable.ts';
	import { useFeedback } from '../interaction/use-feedback.ts';
	import type { Rect } from '../overlay/anchoring.ts';
	import { fadingEdges } from '../components/list/fading-edges.ts';
	import MenuOverlay from '../overlay/MenuOverlay.svelte';
	import { useTheme } from '../theme/context.svelte.ts';
	import { colourValue, styles } from '../theme/css.ts';
	import { ease, springAt, springLength } from '../theme/motion.ts';
	import { useMotion } from '../theme/theme-motion.ts';
	import { keepsPresses } from '../interaction/keeps-presses.ts';
	import { carryingAttribute, rovingTabs } from './roving-tabs.ts';
	import { StripDrag, stripTab } from './strip-drag.svelte.ts';
	import StripScrollbar from './StripScrollbar.svelte';

	let {
		items,
		key,
		itemLabel,
		'aria-label': label,
		value = $bindable(),
		onValueChange,
		disabled = false,
		onDrop,
		onClose,
		onAdd,
		closeOnMiddleClick = true,
		closeLabel,
		addLabel,
		closeIcon,
		addIcon,
		minTabWidth = 72,
		maxTabWidth = 240,
		colours,
		tabMenu,
		addMenu,
		leading,
		panelId,
		class: className,
		style,
		...rest
	}: DocumentTabsProps<T> = $props();

	const uid = $props.id();
	const theme = useTheme();
	const motion = useMotion();
	const feedback = useFeedback();

	/** What the "+" has of the strip, and the strip's own ends. The stylesheet has the same. */
	const [addRoom, ends] = [48, 16];

	let strip: HTMLElement;
	let scroller = $state<HTMLElement>();
	let room = $state(0);
	let rtl = $state(false);
	/** Whether it has been drawn at its own width. Firefox first lays it out by the window's, and the tabs would be seen to shrink. */
	let settled = $state(false);
	/** The width a tab is held at, while a mouse is closing one after another. */
	let frozen = $state<number>();
	let byMouse = false;
	/** What a screen reader hears of a tab being moved. */
	let said = $state('');
	let menuOpen = $state(false);
	/** Kept while the menu goes, so that it goes from where it was, saying what it said. */
	let menu = $state.raw<{ at: Rect; tab?: { key: string; item: T } }>();

	const chosenKey = $derived(value === undefined ? undefined : key(value));
	const chosen = $derived(items.find((item) => key(item) === chosenKey));
	const overflows = $derived(room > 0 && (room - (onAdd ? addRoom : 0) - ends) / Math.max(1, items.length) < minTabWidth);

	const drag = new StripDrag({
		moves: () => onDrop !== undefined,
		disabled: () => disabled,
		motion,
		scroller: () => scroller,
		onPickUp: (at) => {
			const item = itemAt(at);
			if (item !== undefined) choose(item);
		},
		onDrop: drop,
		onMenu: openMenu,
		hasMenu: () => tabMenu !== undefined,
		onMenuGone: () => (menuOpen = false),
		longPressed: () => feedback.perform('longPress'),
	});

	const itemAt = (at: string) => items.find((item) => key(item) === at);
	const tabAt = (at: string) => scroller?.querySelector<HTMLElement>(`[${stripTab}="${CSS.escape(at)}"]:not([inert])`) ?? undefined;
	const nameOf = (at: string) => {
		const item = itemAt(at);
		return item === undefined ? '' : itemLabel(item);
	};
	const place = (index: number) =>
		theme.strings.dragPosition(label, theme.strings.itemOfCount(theme.formats.quantity(index + 1), theme.formats.quantity(items.length)));

	function choose(item: T) {
		if (key(item) === chosenKey) return;
		value = item;
		onValueChange?.(item);
	}

	function close(item: T, pointed: boolean) {
		if (pointed && byMouse) frozen = tabAt(key(item))?.getBoundingClientRect().width;
		onClose?.(item);
	}

	async function closeByKey(item: T) {
		const index = items.indexOf(item);
		const next = items[index + 1] ?? items[index - 1];
		const [gone, to] = [key(item), next === undefined ? undefined : key(next)];
		close(item, false);
		await tick();
		// Or the app has kept it, to ask about unsaved work, and the focus stays with it.
		if (itemAt(gone) === undefined && to !== undefined) tabAt(to)?.querySelector('button')?.focus();
	}

	async function drop(at: string, index: number) {
		const item = itemAt(at);
		if (item === undefined) return;
		const focused = document.activeElement;
		onDrop?.({ payload: item, index });
		await tick();
		// An element that is moved in the page loses the focus.
		if (focused instanceof HTMLElement && scroller?.contains(focused) && document.activeElement !== focused) focused.focus({ preventScroll: true });
	}

	/** For a screen reader's own buttons, which have nothing to drag. */
	async function moveBy(by: number) {
		if (chosen === undefined || chosenKey === undefined) return;
		const [at, index] = [chosenKey, items.indexOf(chosen) + by];
		await drag.travel(() => drop(at, index));
		said = place(index);
	}

	function openMenu(at: string, point?: { x: number; y: number }) {
		const [item, tab] = [itemAt(at), tabAt(at)];
		if (item === undefined || !tab || !tabMenu || disabled) return;
		menu = { at: point ? pointRect(point) : tab.getBoundingClientRect(), tab: { key: at, item } };
		menuOpen = true;
	}
	function openAddMenu(from: HTMLElement, point?: { x: number; y: number }) {
		if (disabled || !addMenu) return;
		menu = { at: point ? pointRect(point) : from.getBoundingClientRect() };
		menuOpen = true;
	}
	const pointRect = ({ x, y }: { x: number; y: number }): Rect => ({ left: x, top: y, right: x, bottom: y });

	function keyed(event: KeyboardEvent, item: T) {
		if (disabled) return;
		if (drag.byKeyboard) return carryByKey(event);
		const arrow = event.key === 'ArrowLeft' || event.key === 'ArrowRight';
		if (arrow && event.altKey && !event.ctrlKey && !event.metaKey && drag.pickUpByKey(key(item))) {
			event.preventDefault();
			said = `${theme.strings.dragPickedUp(itemLabel(item))}. ${place(drag.index ?? 0)}`;
		} else if ((event.key === 'Delete' || event.key === 'Backspace') && onClose) {
			event.preventDefault();
			void closeByKey(item);
		}
	}

	function carryByKey(event: KeyboardEvent) {
		if (event.key === 'Tab') return drag.cancel();
		event.preventDefault();
		const [at, index] = [drag.key!, drag.index ?? 0];
		const forward = getComputedStyle(strip).direction === 'rtl' ? 'ArrowLeft' : 'ArrowRight';
		if (event.key === 'Escape') {
			said = theme.strings.dragCancelled(nameOf(at));
			drag.cancel();
		} else if (event.key === 'Enter' || event.key === ' ') {
			said = theme.strings.dragDropped(nameOf(at), label);
			// Firefox presses a button as Space comes up, whatever was made of its going down.
			if (event.key === ' ') window.addEventListener('keyup', (up) => up.preventDefault(), { capture: true, once: true });
			drag.putDown();
		} else {
			const to =
				event.key === 'Home' ? 0
				: event.key === 'End' ? items.length - 1
				: event.key === 'ArrowLeft' || event.key === 'ArrowRight' ? index + (event.key === forward ? 1 : -1)
				: undefined;
			if (to !== undefined && drag.moveTo(to)) said = place(drag.index ?? 0);
		}
	}

	/** Scrolls to a tab that isn't all to be seen. */
	function show(at: string | undefined, smoothly: boolean) {
		const tab = at === undefined ? undefined : tabAt(at);
		if (!scroller || !tab || drag.key !== undefined) return;
		const [box, own] = [scroller.getBoundingClientRect(), tab.getBoundingClientRect()];
		if (own.left >= box.left - 1 && own.right <= box.right + 1) return;
		const by = getComputedStyle(scroller).direction === 'rtl' ? own.right - box.right + ends / 2 : own.left - box.left - ends / 2;
		scroller.scrollBy({ left: by, behavior: smoothly && !motion.reduceMotion ? 'smooth' : 'instant' });
	}
	let shown = false;
	$effect(() => {
		void items.length;
		const at = chosenKey;
		untrack(() => show(at, shown));
		shown = true;
	});

	// A tab closed some other way takes its menu with it.
	$effect(() => {
		if (menuOpen && menu && (menu.tab ? !tabMenu || itemAt(menu.tab.key) === undefined : !addMenu)) menuOpen = false;
	});

	const measures: Attachment<HTMLElement> = (element) => {
		const read = () => {
			room = element.clientWidth;
			rtl = getComputedStyle(element).direction === 'rtl';
		};
		read();
		const sizes = new ResizeObserver(read);
		sizes.observe(element);
		let frame = requestAnimationFrame(() => (frame = requestAnimationFrame(() => (settled = true))));
		return () => {
			sizes.disconnect();
			cancelAnimationFrame(frame);
		};
	};

	/** Fades a title at its end, where it is cut. */
	const cuts: Attachment<HTMLElement> = (title) => {
		const read = () => title.toggleAttribute('data-cut', title.scrollWidth > title.clientWidth + 1);
		read();
		const sizes = new ResizeObserver(read);
		sizes.observe(title);
		sizes.observe(title.firstElementChild!);
		return () => sizes.disconnect();
	};

	/**
	 * A tab arriving or going: it is laid out at its whole width, and shows as much
	 * of itself as it has room for, so that its title isn't set again letter by letter.
	 */
	function sized(tab: HTMLElement, _options?: undefined, { direction }: { direction?: 'in' | 'out' | 'both' } = {}): TransitionConfig {
		if (motion.reduceMotion) return { duration: 0 };
		const leaving = direction === 'out';
		// As wide as it was when it went, though the rest of them are about to have more room each.
		if (leaving) tab.style.setProperty('--_tab', `${tab.getBoundingClientRect().width}px`);
		const by = motion.spring('default');
		const [duration, along] =
			'duration' in by ? [by.duration, (at: number) => ease(by.easing, at)] : [springLength(by) * 1000, (at: number) => springAt(by, at * springLength(by))];
		return {
			duration,
			css: (at) => {
				const open = clamp(leaving ? 1 - along(1 - at) : along(at));
				return `overflow: hidden; width: calc(var(--_tab) * ${open});${leaving ? ` opacity: ${open};` : ''}`;
			},
		};
	}

	const addHolds: Attachment<HTMLElement> = (element) => {
		if (!addMenu) return;
		return holds(
			element,
			(at) => {
				if (at && !disabled) feedback.perform('longPress');
				openAddMenu(element, at);
			},
			true,
		);
	};
</script>

<!--
@component
Documents open side by side, each a tab that can be closed and moved: a
browser's, or an editor's.

```svelte
<script>
	let documents = $state([{ id: 'timetable', title: 'Timetable' }, { id: 'fares', title: 'Fares' }]);
	let open = $state(documents[0]);
</script>

<DocumentTabs
	aria-label="Open documents"
	items={documents}
	key={(it) => it.id}
	itemLabel={(it) => it.title}
	bind:value={open}
	onDrop={({ payload, index }) => (documents = documents.filter((it) => it !== payload).toSpliced(index, 0, payload))}
	onClose={(it) => (documents = documents.filter((other) => other !== it))}
	panelId={() => 'page'}
/>
<div id="page" role="tabpanel" aria-label={open.title} tabindex="0">…</div>
```

The list is yours. The strip only ever asks, so an app can say no to a close,
to ask about unsaved work, by leaving the document where it is.

Tabs share the width there is, and past the narrowest they get, the strip
scrolls. For views of one thing, which the reader doesn't open and close, use a
`TabBar`.
-->
<!-- svelte-ignore a11y_no_static_element_interactions -->
<div
	bind:this={strip}
	class={['strip', className]}
	style={styles(
		{
			'--_container': colourValue(colours?.container),
			'--_selected-container': colourValue(colours?.selectedContainer),
			'--_content': colourValue(colours?.content),
			'--_selected-content': colourValue(colours?.selectedContent),
			'--_separator': colourValue(colours?.separator),
		},
		style,
	)}
	data-disabled={disabled ? '' : undefined}
	data-adds={onAdd ? '' : undefined}
	data-settled={settled ? '' : undefined}
	onpointerdowncapture={(event) => (byMouse = event.pointerType === 'mouse')}
	onpointerleave={() => (frozen = undefined)}
	{@attach measures}
	{@attach keepsPresses}
>
	<div class="tabs">
		<div class="scroller" bind:this={scroller} {@attach overflows && fadingEdges({ orientation: 'horizontal' })}>
			<div
				{...rest}
				class="row"
				role="tablist"
				aria-label={label}
				style:--_count={Math.max(1, items.length)}
				style:--_least="{minTabWidth}px"
				style:--_most="{maxTabWidth}px"
				style:--_frozen={frozen === undefined ? undefined : `${frozen}px`}
				{...{ [carryingAttribute]: drag.byKeyboard ? '' : undefined }}
				{@attach rovingTabs}
				{@attach drag.row}
			>
				{#each items as item (key(item))}
					{const own = $derived(key(item))}
					{const name = $derived(itemLabel(item))}
					{const selected = $derived(own === chosenKey)}
					{const carried = $derived(own === drag.key)}
					<div
						class="tab"
						role="presentation"
						{...{ [stripTab]: own }}
						data-selected={selected ? '' : undefined}
						data-carried={carried ? '' : undefined}
						in:sized
						out:sized
						onintroend={() => own === chosenKey && show(own, true)}
						onmousedown={(event) => {
							// Or a middle press starts the browser scrolling by itself.
							if (event.button === 1 && closeOnMiddleClick && onClose) event.preventDefault();
						}}
						onauxclick={(event) => {
							if (event.button !== 1 || !closeOnMiddleClick || !onClose || disabled) return;
							event.preventDefault();
							close(item, true);
						}}
						oncontextmenu={(event) => {
							if (!tabMenu || disabled || event.defaultPrevented) return;
							event.preventDefault();
							openMenu(own, { x: event.clientX, y: event.clientY });
						}}
					>
						{#if selected || carried}
							<span class="ground" aria-hidden="true">
								{#if selected}<span class="foot"></span><span class="foot" data-right></span>{/if}
							</span>
						{/if}
						<div class="face">
							<button
								type="button"
								role="tab"
								id="{uid}-{own}"
								class="choose k-press k-type-label-large"
								aria-selected={selected}
								aria-controls={panelId?.(item)}
								aria-keyshortcuts={[onClose && 'Delete', onDrop && 'Alt+ArrowLeft Alt+ArrowRight', tabMenu && 'Shift+F10'].filter(Boolean).join(' ') || undefined}
								{disabled}
								onclick={() => choose(item)}
								onkeydown={(event) => keyed(event, item)}
								onblur={() => carried && drag.byKeyboard && !document.hidden && drag.key === own && void tick().then(() => drag.byKeyboard && !scroller?.contains(document.activeElement) && drag.cancel())}
								{@attach press}
							>
								{#if leading}<span class="leading" aria-hidden="true">{@render leading(item)}</span>{/if}
								<span class="title" {@attach cuts}><span><Words>{name}</Words></span></span>
							</button>
							{#if onClose}
								<!-- For a pointer. A list of tabs may hold nothing else, so the keyboard has Delete, and a screen reader a button after the tabs. -->
								<!-- svelte-ignore a11y_no_static_element_interactions -->
								<span class="close" aria-hidden="true" data-k-strip-close onmousedown={(event) => event.preventDefault()}>
									<IconButton
										icon={closeIcon ?? theme.icons.close}
										aria-label={(closeLabel ?? theme.strings.closeTab)(name)}
										size="xSmall"
										tabindex={-1}
										{disabled}
										onclick={() => close(item, true)}
									/>
								</span>
							{/if}
						</div>
					</div>
				{/each}
			</div>
		</div>
		{#if overflows}<StripScrollbar {scroller} edge="top" {disabled} />{/if}
	</div>
	{#if onAdd}
		<!-- svelte-ignore a11y_no_static_element_interactions -->
		<span
			class="add"
			{@attach addHolds}
			oncontextmenu={(event) => {
				if (!addMenu || disabled || event.defaultPrevented) return;
				event.preventDefault();
				openAddMenu(event.currentTarget, { x: event.clientX, y: event.clientY });
			}}
		>
			<IconButton icon={addIcon ?? theme.icons.plus} aria-label={addLabel ?? theme.strings.newTab} size="small" {disabled} onclick={() => onAdd()} />
		</span>
	{/if}

	{#if !disabled && chosen !== undefined && (onClose || onDrop || tabMenu)}
		{const index = $derived(items.indexOf(chosen))}
		<!-- What the keys and the pointer do to the chosen tab, for a screen reader that has neither. Not a stop for the Tab key. -->
		<span class="said">
			{#if onClose}<button type="button" tabindex="-1" onclick={() => closeByKey(chosen)}>{(closeLabel ?? theme.strings.closeTab)(itemLabel(chosen))}</button>{/if}
			{#if onDrop && index > 0}<button type="button" tabindex="-1" onclick={() => moveBy(-1)}>{rtl ? theme.strings.moveRight : theme.strings.moveLeft}</button>{/if}
			{#if onDrop && index < items.length - 1}<button type="button" tabindex="-1" onclick={() => moveBy(1)}>{rtl ? theme.strings.moveLeft : theme.strings.moveRight}</button>{/if}
			{#if tabMenu}<button type="button" tabindex="-1" aria-haspopup="menu" onclick={() => openMenu(chosenKey!)}>{theme.strings.moreOptions}</button>{/if}
		</span>
	{/if}
	<span class="said" role="status">{said}</span>
</div>

{#if tabMenu || addMenu}
	<MenuOverlay visible={menuOpen} anchor={() => menu?.at} ondismiss={() => (menuOpen = false)} aria-label={theme.strings.moreOptions}>
		{#if menu?.tab}{@render tabMenu?.(menu.tab.item)}{:else}{@render addMenu?.()}{/if}
	</MenuOverlay>
{/if}

<style>
	.strip {
		--_height: 48px;
		--_foot: var(--k-spacing-xs);
		--_gap: var(--k-spacing-xs);
		--_add: 0px;
		position: relative;
		isolation: isolate;
		display: flex;
		align-items: center;
		box-sizing: border-box;
		width: 100%;
		container-type: inline-size;
		background-color: var(--_container, var(--k-colour-surface-sunken));
	}
	.strip[data-adds] {
		--_add: var(--_height);
	}
	/* The strip's edge. The chosen tab's ground covers its foot, and the tab's own edge goes on from there, open to its page. */
	.strip::before {
		content: '';
		position: absolute;
		inset: 0;
		border: calc(var(--k-high-contrast) * var(--k-sizing-border-width)) solid var(--k-colour-outline);
		pointer-events: none;
	}

	.tabs {
		position: relative;
		flex: 0 1 auto;
		min-width: 0;
	}
	.scroller {
		position: relative;
		overflow: auto hidden;
		overscroll-behavior-x: contain;
		scrollbar-width: none;
	}
	.row {
		/* An equal share each of what the "+" and the strip's ends leave, between the least and the most. */
		--_tab: var(--_frozen, clamp(var(--_least), (100cqw - var(--_add) - 2 * var(--_foot)) / var(--_count), var(--_most)));
		display: flex;
		align-items: flex-end;
		box-sizing: border-box;
		width: max-content;
		min-height: var(--_height);
		padding-inline: var(--_foot);
	}

	.tab {
		position: relative;
		flex: none;
		width: var(--_tab);
		transition: width var(--k-motion-spring-default);
	}
	.strip:not([data-settled]) :is(.tab, .face) {
		transition: none;
	}
	.tab[data-selected] {
		z-index: 1;
	}
	.tab[data-carried] {
		z-index: 2;
	}

	/* The chosen tab's ground, with a foot at each side that curves out into the page it stands on. */
	.ground {
		position: absolute;
		inset: var(--_gap) 0 0;
		border: calc(var(--k-high-contrast) * var(--k-sizing-border-width)) solid var(--k-colour-outline);
		border-bottom: 0;
		border-radius: var(--k-shape-extra-small) var(--k-shape-extra-small) 0 0;
		corner-shape: var(--k-corner-shape);
		background-color: var(--_selected-container, var(--k-colour-surface));
		pointer-events: none;
	}
	/*
	 * The library's own corner turned inside out: a mask, so that it is the same in
	 * every browser. It is a fifth of itself wider than its curve, and goes that far
	 * under the tab, or a tab at half a pixel would have a seam down it. No
	 * wider than the tab's own corner, so a square theme's tab stands square.
	 */
	.foot {
		--_reach: min(var(--_foot), var(--k-shape-extra-small));
		position: absolute;
		bottom: 0;
		left: calc(var(--_reach) * -1 - var(--k-high-contrast) * var(--k-sizing-border-width));
		width: calc(var(--_reach) * 10 / 8);
		height: var(--_reach);
	}
	.foot[data-right] {
		right: calc(var(--_reach) * -1 - var(--k-high-contrast) * var(--k-sizing-border-width));
		left: auto;
		scale: -1 1;
	}
	.foot::before,
	.foot::after {
		content: '';
		position: absolute;
		inset: 0;
		background-color: var(--_selected-container, var(--k-colour-surface));
		mask: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 10 8' preserveAspectRatio='none'%3E%3Cpath d='M8 0C8 2.8 8 4.2 7.455 5.27A5 5 0 0 1 5.27 7.455C4.2 8 2.8 8 0 8H10V0Z'/%3E%3C/svg%3E")
			0 0 / 100% 100% no-repeat;
	}
	/* Its edge, at high contrast: the line down the tab's side, going on round into the strip's foot. As wide as a border is there. */
	.foot::after {
		background-color: var(--k-colour-outline);
		mask-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 10 8' preserveAspectRatio='none'%3E%3Cpath d='M9 -1C9 1.8 9 3.2 8.455 4.27A5 5 0 0 1 6.27 6.455C5.2 7 3.8 7 0 7' fill='none' stroke='black' stroke-width='2'/%3E%3C/svg%3E");
		opacity: var(--k-high-contrast);
	}

	/* The hairline from the tab before, which neither of two that are chosen or pointed at has. */
	.tab:not([data-selected], [data-carried]) + .tab:not([data-selected], [data-carried])::before {
		content: '';
		position: absolute;
		inset-block: calc(var(--_gap) + (100% - var(--_gap)) / 4) calc((100% - var(--_gap)) / 4);
		inset-inline-start: calc(var(--k-sizing-border-width) / -2);
		width: var(--k-sizing-border-width);
		background-color: var(--_separator, var(--k-colour-outline-subtle));
	}

	.face {
		position: relative;
		container-type: inline-size;
		display: flex;
		align-items: center;
		box-sizing: border-box;
		width: var(--_tab);
		min-height: var(--_height);
		padding-block-start: var(--_gap);
		padding-inline-end: var(--k-spacing-xxs);
		transition: width var(--k-motion-spring-default);
	}

	.choose {
		/* The tab rises into the page as it is chosen, and one that also flinched would be two answers to one press. */
		position: static;
		display: flex;
		flex: 1;
		align-items: center;
		gap: var(--k-spacing-xs);
		box-sizing: border-box;
		min-width: 0;
		min-height: calc(var(--_height) - var(--_gap));
		margin: 0;
		padding-block: 0;
		padding-inline: calc(var(--_foot) + var(--k-spacing-xxs)) 0;
		border: 0;
		outline: none;
		background: none;
		color: var(--_content, var(--k-colour-content-muted));
		text-align: start;
		user-select: none;
		-webkit-user-select: none;
		touch-action: pan-x pan-y;
	}
	/* Any scale, 1 as well, would have what is laid over the whole tab measured from the button in it. */
	.choose:is(:active, :global([data-k-pressed])) {
		scale: none;
	}
	[aria-selected='true'].choose {
		color: var(--_selected-content, var(--k-colour-content));
	}
	.choose:disabled {
		color: var(--k-colour-content-disabled);
	}
	/* Pressed anywhere on the strip above it as well, and drawn on the tab alone. */
	.choose::before {
		content: '';
		position: absolute;
		inset: 0;
	}
	.choose::after {
		inset: var(--_gap) 0 0;
		border-radius: var(--k-shape-extra-small) var(--k-shape-extra-small) 0 0;
		corner-shape: var(--k-corner-shape);
	}
	.choose:focus-visible::after {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}

	.leading {
		--k-icon-size: var(--k-sizing-icon-small);
		display: grid;
		flex: none;
		place-items: center;
		width: var(--k-sizing-icon-small);
		height: var(--k-sizing-icon-small);
	}
	.title {
		flex: 1;
		overflow: hidden;
		min-width: 0;
		white-space: nowrap;
	}
	.title:global([data-cut]) {
		mask-image: linear-gradient(calc(-90deg * var(--k-direction, 1)), rgb(0 0 0 / var(--k-high-contrast)), black min(12px, 100% / 3));
	}

	/* As tall as the tab and no taller, whatever room a finger is kept. */
	.close {
		position: relative;
		display: none;
		flex: none;
		place-items: center;
		height: calc(var(--_height) - var(--_gap));
		margin-inline-start: var(--k-spacing-xs);
	}
	.tab[data-selected] .close {
		display: grid;
	}
	@container (min-width: 112px) {
		.close {
			display: grid;
		}
	}

	@media (hover: hover) {
		.tab:hover .close {
			display: grid;
		}
		.tab:hover::before,
		.tab:hover + .tab::before {
			visibility: hidden;
		}
	}

	.add {
		display: grid;
		flex: none;
		place-items: center;
		box-sizing: border-box;
		width: var(--_height);
		height: var(--_height);
		padding-block-start: var(--_gap);
	}

	.said {
		position: absolute;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}
</style>
