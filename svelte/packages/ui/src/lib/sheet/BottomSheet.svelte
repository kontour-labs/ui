<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { OverlayAlignment } from '../overlay/anchoring.ts';
	import type { Colour, Shape } from '../theme/css.ts';
	import { HEADER_ROOM, headerCut } from './header-room.svelte.ts';
	import type { SheetDetent } from './sheet-detent.ts';
	import type { SheetState } from './sheet-state.svelte.ts';

	/** `floating` stands off the edges, with every corner round. `edge` is flush with the bottom and the sides. */
	export type SheetPresentation = 'edge' | 'floating';

	/** Where a floating sheet turns into one that is flush with the edges, on its way up. */
	export interface SheetEdgeMorph {
		/** Where it starts. The place it rests below `until`, where this is left out. */
		from?: SheetDetent;
		/** Where it is done. Its highest. */
		until?: SheetDetent;
		/** How near the top it has to come, in pixels, for one with a single size. 64. */
		nearTop?: number;
	}

	export interface SheetLook {
		/** Whether it floats clear of the window's edges or is flush with them. */
		presentation?: SheetPresentation;
		/** `null` for one that floats all the way up. */
		edgeMorph?: SheetEdgeMorph | null;
		/** Where it is along the bottom of a window wider than it. */
		alignment?: OverlayAlignment;
		/** Its corners. Where it is left out, they follow how it is presented. */
		shape?: Shape;
		/** Its shape once it is flush with the edges. */
		expandedShape?: Shape;
		/** Its ground. */
		containerColour?: Colour;
		/** The colour of its words. The one that reads best on its ground, where it is left out. */
		contentColour?: Colour;
		/** Whether the reader may send it away. One that may not gives a little and comes back. */
		dismissible?: boolean;
		/** What a screen reader calls it. */
		paneTitle?: string;
		/** Whether it can be dragged at all. One that can't has no handle. */
		draggable?: boolean;
		/** Whether what scrolls fades out under its pinned parts. */
		fadeUnder?: boolean;
		/** The handle. `null` for none. */
		dragHandle?: Snippet | null;
		/** Whether the handle is drawn over what is in it, a photograph, and takes no room. Leave `var(--k-sheet-reach)` clear. */
		dragHandleFloats?: boolean;
	}

	export interface BottomSheetProps extends Omit<HTMLAttributes<HTMLElement>, 'children' | 'draggable'>, SheetLook {
		/**
		 * What is in it. A list in it takes `var(--k-sheet-bottom)` as the padding at
		 * its foot, and `var(--k-sheet-top)` at its head, to scroll out from behind
		 * the pinned parts and the home indicator.
		 */
		children: Snippet;
		/** Where it stops, and where it is now. */
		state: SheetState;
		/** Whether drawing a list up, or scrolling it with a wheel or a trackpad, moves the sheet before it scrolls. False scrolls it where it is, over a map. */
		scrollExpands?: boolean;
		/** What rides on its top edge: a map's recentre button. Give each a `FloatingControl` to say where it goes at full height. */
		floatingControls?: Snippet;
		/** Which end of the sheet they gather at. */
		floatingControlsAlignment?: OverlayAlignment;
	}
</script>

