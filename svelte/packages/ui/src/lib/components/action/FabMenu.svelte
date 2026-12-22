<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLButtonAttributes } from 'svelte/elements';
	import type { IconSource } from '../../icons/icon-data.ts';
	import type { BorderStroke, Colour, Shape } from '../../theme/css.ts';
	import type { ScrimStyle } from '../../overlay/overlay-entry.ts';
	import type { FabMenuLayout } from './fab-menu.ts';
	import type { FabSize } from './fab.ts';

	export interface FabMenuProps extends Omit<HTMLButtonAttributes, 'children' | 'disabled'> {
		/** A `FabMenuItem` for each action, the likeliest first: it is nearest the button. */
		children: Snippet;
		/** Whether it is open. Bind it, or hear of it from `onExpandedChange`. An item closes it when pressed. */
		expanded?: boolean;
		onExpandedChange?: (expanded: boolean) => void;
		/** Turned by 45° as the menu opens, which makes a cross of a plus. */
		icon: IconSource;
		/** What it does: "Add". There are no words on it to fall back on, so it has to be said. */
		'aria-label': string;
		disabled?: boolean;
		size?: FabSize;
		/** One size down, or the button they came out of is lost among them. */
		itemSize?: FabSize;
		layout?: FabMenuLayout;
		/** Whether each item's label is drawn beside it. It names the item for a screen reader either way. */
		showLabels?: boolean;
		/** Drawn in place of `icon` while it is open, for one that a turn makes nothing of. */
		expandedIcon?: IconSource;
		/** What the button is called while the menu is open. The theme's word for "Close" where it is left out. */
		expandedLabel?: string;
		shape?: Shape;
		containerColour?: Colour;
		contentColour?: Colour;
		itemContainerColour?: Colour;
		itemContentColour?: Colour;
		/**
		 * The hairline that keeps a light item off a light page. `null` for a menu
		 * that is only ever over a map or a photograph, where its shadow does.
		 */
		itemBorder?: BorderStroke | null;
		scrim?: ScrimStyle;
	}
</script>

