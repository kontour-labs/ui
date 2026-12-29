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
		/** Called as it opens and closes. */
		onExpandedChange?: (expanded: boolean) => void;
		/** Turned by 45° as the menu opens, which makes a cross of a plus. */
		icon: IconSource;
		/** What it does: "Add". There are no words on it to fall back on, so it has to be said. */
		'aria-label': string;
		/** It can't be pressed, and doesn't open. */
		disabled?: boolean;
		/** How large the button is: 40, 56 or 72 pixels. */
		size?: FabSize;
		/** One size down, or the button they came out of is lost among them. */
		itemSize?: FabSize;
		/** How the items are arranged round the button. */
		layout?: FabMenuLayout;
		/** Whether each item's label is drawn beside it. It names the item for a screen reader either way. */
		showLabels?: boolean;
		/** Drawn in place of `icon` while it is open, for one that a turn makes nothing of. */
		expandedIcon?: IconSource;
		/** What the button is called while the menu is open. The theme's word for "Close" where it is left out. */
		expandedLabel?: string;
		/** The corners of the button and its items. */
		shape?: Shape;
		/** The button's ground. */
		containerColour?: Colour;
		/** The colour of the button's glyph. */
		contentColour?: Colour;
		/** The items' ground. */
		itemContainerColour?: Colour;
		/** The colour of the items' glyphs. */
		itemContentColour?: Colour;
		/**
		 * The hairline that keeps a light item off a light page. `null` for a menu
		 * that is only ever over a map or a photograph, where its shadow does.
		 */
		itemBorder?: BorderStroke | null;
		/** What is behind the open menu. Nothing seen, but a press outside closes it, where it is left out. */
		scrim?: ScrimStyle;
	}
</script>

<script lang="ts">
	import { onDestroy, tick, untrack } from 'svelte';
	import Icon from '../../foundation/Icon.svelte';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import Overlay from '../../overlay/Overlay.svelte';
	import { innerHost, useOverlayHost } from '../../overlay/overlay-host-state.svelte.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { styles } from '../../theme/css.ts';
	import { SpringValue } from '../../theme/spring-value.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import { fabMenuGeometry, labelGap, landingStrength, landingTime, provideFabMenu, screenMargin, stagger } from './fab-menu.ts';
	import FloatingActionButton from './FloatingActionButton.svelte';

	const theme = useTheme();
	const motion = useMotion();
	const feedback = useFeedback();
	const inner = innerHost(useOverlayHost());
	const key = {};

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
	let layer = $state.raw<HTMLElement>();
	/** Whether it is there at all, which it is until the last item is home. */
	let shown = $state(false);
	/** Whether the items are out, or on their way. */
	let out = $state(false);
	/** On its way in, when what is left is only a picture. */
	let folding = $state(false);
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

	/** How far the whole menu is out, for the scrim. */
	let openness = $state(0);
	const opening = new SpringValue(0, { onframe: () => (openness = opening.value) });

	async function unfold() {
		const mine = ++turn;
		inner.takeBack(key);
		folding = false;
		shown = true;
		void opening.animateTo(1, motion.tween('fast'));
		// Drawn, and then moved into the stack, which lets go of the focus and of any movement.
		await tick();
		await tick();
		if (mine !== turn || !layer) return;
		if (!layer.contains(document.activeElement)) layer.querySelector<HTMLElement>(':any-link, button:enabled')?.focus({ preventScroll: true });
		measure();
		await tick();
		if (mine !== turn) return;
		// Where they set off from has to have been drawn, or there is nothing to move from.
		void layer.offsetWidth;
		out = true;
		const [first, count] = [landingTime(motion.spring('default')), items?.length ?? 0];
		// Under reduced motion they arrive together, and that is one tick.
		landings = Array.from({ length: motion.reduceMotion ? 1 : count }, (_, index) =>
			setTimeout(() => feedback.perform('gestureEnd', landingStrength(index)), index * stagger + first),
		);
	}

	async function foldAway() {
		const mine = ++turn;
		quiet();
		if (!shown) return;
		// The page is the reader's again from here and not from when the last item is
		// home. What is left is only a picture of them, still over everything.
		inner.letGo(key);
		folding = true;
		out = false;
		const gone = opening.animateTo(0, motion.tween('exit'));
		await tick();
		const moving = layer?.getAnimations({ subtree: true }).filter((each) => each instanceof CSSTransition) ?? [];
		await Promise.allSettled([gone, ...moving.map((each) => each.finished)]);
		if (mine === turn) shown = false;
	}

	$effect(() => {
		if (!open) {
			untrack(foldAway);
			return;
		}
		untrack(unfold);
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
		opening.stop();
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

{#if !shown}
	<!-- How many there are has to be known before it is opened. -->
	<div hidden {@attach found}>{@render children()}</div>
{/if}
<Overlay
	{key}
	visible={shown}
	layer="menu"
	{scrim}
	trapFocus={scrim !== 'none'}
	dismissLabel={theme.strings.dismiss}
	managesOwnExit
	visibility={() => openness}
	onDismiss={dismiss}
>
	<div bind:this={layer} class="layer" role="dialog" aria-label={label} data-out={out ? '' : undefined} inert={folding}>
		<div class="items" style:--_x0="{room.x}px" style:--_y0="{room.y}px" style:clip-path={room.width ? hole : undefined} {@attach found}>
			{@render children()}
		</div>
	</div>
</Overlay>

<style>
	.items {
		--k-target-room: 1;
	}
	.layer,
	.items {
		position: absolute;
		inset: 0;
	}
</style>