<script lang="ts">
	import { hapticSurface } from '@kontour-labs/haptics';
	import { scrollbar } from '../components/list/scrollbar.ts';
	import { onDestroy, untrack } from 'svelte';
	import { SvelteSet } from 'svelte/reactivity';
	import type { Attachment } from 'svelte/attachments';
	import { contentColour as contentColourOn } from '../foundation/surface-colours.ts';
	import { byKeyboard } from '../input/input-kind.ts';
	import { DetentTicker } from '../interaction/detents.ts';
	import { insetsWithin, type Insets } from '../overlay/anchoring.ts';
	import { onWindowRoom, safeArea, windowEdges, windowInsets } from '../overlay/window-room.ts';
	import { enclosingTheme, useTheme } from '../theme/context.svelte.ts';
	import { colourValue, cornerValue, radiusValue, styles } from '../theme/css.ts';
	import { componentDefaults } from '../theme/generated/tokens.ts';
	import { useMotion } from '../theme/theme-motion.ts';
	import { controlsGap, ControlsRoom, provideControlsRoom } from './controls-room.svelte.ts';
	import DragHandle from './DragHandle.svelte';
	import { isHidden } from './sheet-detent.ts';
	import { sheetDrag } from './sheet-drag.ts';
	import { floatingHeight, floatingLift, floatingMargin, sheetTop, topShift, type SheetPlace } from './sheet-geometry.ts';
	import { provideSlots, SheetSlots } from './sheet-parts.svelte.ts';
	import { innerSheet, provideSheet, sheetMaxWidth } from './sheet-state.svelte.ts';

	let {
		children,
		state: sheet,
		presentation = 'floating',
		edgeMorph = {},
		alignment = 'centre',
		shape,
		expandedShape = 'sheet',
		containerColour = 'surfaceRaised',
		contentColour,
		dismissible = true,
		paneTitle,
		draggable = true,
		scrollExpands = true,
		fadeUnder = true,
		dragHandle,
		dragHandleFloats = false,
		floatingControls,
		floatingControlsAlignment = 'end',
		style,
		...rest
	}: BottomSheetProps = $props();

	const theme = useTheme();
	const motion = useMotion();
	const choices = enclosingTheme()?.choices;
	const defaults = $derived({ ...componentDefaults, ...choices?.tokens.componentDefaults });
	const inner = $derived(innerSheet(sheet));
	const slots = new SheetSlots();
	const widest = sheetMaxWidth();

	const floats = $derived(presentation === 'floating');
	const morph = $derived(floats ? edgeMorph : null);
	const handled = $derived(dragHandle !== null && draggable && (dismissible || sheet.detents.filter((each) => !isHidden(each)).length > 1));

	/** The headers with buttons that are in it. Not a count: one that goes would write what it was before another came. */
	const reaching = new SvelteSet<object>();
	/**
	 * How far what scrolls starts above the content, inside the handle's band. A header's
	 * buttons are taller than their glyphs, and would be cut off where the scrolling starts.
	 */
	const headroom = $derived(handled && !dragHandleFloats && reaching.size ? HEADER_ROOM : 0);
	/** How much of that is cut off again: see `headerCut`. */
	let headroomCut = $state(0);
	provideSheet(
		untrack(() => sheet),
		{
			get banded() {
				return handled && !dragHandleFloats;
			},
			reachUp() {
				const header = {};
				reaching.add(header);
				return () => void reaching.delete(header);
			},
		},
	);
	provideSlots(slots);

	$effect.pre(() => {
		inner.motion = motion;
		inner.dismissible = dismissible;
		inner.scrollExpands = scrollExpands;
	});

	const none: Insets = { left: 0, top: 0, right: 0, bottom: 0 };
	let place: HTMLElement;
	let element = $state.raw<HTMLElement>();
	let column: HTMLElement;
	let content: HTMLElement;
	let insets = $state.raw(none);
	let indicator = $state(0);
	let width = $state(0);
	/** Whether it is laid out from the right, which swaps what `start` and `end` are. */
	let mirrored = $state(false);
	/** Whether the container starts at the top of the window, so that a sheet that meets it has no corners to round. */
	let atWindowTop = $state(false);
	let handleHeight = $state(0);
	let topHeight = $state(0);
	let bottomHeight = $state(0);

	const margin = $derived(floats ? floatingMargin(insets, indicator, defaults.sheetFloatingInset) : none);
	const measured = $derived(inner.measured);
	const ready = $derived(!Number.isNaN(sheet.offset));

	const edgenessAt = (raw: number): number => {
		if (!morph) return 0;
		const until = morph.until ? inner.offsetOf(morph.until) : inner.highest;
		if (Number.isNaN(until)) return 0;
		const near = morph.nearTop ?? 64;
		const below = morph.from ? inner.offsetOf(morph.from) : Math.min(...inner.anchors.filter(({ id, at }) => id !== 'hidden' && at > until + 0.5).map(({ at }) => at));
		// With one size to be, it is where that comes to that says which it is.
		if (!Number.isFinite(below)) {
			if (near <= 0) return until <= 0.5 ? 1 : 0;
			return Math.min(1, Math.max(0, (near - until) / near));
		}
		const from = morph.from ? below : Math.max(below, until + near);
		return from <= until ? 0 : Math.min(1, Math.max(0, (from - raw) / (from - until)));
	};

	const at = $derived.by((): SheetPlace => {
		const { container } = measured;
		const raw = ready ? sheet.offset + inner.stretch : container;
		return { raw, container, floating: floats, margin, lowest: inner.lowest, edgeness: edgenessAt(raw) };
	});
	const top = $derived(sheetTop(at));
	const room = new ControlsRoom({
		get offset() {
			return sheet.offset;
		},
		get resting() {
			return inner.anchors.filter(({ id }) => id !== 'hidden');
		},
		get bare() {
			return inner.bare;
		},
		get container() {
			return measured.container;
		},
		get width() {
			return width;
		},
		get left() {
			return left;
		},
		get across() {
			return across;
		},
		get safeTop() {
			return notch;
		},
		get lift() {
			return floatingLift(at);
		},
		get handle() {
			return handleHeight;
		},
		get foot() {
			return footRoom;
		},
		get reduceMotion() {
			return motion.reduceMotion;
		},
		topAt: (raw) => sheetTop({ ...at, raw, edgeness: edgenessAt(raw) }),
	});
	provideControlsRoom(room);
	/** Room at the top that isn't wanted yet, and is kept out of sight above. What `room.fixed` keeps is over the content and not in it, so only the rest is cut from the content. */
	const unused = $derived(room.pages.size || dragHandleFloats ? 0 : room.reserved - room.top);

	/** What is cut from the top of what scrolls. The headroom goes as a header is scrolled away, or its title would be drawn under the handle. */
	const cut = $derived(Math.max(0, unused - room.fixed) + (headroom ? headroomCut : 0));

	const height = $derived(
		floats ? floatingHeight(at) : Math.min(measured.container, Math.max(0, measured.container - Math.min(inner.highest, measured.container) + measured.container / 12)),
	);
	const kept = $derived(floats ? 1 - at.edgeness : 0);
	/** The top of the window, for one that gets there. */
	const notch = $derived(floats && !morph ? 0 : insets.top);
	const shift = $derived(topShift(notch, top));
	const safeBottom = $derived(floats ? Math.max(0, insets.bottom - margin.bottom * kept) : insets.bottom);
	const safeAtRest = $derived(floats ? Math.max(0, insets.bottom - margin.bottom) : insets.bottom);
	/** What is kept clear at the foot of what is in it, for what is over that. */
	const footRoom = $derived(safeBottom + (slots.bottom ? bottomHeight + 16 : 0));
	const collapsing = $derived(sheet.detents.find((each) => !isHidden(each))?.id === 'parts' ? inner.collapse : 0);

	/** The most what is in it may take: up to the notch, and no taller than the most a sheet of fixed sizes shows. */
	const ceiling = $derived.by(() => {
		const { container } = measured;
		if (container <= 0) return undefined;
		const all = Math.max(1, container - (floats && !morph ? margin.top + margin.bottom : insets.top));
		let highest = container;
		for (const each of sheet.detents) {
			if (isHidden(each)) continue;
			if (Math.abs(each.resolve(container, 0) - each.resolve(container, container)) > 0.5) return { all, most: all };
			highest = Math.min(highest, inner.offsetOf(each));
		}
		return { all, most: Math.min(all, Math.max(1, container - Math.max(highest, notch))) };
	});

	// What is in the list below the bottom of the window, for one that scrolls where it is: as it rests, and not as it moves.
	let below = $state(0);
	$effect(() => {
		if (scrollExpands) below = 0;
		else if (!sheet.isMoving && !sheet.draggedByHand && ready) below = Math.max(0, measured.sheet - sheet.visibleHeight);
	});
	$effect(() => {
		inner.paddedBelow = below;
		inner.raised = unused;
	});

	const measure = () => {
		const over = place.getBoundingClientRect();
		// Not what is drawn: the page may be drawn back behind another sheet.
		width = place.offsetWidth;
		inner.measured.container = place.offsetHeight;
		const edges = windowEdges(over);
		insets = insetsWithin(windowInsets(), edges);
		indicator = insetsWithin(safeArea(), edges).bottom;
		mirrored = getComputedStyle(place).direction === 'rtl';
		atWindowTop = over.top <= 0.5;
	};
	const measureContent = () => {
		// All of the room, though a page that takes it for itself only has what is wanted of it yet.
		const later = room.pages.size || dragHandleFloats ? room.reserved - room.top : 0;
		const natural = column.offsetHeight - content.offsetHeight + content.scrollHeight;
		inner.measured.sheet = Math.min(ceiling?.most ?? Infinity, column.offsetHeight + later);
		inner.measured.bare = Math.min(ceiling?.most ?? Infinity, natural + later - room.reserved);
		const anchor = inner.peekAnchor;
		if (anchor?.isConnected && element) {
			// Computed where it is laid out, and not where it is drawn, since either may be on its way somewhere.
			let foot = anchor.offsetHeight;
			let each: HTMLElement | null = anchor;
			for (; each && each !== column; each = each.offsetParent as HTMLElement | null) foot += each.offsetTop;
			if (each === column) inner.measured.peek = foot - (room.pages.size || dragHandleFloats ? room.top : room.reserved);
		}
	};

	$effect(() => {
		if (!ceiling) return;
		inner.measured.ceiling = ceiling.all;
		inner.measured.fullTop = floats && !morph ? measured.container - ceiling.all : 0;
	});
	$effect(() => {
		const collapsedHeight = slots.collapsed ? slots.collapsedHeight : 0;
		const pinned = slots.top || slots.bottom || slots.collapsed;
		inner.measured.parts = pinned ? handleHeight + topHeight + collapsedHeight + (slots.bottom ? bottomHeight + safeAtRest : safeAtRest) : 0;
	});

	const resized = new Map<Element, () => void>();
	let watching: ResizeObserver | undefined;
	const watch =
		(heard: (element: HTMLElement) => void): Attachment<HTMLElement> =>
		(watched) => {
			const hear = () => untrack(() => heard(watched));
			watching ??= new ResizeObserver((entries) => entries.forEach(({ target }) => resized.get(target)?.()));
			resized.set(watched, hear);
			watching.observe(watched, { box: 'border-box' });
			hear();
			return () => {
				resized.delete(watched);
				watching?.unobserve(watched);
			};
		};

	$effect(() => {
		const deaf = onWindowRoom(measure);
		return () => {
			deaf();
			watching?.disconnect();
		};
	});
	$effect(() => {
		const { anchors } = inner;
		untrack(() => inner.follow(anchors));
	});
	$effect(() => {
		// A header may come where it has been scrolled already.
		if (headroom && reaching.size) untrack(() => (headroomCut = headerCut(content)));
	});
	$effect(() => {
		void inner.peekAnchor;
		void [ceiling, room.reserved, room.pages.size];
		untrack(measureContent);
	});
	$effect(() => {
		// It changes size by itself, as its words do when their font arrives.
		const anchor = inner.peekAnchor;
		if (anchor) return untrack(() => watch(measureContent)(anchor));
	});
	onDestroy(() => inner.forget());

	// It clicks as it comes to each place it rests, and at the point where letting go would close it.
	const ticker = new DetentTicker({ intent: 'snap' });
	const closing = new DetentTicker({ intent: 'dragThreshold', back: 'dragThresholdBack' });
	const report = (detent: SheetDetent) => {
		closing.at(isHidden(detent) ? 1 : 0);
		if (!isHidden(detent)) ticker.at(sheet.detents.findIndex(({ id }) => id === detent.id));
	};
	let dragging = false;
	$effect(() => {
		if (sheet.draggedByHand) {
			const [target, arrived] = [sheet.targetDetent, inner.arrivedAt];
			const here = arrived ?? (dragging ? undefined : target);
			dragging = true;
			closing.at(isHidden(target) ? 1 : 0);
			if (here && !isHidden(here)) ticker.at(sheet.detents.findIndex(({ id }) => id === here.id));
		} else if (dragging) {
			dragging = false;
			if (inner.releasedTo) report(inner.releasedTo);
			ticker.reset();
			closing.reset();
		}
	});

	const next = (way: 'up' | 'down') => (way === 'up' ? inner.above : inner.below);
	const step = (way: 'up' | 'down') => {
		const to = next(way);
		if (to) void sheet.animateTo(to);
	};
	const drag = $derived(
		draggable ? sheetDrag({ sheet: inner, canStep: (way) => next(way) !== undefined, onStep: step, grabBand: () => handleHeight + topHeight + shift }) : undefined,
	);

	/** The keyboard has gone to something the sheet's own bottom edge hides, which nothing but the sheet can bring into view. */
	const reveal = (event: FocusEvent) => {
		if (!byKeyboard() || sheet.draggedByHand) return;
		const foot = (event.target as HTMLElement).getBoundingClientRect().bottom - place.getBoundingClientRect().bottom;
		if (foot <= 0) return;
		const higher = inner.anchors.filter((each) => each.at < sheet.offset - 0.5).toSorted((a, b) => b.at - a.at);
		const enough = higher.find((each) => sheet.offset - each.at >= foot) ?? higher.at(-1);
		const to = sheet.detents.find(({ id }) => id === enough?.id);
		if (to) void sheet.animateTo(to);
	};

	// Its corners, in pixels, for what lies between one shape and another.
	const own = $derived(shape ?? (floats ? 'panel' : 'sheet'));
	type Corners = [number, number, number, number];
	let corners = $state.raw<{ own: Corners; expanded: Corners; sheet: Corners }>();
	const readCorners = (probe: HTMLElement): Corners => {
		const { borderTopLeftRadius: a, borderTopRightRadius: b, borderBottomRightRadius: c, borderBottomLeftRadius: d } = getComputedStyle(probe);
		return [a, b, c, d].map(parseFloat) as Corners;
	};
	let probes: HTMLElement;
	$effect(() => {
		void [own, expandedShape, choices?.tokens];
		const [first, second, third] = [...probes.children] as HTMLElement[];
		corners = { own: readCorners(first!), expanded: readCorners(second!), sheet: readCorners(third!) };
	});
	/** Square where it meets the top of the window, coming to it over as far as the corners reach. */
	const meeting = $derived.by(() => {
		if (!corners || !atWindowTop || inner.highest > 0.5 || (floats && !(morph && edgenessAt(inner.highest) >= 1))) return 1;
		const reach = Math.max(...corners.own.slice(0, 2), ...(morph ? corners.expanded.slice(0, 2) : []));
		return reach > 0 ? Math.min(1, Math.max(0, top / reach)) : 1;
	});
	const radius = $derived.by(() => {
		const e = at.edgeness;
		if (!corners || (meeting === 1 && (e === 0 || e === 1))) return radiusValue(e === 1 ? expandedShape : own);
		return corners.own
			.map((from, index) => (from + (corners!.expanded[index]! - from) * e) * (index < 2 ? meeting : 1))
			.map((each) => `${each}px`)
			.join(' ');
	});
	/** What a corner rounder than the theme's own sheet takes off the header beside it. */
	const cornerRoom = $derived.by(() => {
		if (!corners) return [0, 0];
		const shapes = morph ? [corners.own, corners.expanded] : [corners.own];
		return [0, 1].map((index) => Math.max(0, ...shapes.map((each) => each[index]! - corners!.sheet[index]!)) * (1 - Math.SQRT1_2));
	});

	const wide = $derived(widest?.() ?? defaults.sheetMaxWidth);
	const sides = $derived({ left: margin.left * kept, right: margin.right * kept });
	const taken = $derived(Math.min(width, wide));
	const across = $derived(taken - sides.left - sides.right);
	const left = $derived((width - taken) * (alignment === 'centre' ? 0.5 : (alignment === 'end') === mirrored ? 0 : 1) + sides.left);
	// The insets of the window at its sides, for the share of them it reaches.
	const within = $derived(floats ? (morph ? at.edgeness : 0) : 1);

	/** Where it is before anything has been measured, for a page that hasn't run any script yet: how much shows, in CSS. */
	const shownFirst = $derived.by((): { height: string; translate: string; shows?: string } => {
		const { currentDetent: detent } = sheet;
		const [some, twice] = [detent.resolve(1e4, 0), detent.resolve(2e4, 0)];
		if (some !== detent.resolve(1e4, 1e4)) return { height: 'auto', translate: '0 max(0px, 100cqh - 100%)' };
		const shows = Math.abs(twice - some * 2) < 1 ? `${some / 100}cqh` : `${some}px`;
		return { shows, height: '100cqh', translate: `0 calc(100cqh - ${shows})` };
	});
	const px = (value: number) => `${Math.round(value * 100) / 100}px`;
	const ground = $derived(colourValue(containerColour));
	const pinnedTop = $derived(handleHeight + shift + (room.pages.size || dragHandleFloats ? 0 : room.shownTop));
	const collapsedTop = $derived(pinnedTop + topHeight);
	/** Where the collapsed part's own place in the content is, if that is in view. */
	let flow = $state(NaN);
	$effect(() => {
		if (!slots.collapsed || collapsing === 0 || !slots.place || !element) return;
		void sheet.offset;
		flow = slots.place.getBoundingClientRect().top - element.getBoundingClientRect().top;
	});
	const collapsedAway = $derived(Number.isNaN(flow) || flow + slots.collapsedHeight <= collapsedTop);
	const collapsedAt = $derived.by(() => {
		const from = collapsedAway ? collapsedTop : flow;
		return from + (collapsedTop - from) * collapsing;
	});
	// It scrolls with the list while the sheet is open, and nothing else says that the list has scrolled.
	const followPlace = () => {
		if (slots.place && element) flow = slots.place.getBoundingClientRect().top - element.getBoundingClientRect().top;
	};
	$effect(() => {
		if (!slots.collapsed || !slots.place) return;
		void [slots.collapsedHeight, handleHeight, topHeight, ready];
		followPlace();
	});

	/** Before the content in the page, for the keyboard and a reader, though it can only be drawn once the content has asked for it. */
	const toFront: Attachment<HTMLElement> = (part) => {
		column.before(part);
		return () => part.remove();
	};
	const named = $derived(paneTitle ?? rest['aria-label'] ?? undefined);