<script lang="ts">
	import { onDestroy, tick, untrack } from 'svelte';
	import Icon from '../../foundation/Icon.svelte';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { styles } from '../../theme/css.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import { fabMenuGeometry, labelGap, landingStrength, landingTime, provideFabMenu, screenMargin, stagger } from './fab-menu.ts';
	import FloatingActionButton from './FloatingActionButton.svelte';

	const theme = useTheme();
	const motion = useMotion();
	const feedback = useFeedback();

	let {
		children,
		expanded = $bindable(false),
		onExpandedChange,
		icon,
		'aria-label': label,
		disabled = false,
		size = 'medium',
		itemSize = 'small',
		layout = 'vertical',
		showLabels = layout !== 'fan',
		expandedIcon,
		expandedLabel = theme.strings.close,
		shape = 'pill',
		containerColour = 'primary',
		contentColour = 'onPrimary',
		itemContainerColour = 'surfaceRaised',
		itemContentColour = 'content',
		itemBorder = { colour: 'outlineSubtle' },
		scrim = 'transparent',
		onclick,
		...rest
	}: FabMenuProps = $props();

	let anchor: HTMLElement | undefined;
	let layer: HTMLDialogElement;
	/** In the order they are in, and not known until they have been drawn. */
	let items = $state.raw<HTMLElement[]>();
	let room = $state.raw({ x: 0, y: 0, width: 0, height: 0, anchorWidth: 0, anchorHeight: 0, corner: 0, footprint: 0 });

	// A menu whose actions are all filtered out is an ordinary thing to have, and
	// its button mustn't promise more behind it. Until it is known, there are some.
	const empty = $derived(items?.length === 0);
	const open = $derived(expanded && !empty);

	const closeIcon = $derived(expandedIcon ?? (theme.reduceMotion ? theme.icons.close : undefined));
	const turns = $derived(expandedIcon === undefined && !theme.reduceMotion);

	const geometry = $derived(
		fabMenuGeometry({
			layout,
			count: items?.length ?? 0,
			centre: room,
			width: room.width,
			height: room.height,
			anchorRadius: Math.max(room.anchorWidth, room.anchorHeight) / 2,
			footprint: room.footprint,
		}),
	);

	const set = (to: boolean) => {
		if (expanded === to) return;
		expanded = to;
		onExpandedChange?.(to);
	};
	const dismiss = () => set(false);

	provideFabMenu({
		get size() {
			return itemSize;
		},
		get shape() {
			return shape;
		},
		get containerColour() {
			return itemContainerColour;
		},
		get contentColour() {
			return itemContentColour;
		},
		get border() {
			return itemBorder;
		},
		get showLabels() {
			return showLabels;
		},
		get layout() {
			return layout;
		},
		place(item) {
			const index = item ? (items?.indexOf(item) ?? -1) : -1;
			const { labelOnLeft, points } = geometry;
			const side = labelOnLeft ? room.x : room.width - room.x;
			return {
				index: Math.max(0, index),
				last: Math.max(0, points.length - 1),
				point: points[index] ?? { x: 0, y: 0 },
				labelOnLeft,
				labelRoom: layout === 'horizontal' ? room.width - 2 * screenMargin : side - room.footprint / 2 - labelGap - screenMargin,
				centre: room,
				width: room.width,
			};
		},
		dismiss,
	});

	const found = (container: HTMLElement) => {
		const read = () => (items = [...container.children] as HTMLElement[]);
		read();
		const watching = new MutationObserver(read);
		watching.observe(container, { childList: true });
		return () => watching.disconnect();
	};

	const held = (element: HTMLElement) => {
		anchor = element;
	};

	function measure() {
		if (!anchor || !layer) return;
		const [at, over] = [anchor.getBoundingClientRect(), layer.getBoundingClientRect()];
		const [anchorWidth, anchorHeight] = [anchor.offsetWidth, anchor.offsetHeight];
		room = {
			// The middle, which stays where it is while the button shrinks under a press.
			x: at.left + at.width / 2 - over.left,
			y: at.top + at.height / 2 - over.top,
			width: over.width,
			height: over.height,
			anchorWidth,
			anchorHeight,
			corner: Math.min(parseFloat(getComputedStyle(anchor).borderTopLeftRadius) || 0, anchorWidth / 2, anchorHeight / 2),
			footprint: items?.[0]?.offsetHeight ?? 0,
		};
	}

	/**
	 * Everything but the button's own shape. The items come out from behind it, and
	 * they are over the page while it is in it, so nothing but a hole can say so.
	 */
	const hole = $derived.by(() => {
		const { x, y, width, height, anchorWidth: w, anchorHeight: h, corner: r } = room;
		const arc = (dx: number, dy: number) => `a${r} ${r} 0 0 1 ${dx} ${dy}`;
		return (
			`path(evenodd, "M0 0H${width}V${height}H0Z` +
			`M${x - w / 2 + r} ${y - h / 2}h${w - 2 * r}${arc(r, r)}v${h - 2 * r}${arc(-r, r)}h${2 * r - w}${arc(-r, -r)}v${2 * r - h}${arc(r, -r)}Z")`
		);
	});

	/** Which opening or closing is the latest, so that one overtaken by another stops. */
	let turn = 0;
	let landings: ReturnType<typeof setTimeout>[] = [];
	const quiet = () => {
		for (const landing of landings) clearTimeout(landing);
		landings = [];
	};

	async function unfold(modal: boolean) {
		const mine = ++turn;
		if (layer.matches(':popover-open')) layer.hidePopover();
		layer.inert = false;
		layer.dataset.shown = '';
		// Safari doesn't focus a button that is clicked, and it is where the focus goes back to.
		anchor?.focus({ preventScroll: true });
		if (modal) layer.showModal();
		else layer.showPopover();
		// A dialog does this for itself, but not in Safari for one that was inert until just now.
		if (!layer.contains(document.activeElement)) layer.querySelector<HTMLElement>(':any-link, button:enabled')?.focus({ preventScroll: true });
		measure();
		await tick();
		if (mine !== turn) return;
		// Where they set off from has to have been drawn, or there is nothing to move from.
		void layer.offsetWidth;
		layer.dataset.out = '';
		const [first, count] = [landingTime(motion.spring('default')), items?.length ?? 0];
		// Under reduced motion they arrive together, and that is one tick.
		landings = Array.from({ length: motion.reduceMotion ? 1 : count }, (_, index) =>
			setTimeout(() => feedback.perform('gestureEnd', landingStrength(index)), index * stagger + first),
		);
	}

	async function foldAway() {
		const mine = ++turn;
		quiet();
		if (layer.dataset.shown === undefined) return;
		// The page is the reader's again from here and not from when the last item is
		// home. What is left is only a picture of them, still over everything.
		const inside = layer.contains(document.activeElement);
		if (layer.open) {
			layer.close();
			layer.showPopover();
		}
		layer.inert = true;
		if (inside) anchor?.focus({ preventScroll: true });
		delete layer.dataset.out;
		const moving = layer.getAnimations({ subtree: true }).filter((each) => each instanceof CSSTransition);
		await Promise.allSettled(moving.map((each) => each.finished));
		if (mine !== turn) return;
		if (layer.matches(':popover-open')) layer.hidePopover();
		delete layer.dataset.shown;
	}

	$effect(() => {
		if (!open) {
			untrack(foldAway);
			return;
		}
		untrack(() => unfold(scrim !== 'none'));
		window.addEventListener('resize', measure);
		window.addEventListener('scroll', measure, { capture: true, passive: true });
		return () => {
			window.removeEventListener('resize', measure);
			window.removeEventListener('scroll', measure, { capture: true });
		};
	});

	onDestroy(() => {
		turn++;
		quiet();
	});