</script>

<!--
@component
A panel from the bottom edge that shares the screen with what is behind it. It
fills what it is written in, which has a height and is `position: relative`:

```svelte
<div class="screen">
	<Map />
	<BottomSheet state={sheet}>
		<SheetHeader label="Perth Underground" {@attach sheetPeekAnchor(sheet)} />
		<Departures />
	</BottomSheet>
</div>
```

For a task that owns the screen until it is finished, `ModalBottomSheet`.
-->
<div class={['place', alignment, ready && 'placed']} bind:this={place} {@attach watch(measure)}>
	{#if floatingControls && (!ready || sheet.isVisible || sheet.isMoving)}
		<!-- First, where they are drawn above it, and where a reader finds them wherever they have gone. -->
		<div
			class="controls {floatingControlsAlignment}"
			style:width={ready ? px(across) : `min(100%, ${wide}px)`}
			style:translate={ready ? `${px(left)} ${px(room.rowTop)}` : shownFirst.shows && `0 calc(100cqh - ${shownFirst.shows} - 100% - ${controlsGap}px)`}
			style:visibility={ready || shownFirst.shows ? undefined : 'hidden'}
			style:opacity={ready ? Math.min(1, sheet.visibleHeight / (room.span || 1)) * inner.presence : undefined}
			{@attach watch((it) => (room.rowHeight = it.offsetHeight))}
		>
			{@render floatingControls()}
		</div>
	{/if}
	<section
		{...rest}
		class={['sheet', rest.class]}
		bind:this={element}
		aria-label={named}
		data-k-sheet={at.edgeness >= 1 || !floats ? 'edge' : 'floating'}
		style={styles(
			{
				width: ready ? px(across) : undefined,
				'max-width': ready ? undefined : `min(100%, ${wide}px)`,
				height: ready ? px(height) : shownFirst.height,
				translate: ready ? `${px(left)} ${px(top)}` : shownFirst.translate,
				opacity: inner.presence < 1 && inner.presence,
				visibility: !sheet.isVisible && !sheet.isMoving && 'hidden',
				'border-radius': radius,
				'corner-shape': cornerValue(own),
				'background-color': ground,
				color: contentColour ? colourValue(contentColour) : contentColourOn(containerColour),
				'--k-ground': ground,
				'--k-sheet-top': px(topHeight + (dragHandleFloats ? handleHeight + shift + (room.pages.size ? 0 : room.top) : 0)),
				'--k-sheet-bottom': px(footRoom + room.bottom + below),
				'--k-sheet-reach': dragHandleFloats && px(handleHeight + shift),
				'--k-sheet-corner-start': px(cornerRoom[0]!),
				'--k-sheet-corner-end': px(cornerRoom[1]!),
				'--_left': px(insets.left * within),
				'--_right': px(insets.right * within),
				// Its line runs off the edges that it is flush with.
				'--_flush': at.edgeness >= 1 || !floats ? `0px ${across >= width - 0.5 ? '-1px' : '0px'} -1px` : '0px',
			},
			style,
		)}
		onfocusin={reveal}
		{@attach drag}
	>
		<div class="clip">
			<div class="column" data-lifts={scrollExpands && inner.above ? '' : undefined} bind:this={column} style:translate="0 {px(shift)}" style:--_bar-foot={px(footRoom + (at.edgeness < 1 && floats ? Math.max(...cornerRoom) : 0))} style:max-height={ceiling ? px(ceiling.most) : '100cqh'} {@attach watch(measureContent)}>
				{#if handled}
					<div class={['handle', dragHandleFloats && 'over']} data-shares={headroom && !dragHandle ? '' : undefined} style:padding-block={px(Math.max(...cornerRoom) / 2)} {@attach watch((it) => (handleHeight = it.offsetHeight))} {@attach hapticSurface}>
						{#if dragHandle}{@render dragHandle()}{:else}<DragHandle />{/if}
					</div>
				{/if}
				{#if room.fixed && !room.pages.size && !dragHandleFloats}<div class="room" style:height={px(room.fixed)}></div>{/if}
				<div
					class="content"
					bind:this={content}
					style:margin-top={dragHandleFloats ? px(-shift) : headroom ? px(-headroom) : undefined}
					style:padding-top={headroom ? px(headroom) : undefined}
					style:scroll-padding-top={headroom ? px(headroom) : undefined}
					style:translate={unused ? `0 ${px(-unused)}` : undefined}
					style:clip-path={cut ? `inset(${px(cut)} 0 0)` : undefined}
					onscroll={() => {
						room.scrolled = content.scrollTop;
						if (headroom) headroomCut = headerCut(content);
					}}
					onscrollcapture={slots.collapsed ? followPlace : undefined}
					{@attach scrollbar({ contentPadding: { top: `calc(var(--k-sheet-top) + ${headroom}px)`, bottom: 'var(--_bar-foot)' } })}
				>
					{#if room.reserved > room.fixed && !room.pages.size && !dragHandleFloats}<div class="room" style:height={px(room.reserved - room.fixed)}></div>{/if}
					{@render children()}
				</div>
			</div>
			{#if slots.top || slots.bottom || slots.collapsed}
				<div class="veil" style:top={px(collapsedTop)} style:opacity={collapsing} hidden={collapsing <= 0}></div>
			{/if}
			{#if slots.top}
				<div class="home">
					<div
						class={['part', 'top', fadeUnder && 'fades']}
						style:translate="0 {px(pinnedTop)}"
						style:--_ruled={1 - collapsing}
						{@attach toFront}
						{@attach watch((it) => (topHeight = it.offsetHeight))}
					>
						{@render slots.top()}
					</div>
				</div>
			{/if}
			{#if slots.collapsed}
				<div
					class="part"
					style:translate="0 {px(collapsedAt)}"
					style:opacity={collapsedAway ? collapsing : undefined}
					style:clip-path={collapsedAt < collapsedTop ? `inset(${px(collapsedTop - collapsedAt)} 0 0)` : undefined}
					style:visibility={collapsedAway && collapsing <= 0 ? 'hidden' : undefined}
					{@attach watch((it) => (slots.collapsedHeight = it.offsetHeight))}
				>
					{@render slots.collapsed()}
				</div>
			{/if}
			{#if slots.bottom}
				<div
					class={['part', 'bottom', fadeUnder && 'fades']}
					style:translate="0 {px(Math.max(collapsedTop, Math.min(height, measured.container - top) - bottomHeight - safeBottom))}"
					style:padding-bottom={px(safeBottom)}
					style:--_ruled={1 - collapsing}
				>
					<div class="foot" {@attach watch((it) => (bottomHeight = it.offsetHeight))}>{@render slots.bottom()}</div>
				</div>
			{/if}
		</div>
	</section>
	<div class="probes" aria-hidden="true" bind:this={probes}>
		<i style:border-radius={radiusValue(own)}></i><i style:border-radius={radiusValue(expandedShape)}></i><i style:border-radius={radiusValue('sheet')}></i>
	</div>
</div>

<style>
	/* What it is worked out from. Clipped, so that a sheet that is down gives the page nothing to scroll to. */
	.place {
		position: absolute;
		inset: 0;
		display: flex;
		align-items: flex-start;
		container-type: size;
		overflow: clip;
		pointer-events: none;
	}
	.centre {
		justify-content: center;
	}
	.end {
		justify-content: flex-end;
	}

	.controls {
		position: absolute;
		z-index: 1;
		top: 0;
		display: flex;
		align-items: flex-end;
		gap: var(--k-spacing-xs);
		box-sizing: border-box;
		padding-inline: var(--k-spacing-md);
	}
	.controls.start {
		justify-content: flex-start;
	}
	.controls > :global(*) {
		pointer-events: auto;
	}
	.controls > :global(.control),
	.controls > :global(.group) {
		pointer-events: none;
	}
	.placed .controls {
		left: 0;
	}
	.room {
		flex: none;
	}

	.sheet {
		/* Clear of them already, so that a bar in it isn't clear of them twice. */
		--k-inset-top: 0px;
		--k-inset-left: 0px;
		--k-inset-right: 0px;
		--k-inset-bottom: 0px;
		position: relative;
		flex: none;
		box-sizing: border-box;
		width: 100%;
		box-shadow: var(--k-elevation-overlay);
		outline: none;
		pointer-events: auto;
	}
	/* Moved from the left edge, whichever way the page reads. */
	.placed .sheet {
		position: absolute;
		left: 0;
	}

	.clip {
		position: relative;
		height: 100%;
		overflow: clip;
		border-radius: inherit;
		corner-shape: inherit;
	}
	.clip::after {
		content: '';
		position: absolute;
		inset: var(--_flush);
		border: var(--k-sizing-border-width) solid color-mix(in srgb, var(--k-colour-outline) calc(var(--k-high-contrast) * 100%), transparent);
		border-radius: inherit;
		corner-shape: inherit;
		pointer-events: none;
	}

	.column {
		position: relative;
		display: flex;
		flex-direction: column;
		box-sizing: border-box;
		padding-inline: var(--_left) var(--_right);
	}
	.handle {
		position: relative;
		z-index: 1;
		flex: none;
		min-height: var(--k-spacing-md);
		-webkit-user-select: none;
		user-select: none;
	}
	/*
	 * The buttons of a header reach up into the band, and it is over them: at its
	 * sides only the top of it is the handle's to press.
	 */
	.handle[data-shares] {
		clip-path: polygon(0 0, 100% 0, 100% calc(100% - 16px), calc(50% + 48px) calc(100% - 16px), calc(50% + 48px) 100%, calc(50% - 48px) 100%, calc(50% - 48px) calc(100% - 16px), 0 calc(100% - 16px));
	}
	.over {
		position: absolute;
		inset: 0 0 auto;
	}
	/* Scrolls whatever is in it that doesn't scroll by itself. */
	.content {
		display: flex;
		flex: 0 1 auto;
		flex-direction: column;
		min-height: 0;
		overflow: hidden auto;
		overscroll-behavior: contain;
		/* What is raised in it, a bar that stays at its top, is still under the handle. */
		isolation: isolate;
	}

	/* Short of its top a scroll moves the sheet, so there is nothing for a bar to say of what is in it. */
	.column[data-lifts] > :global(.k-scrollbar) {
		visibility: hidden;
	}

	.veil {
		position: absolute;
		inset: 0;
		background: var(--k-ground);
		pointer-events: none;
	}
	.home {
		display: contents;
	}
	.part {
		position: absolute;
		inset: 0 0 auto;
		box-sizing: border-box;
		padding-inline: var(--_left) var(--_right);
	}
	.part.top {
		z-index: 1;
	}
	.foot {
		box-sizing: border-box;
		padding: calc(var(--k-high-contrast) * var(--k-spacing-sm)) var(--k-spacing-md) var(--k-spacing-md);
	}

	/* The sheet's colour behind it, thinning out over what goes under. A line instead, at high contrast. */
	.fades::before {
		--_faded: calc((1 - var(--k-high-contrast)) * 1px);
		content: '';
		position: absolute;
		z-index: -1;
		background: var(--k-ground);
		pointer-events: none;
	}
	.top.fades::before {
		inset: 0 0 calc(-4 * var(--_faded));
		border-bottom: calc(var(--k-high-contrast) * var(--k-sizing-border-width)) solid color-mix(in srgb, var(--k-colour-outline) calc(var(--_ruled) * 100%), transparent);
		mask-image: linear-gradient(
			to top,
			transparent 0,
			rgb(0 0 0 / 0.16) calc(4 * var(--_faded)),
			rgb(0 0 0 / 0.5) calc(8 * var(--_faded)),
			rgb(0 0 0 / 0.84) calc(12 * var(--_faded)),
			black calc(16 * var(--_faded))
		);
	}
	.bottom.fades::before {
		--_reach: calc(50% + 12 * var(--_faded));
		inset: calc(-24 * var(--_faded)) 0 0;
		border-top: calc(var(--k-high-contrast) * var(--k-sizing-border-width)) solid color-mix(in srgb, var(--k-colour-outline) calc(var(--_ruled) * 100%), transparent);
		mask-image: linear-gradient(
			to bottom,
			transparent 0,
			rgb(0 0 0 / 0.16) calc(var(--_reach) * 0.25 * (1 - var(--k-high-contrast))),
			rgb(0 0 0 / 0.5) calc(var(--_reach) * 0.5 * (1 - var(--k-high-contrast))),
			rgb(0 0 0 / 0.84) calc(var(--_reach) * 0.75 * (1 - var(--k-high-contrast))),
			black calc(var(--_reach) * (1 - var(--k-high-contrast)))
		);
	}
	.bottom {
		isolation: isolate;
	}
	.top {
		isolation: isolate;
	}

	.probes {
		position: absolute;
		visibility: hidden;
	}
</style>