</script>

<!--
@component
A `FloatingActionButton` that opens into several.

```svelte
<FabMenu bind:expanded={open} icon={IconPlus} aria-label="Add">
	<FabMenuItem icon={IconStar} label="Save stop" onclick={save} />
	<FabMenuItem icon={IconBell} label="Set alert" onclick={alert} />
</FabMenu>
```

It opens towards where there is room, whichever corner it is in. Two to five
actions: more is a list, which belongs in a sheet.
-->
<FloatingActionButton
	{...rest}
	{@attach held}
	aria-label={open ? expandedLabel : label}
	aria-haspopup="dialog"
	aria-expanded={open}
	disabled={disabled || empty}
	{size}
	{shape}
	{containerColour}
	{contentColour}
	onclick={(event) => {
		onclick?.(event);
		set(!expanded);
	}}
>
	<Icon
		icon={open && closeIcon ? closeIcon : icon}
		style={styles({
			rotate: turns && open && '45deg',
			transition: turns && `rotate var(--k-motion-tween-${open ? 'fast' : 'exit'})`,
		})}
	/>
</FloatingActionButton>

<!--
	The browser's own top layer, so that nothing the button is in can clip the
	items, with a dialog's focus, Escape and stillness behind it. The library's
	overlay stack is phase 3's, and this should join it then.
-->
<dialog
	bind:this={layer}
	class="layer"
	popover="manual"
	aria-label={label}
	data-scrim={scrim}
	oncancel={(event) => {
		event.preventDefault();
		dismiss();
	}}
	onclose={() => open && !layer.open && !layer.matches(':popover-open') && dismiss()}
	onkeydown={(event) => {
		if (event.key !== 'Escape' || scrim !== 'none') return;
		event.stopPropagation();
		dismiss();
	}}
>
	<div class="items" style:--_x0="{room.x}px" style:--_y0="{room.y}px" style:clip-path={room.width ? hole : undefined} {@attach found}>
		{@render children()}
	</div>
	{#if scrim !== 'none'}
		<!-- Escape is the keyboard's, and this is for a pointer, and a screen reader that has no Escape. -->
		<button class="scrim" type="button" tabindex="-1" aria-label={theme.strings.dismiss} onclick={dismiss}></button>
	{/if}
</dialog>

<style>
	.layer {
		position: fixed;
		inset: 0;
		display: none;
		box-sizing: border-box;
		width: 100%;
		max-width: none;
		height: 100%;
		max-height: none;
		margin: 0;
		padding: 0;
		overflow: hidden;
		border: 0;
		background: none;
		color: inherit;
		pointer-events: none;
	}
	/* Whatever the browser has it as, or going from a dialog to a popover would cut the movement short. */
	.layer:global([data-shown]) {
		display: block;
	}
	.layer::backdrop {
		display: none;
	}

	.items {
		--k-target-room: 1;
		position: absolute;
		inset: 0;
		z-index: 1;
	}

	.scrim {
		position: absolute;
		inset: 0;
		margin: 0;
		padding: 0;
		border: 0;
		opacity: 0;
		background: none;
		-webkit-tap-highlight-color: transparent;
		transition: opacity var(--k-motion-tween-exit);
	}
	.layer:global([data-out]) .scrim {
		opacity: 1;
		pointer-events: auto;
		transition: opacity var(--k-motion-tween-fast);
	}
	[data-scrim='dimmed'] .scrim {
		background: var(--k-colour-scrim);
	}
</style>
