<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Length, Shape } from '../../theme/css.ts';
	import type { SwipeAction } from './swipe-actions.ts';
	import type { SwipeActionsState } from './swipe-actions-state.svelte.ts';

	export interface SwipeActionsProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** The row. */
		children: Snippet;
		/** The actions at the row's leading edge, from the edge in, and three at the most. */
		start?: readonly SwipeAction[];
		/** The actions at its trailing edge, from the edge in, and three at the most. */
		end?: readonly SwipeAction[];
		/** Whether the row stays put, and offers its actions to nobody. */
		disabled?: boolean;
		/** Where the row is, for one that is opened or closed by something other than a finger. */
		state?: SwipeActionsState;
		/** The row's corners. In a `ListGroup` they are the group's. */
		shape?: Shape;
		/** The actions' corners, which in a group are still a lone row's. */
		actionShape?: Shape;
		/** How far the row goes for each action, in pixels. */
		actionWidth?: number;
		/** Whether a full swipe draws a tick before its action runs. An action can say otherwise for itself. */
		fullSwipeConfirmation?: boolean;
		/** Whether a tap on an action draws one. */
		tapConfirmation?: boolean;
		/** The tallest an action gets, however tall the row is. `Infinity` for as tall as the row. */
		maxActionHeight?: Length;
	}
</script>

<script lang="ts">
	import { onDestroy, tick as rendered, untrack } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import { inGroup } from '../../foundation/group-context.ts';
	import { onPressOutside } from '../../input/press-outside.ts';
	import { clamp } from '../../interaction/clamp.ts';
	import { DetentTicker } from '../../interaction/detents.ts';
	import { RubberBand } from '../../interaction/rubber-band.svelte.ts';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import { enclosingTheme } from '../../theme/context.svelte.ts';
	import { cornerValue, lengthValue, radiusValue, styles } from '../../theme/css.ts';
	import { componentDefaults, spacing } from '../../theme/generated/tokens.ts';
	import type { Tween } from '../../theme/motion.ts';
	import { SpringValue } from '../../theme/spring-value.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import { isRtl } from '../selection/track-drag.ts';
	import {
		ActionsDealt,
		bandShare,
		commitAt,
		commitHysteresis,
		fullWidth,
		maxActionsPerSide,
		swipeFold,
		swipeTarget,
		swipeWidths,
		type SwipeValue,
	} from './swipe-actions.ts';
	import { innerSwipe, SwipeActionsState as State, type SwipeAnchors } from './swipe-actions-state.svelte.ts';
	import SwipeActionButton from './SwipeActionButton.svelte';
	import { rowDrag, rowScroll } from './swipe-gestures.ts';

	const context = enclosingTheme();
	const tokens = $derived(context?.choices.tokens);

	let {
		children,
		start = [],
		end = [],
		disabled = false,
		state: given,
		shape = 'container',
		actionShape = 'container',
		actionWidth: widthGiven,
		fullSwipeConfirmation = true,
		tapConfirmation = true,
		maxActionHeight = 'var(--k-list-item-two-line-min-height)',
		class: className,
		style,
		...rest
	}: SwipeActionsProps = $props();

	/** How long a tick takes to draw, and then stays before its action runs. */
	const draw: Tween = { duration: 300, easing: [0.4, 0, 0.2, 1] };
	const holdFor = 320;
	/** And to draw where the row is most of the way there already. */
	const drawLate: Tween = { ...draw, duration: 200 };

	const id = $props.id();
	const motion = useMotion();
	const feedback = useFeedback();
	const grouped = inGroup();
	const own = new State();
	const swipe = $derived(given ?? own);
	const inner = $derived(innerSwipe(swipe));

	const defaults = $derived({ ...componentDefaults, ...tokens?.componentDefaults });
	const actionWidth = $derived(widthGiven ?? defaults.swipeActionWidth);
	const gap = $derived({ ...spacing, ...tokens?.spacing }.xs);

	const counted = (side: string, actions: readonly SwipeAction[]) => {
		if (actions.length > maxActionsPerSide) {
			throw new Error(
				`SwipeActions: ${side} has ${actions.length} actions and takes at most ${maxActionsPerSide}. Three 88px targets is 264px of travel ` +
					"and most of a phone's width; a fourth cannot be reached. Put the rest in a menu or on the detail screen.",
			);
		}
		return {
			side,
			actions,
			count: actions.length,
			reveal: actions.length * actionWidth,
			/** What a full swipe runs: the outermost, where any of them allows it. */
			full: actions.some((action) => action.fullSwipe !== false) ? actions[0] : undefined,
		};
	};
	const starts = $derived(counted('start', start));
	const ends = $derived(counted('end', end));
	const swipeable = $derived(!disabled && starts.count + ends.count > 0);

	let element = $state<HTMLElement>();
	let content = $state<HTMLElement>();
	let width = $state(0);

	const anchors = $derived.by((): SwipeAnchors => {
		const to: SwipeAnchors = { resting: 0 };
		if (starts.count) to.start = starts.reveal;
		if (ends.count) to.end = -ends.reveal;
		if (starts.full) to.startCommitted = width || NaN;
		if (ends.full) to.endCommitted = -width || NaN;
		return to;
	});
	// While it is being set up as well, so that a row that starts open is open in the server's HTML.
	untrack(() => inner.anchor(anchors));
	$effect.pre(() => {
		const [to, at] = [inner, anchors];
		untrack(() => to.anchor(at));
	});
	$effect(() => {
		const to = inner;
		to.reduceMotion = () => motion.reduceMotion;
		to.onSettled = (value) => void settled(value);
		return () => to.forget();
	});

	/** Whether letting go now would run the outermost action. Only a hand sets it, so that a row sent somewhere in code takes nothing over. */
	let committing = $state(false);
	/** A full swipe, from when it is decided until the row is home, or the others would open again on its way out. */
	let fullSwipe = $state(false);
	/**
	 * One that is decided, until its action has run: its tick has begun, or it is at the
	 * edge. Nothing takes the row back from here. Until 0.6.0 a hand could for as long as
	 * the row was on its way, and one that went back and forth saw a tick each time.
	 */
	let finishing = $state(false);
	/** The action a tap is confirming. The row stays where it is until it has run. */
	let tapped = $state.raw<SwipeAction>();
	let releasedToCommit = false;
	let gone = false;

	/** The give past the last place the row can rest. */
	const band = new RubberBand();
	const pointOfNoReturn = new DetentTicker({ intent: 'dragThreshold', back: 'dragThresholdBack' });
	const dealt = new ActionsDealt(new DetentTicker(), () => ({ each: actionWidth, start: starts.count, end: ends.count }));

	let confirmation = $state(0);
	const tick = new SpringValue(0, { onframe: () => (confirmation = tick.value) });
	let drawing: Promise<boolean> | undefined;
	async function drawTick(by = draw): Promise<boolean> {
		if (!motion.reduceMotion) return tick.animateTo(1, by);
		tick.snapTo(1);
		return true;
	}
	const held = () => new Promise((done) => setTimeout(done, holdFor));

	let takeover = $state(0);
	const taking = new SpringValue(0, { onframe: () => (takeover = taking.value) });
	$effect(() => {
		const to = committing || fullSwipe ? 1 : 0;
		if (taking.target === to) return;
		if (motion.reduceMotion) taking.snapTo(to);
		else void taking.animateTo(to, motion.spring('snappy'));
	});

	onDestroy(() => {
		gone = true;
		clearTimeout(deciding);
		tick.stop();
		taking.stop();
	});

	/** It has reached the edge: the tick, its hold, the action, and home. */
	async function settled(value: SwipeValue) {
		const action = value === 'startCommitted' ? starts.full : value === 'endCommitted' ? ends.full : undefined;
		if (!action) {
			if (value === 'resting') fullSwipe = false;
			return;
		}
		fullSwipe = finishing = true;
		if (action.fullSwipeConfirmation ?? fullSwipeConfirmation) {
			await drawing;
			if (!gone && confirmation < 1) await drawTick();
			if (!gone) await held();
		} else if (releasedToCommit) {
			feedback.perform('confirm');
		}
		if (gone) return;
		releasedToCommit = false;
		await run(action);
		finishing = false;
		await swipe.reset();
		// Unless another has begun: a tick is only put away by whoever drew it.
		if (!fullSwipe) tick.snapTo(0);
		uncoverFocused();
	}

	/** Runs it, and puts the keyboard back on the row, since the button is about to be covered. */
	async function run(action: SwipeAction) {
		action.onAction();
		await rendered();
		if (!gone && element?.querySelector('.strip :focus')) focusRow();
	}
	const focusable = 'a[href], button:not(:disabled), input:not(:disabled), select:not(:disabled), textarea:not(:disabled), [tabindex="0"]';
	function focusRow() {
		const control = content?.querySelector<HTMLElement>(focusable);
		// A row that is only words can hold the reader's place all the same.
		if (!control) content?.setAttribute('tabindex', '-1');
		(control ?? content)?.focus({ preventScroll: true });
	}

	async function press(action: SwipeAction, showing: boolean) {
		if (tapped || finishing) return;
		// Read out and pressed with the row still over it, so there is no tick to see.
		if (!showing) return void action.onAction();
		if (!(action.tapConfirmation ?? tapConfirmation)) {
			await run(action);
			if (!gone) void swipe.reset();
			return;
		}
		tapped = action;
		await drawTick();
		if (gone) return;
		feedback.perform('confirm');
		await held();
		if (gone) return;
		await run(action);
		await swipe.reset();
		tick.snapTo(0);
		tapped = undefined;
		uncoverFocused();
	}

	// A hand on the row.

	const begin = () => {
		pointOfNoReturn.reset();
		pointOfNoReturn.at(0);
		dealt.arm(swipe.offset);
	};
	/** Counts the times it has been let go of, so that one cut short undoes nothing of the next. */
	let lets = 0;
	let deciding: ReturnType<typeof setTimeout> | undefined;
	let decide = () => {};
	/** A full swipe that isn't one after all, its tick put away with it. */
	const undo = () => {
		clearTimeout(deciding);
		decide = () => {};
		drawing = undefined;
		releasedToCommit = false;
		if (tick.running || confirmation) tick.snapTo(0);
		fullSwipe = finishing = false;
	};
	/** Takes the row from whatever was moving it. */
	const take = () => {
		inner.stop();
		undo();
	};
	const direction = () => (element && isRtl(element) ? -1 : 1);

	function moved(offset: number) {
		const side = offset > 0 ? starts : ends;
		const at = Math.abs(offset);
		const from = commitAt(side.reveal, width);
		committing = offset !== 0 && side.full !== undefined && width > 0 && at >= (committing ? from - commitHysteresis : from);
		pointOfNoReturn.at(committing ? 1 : 0);
		dealt.at(offset);
	}
	/** `undoable` is for how long, in milliseconds, it can be taken back, where nothing said that it was let go of. */
	function letGo(velocity: number, undoable = 0) {
		if (band.stretched) void band.release(motion.spring('default'));
		const target = swipeTarget({
			offset: swipe.offset,
			velocity,
			startedAt: swipe.currentValue,
			start: starts,
			end: ends,
			committing,
			revealShare: defaults.swipePositionalThreshold,
		});
		const action = target === 'startCommitted' ? starts.full : target === 'endCommitted' ? ends.full : undefined;
		committing = false;
		pointOfNoReturn.reset();
		if (action) {
			fullSwipe = true;
			decide = () => {
				clearTimeout(deciding);
				decide = () => {};
				finishing = true;
				// Under way as the finger lifts, and not once the row has arrived, so that the two are one answer.
				if (action.fullSwipeConfirmation ?? fullSwipeConfirmation) {
					drawing = drawTick(undoable ? drawLate : draw).then((whole) => {
						if (whole) feedback.perform('confirm');
						return whole;
					});
				} else {
					releasedToCommit = true;
				}
			};
			if (undoable) deciding = setTimeout(() => decide(), undoable);
			else decide();
		}
		// Taken on its way home from one full swipe and let go of in another, it never rested between them, and nothing says that it has arrived.
		const again = action !== undefined && swipe.currentValue === target;
		const letting = ++lets;
		// It is that long in arriving, too, even at an edge that it has been pushed to.
		void inner.settle(target, motion.spring(action ? 'snappy' : 'default'), velocity, action ? undoable : 0).then((arrived) => {
			if (arrived && again) void settled(target);
			// The app sent the row somewhere else before it got there.
			else if (!arrived && action && letting === lets && !gone) undo();
		});
	}

	const free = () => swipeable && !tapped && !finishing;
	const drag = rowDrag({
		enabled: free,
		start: () => {
			take();
			begin();
		},
		move: (by) => {
			const logical = by * direction();
			const left = logical - band.payBack(logical);
			const past = left - inner.drag(left);
			if (past && !motion.reduceMotion) band.pull(past, actionWidth * bandShare);
			moved(swipe.offset);
		},
		end: (velocity) => letGo(velocity * direction()),
	});
	const scroll = rowScroll({
		enabled: free,
		decided: () => finishing,
		begin,
		move: (by) => {
			take();
			inner.drag(by * direction());
			moved(swipe.offset);
			return committing ? Math.sign(swipe.offset) * direction() : 0;
		},
		settle: (undoable) => letGo(0, undoable),
		sure: () => decide(),
	});

	// Putting an open row away.

	const open = $derived(!tapped && !fullSwipe && [swipe.currentValue, inner.target].some((value) => value === 'start' || value === 'end'));
	const close = () => {
		if (open) void swipe.reset();
	};
	const scrolledOutside: Attachment<HTMLElement> = (row) => {
		if (!open) return;
		const wheel = (event: WheelEvent) => {
			if (!event.composedPath().includes(row)) close();
		};
		window.addEventListener('wheel', wheel, { capture: true, passive: true });
		return () => window.removeEventListener('wheel', wheel, { capture: true });
	};
	/** A tap on a row that is out of its place puts it back, and does nothing else. */
	const tapCloses: Attachment<HTMLElement> = (row) => {
		let away = false;
		const down = () => (away = swipe.offset !== 0 && !tapped);
		const click = (event: MouseEvent) => {
			// A keyboard's own has no pointer to have been put down.
			if (!away || !event.detail) return;
			away = false;
			event.preventDefault();
			event.stopImmediatePropagation();
			if (!fullSwipe) void swipe.reset();
		};
		row.addEventListener('pointerdown', down, { capture: true });
		row.addEventListener('click', click, { capture: true });
		return () => {
			row.removeEventListener('pointerdown', down, { capture: true });
			row.removeEventListener('click', click, { capture: true });
		};
	};

	// The keyboard's way in: an action under the row is uncovered as it is tabbed to.

	const uncover = (button: Element, value: 'start' | 'end') => {
		if (free() && inner.target !== value && button.matches(':focus-visible')) void swipe.animateTo(value);
	};
	/** One tabbed to while the row was still on its way back from another. */
	const uncoverFocused = () => {
		const button = element?.querySelector('.strip :focus');
		if (button) uncover(button, button.closest<HTMLElement>('.strip')!.dataset.side as 'start' | 'end');
	};
	const keyboard: Attachment<HTMLElement> = (row) => {
		const left = (event: FocusEvent) => {
			// A window that has lost the keyboard has it back in the same place.
			if (document.hasFocus() && !row.contains(event.relatedTarget as Node | null)) close();
		};
		const key = (event: KeyboardEvent) => {
			if (event.key !== 'Escape' || event.defaultPrevented || !open) return;
			event.preventDefault();
			close();
			if (!content?.contains(document.activeElement)) focusRow();
		};
		row.addEventListener('focusout', left);
		row.addEventListener('keydown', key);
		return () => {
			row.removeEventListener('focusout', left);
			row.removeEventListener('keydown', key);
		};
	};

	const live = $derived(swipe.offset + band.offset);
	/** Where each button of a side is, while the row is off that side. */
	const strip = (side: typeof starts, sign: number) => {
		const showing = Math.sign(swipe.offset) === sign;
		if (!showing) return side.actions.map((action) => ({ action, showing, along: 0, width: 0, arrival: 0 }));
		const parts = {
			live: Math.min(Math.abs(live), width || Infinity),
			count: side.count,
			reveal: side.reveal,
			gap,
			commit: side.full && width > 0 ? commitAt(side.reveal, width) : NaN,
			takeover,
		};
		const [full, fold] = [fullWidth(parts), swipeFold(parts)];
		let along = gap / 2;
		return swipeWidths(parts).map((wide, index) => {
			const at = along;
			if (wide > 0) along += wide + gap * (1 - fold);
			return { action: side.actions[index]!, showing, along: at, width: Math.round(wide), arrival: full ? clamp(wide / full) : 1 };
		});
	};
	const sides = $derived([
		{ ...starts, name: 'start' as const, buttons: strip(starts, 1) },
		{ ...ends, name: 'end' as const, buttons: strip(ends, -1) },
	]);
	const showsTick = (action: SwipeAction, index: number) => (tapped ? action === tapped : index === 0);
</script>

<!--
@component
A row that is swiped sideways to uncover what can be done to it.

```svelte
<SwipeActions
	start={[{ label: 'Favourite', icon: IconStar, containerColour: 'success.solid', onAction: favourite }]}
	end={[{ label: 'Remove', icon: IconTrash, containerColour: 'danger.solid', onAction: remove }]}
>
	<ListItem label="Perth Busport" onclick={open} />
</SwipeActions>
```

Swiped a short way it shows its actions, and swiped nearly all the way across it
runs the first of them. A trackpad pushed sideways does the same. Neither is the
only way: each action is a button that is tabbed to, or found by a screen reader,
with the row still over it.
-->
<div
	{...rest}
	bind:this={element}
	bind:clientWidth={width}
	class={['swipe', className]}
	data-swipeable={swipeable ? '' : undefined}
	style={styles(
		{
			'--_max-height': `max(${maxActionHeight === Infinity ? '100%' : lengthValue(maxActionHeight)}, var(--_labelled))`,
			'--_content-radius': radiusValue(shape),
			'--_content-corner': cornerValue(shape),
		},
		style,
	)}
	{@attach drag}
	{@attach scroll}
	{@attach keyboard}
	{@attach onPressOutside({ enabled: open, onPress: close })}
	{@attach scrolledOutside}
>
	<!-- First, so that the row is read before what can be done to it, and drawn over it by the stylesheet. -->
	<div
		bind:this={content}
		id="{id}-row"
		class="content"
		data-grouped={grouped ? '' : undefined}
		style:translate={swipe.offset || band.offset ? `calc(${Math.round(live)}px * var(--k-direction, 1))` : undefined}
		onblur={(event) => event.currentTarget.removeAttribute('tabindex')}
		{@attach tapCloses}
	>
		{@render children()}
	</div>
	{#if !disabled}
		{#each sides as side (side.name)}
			{#if side.count}
				<div class="strip" data-side={side.name} onfocusin={(event) => uncover(event.target as Element, side.name)}>
					{#each side.buttons as { action, ...place }, index (index)}
						<SwipeActionButton
							{...place}
							{action}
							shape={actionShape}
							confirmation={place.showing && showsTick(action, index) ? confirmation : 0}
							describedby="{id}-row"
							onclick={() => press(action, place.showing)}
						/>
					{/each}
				</div>
			{/if}
		{/each}
	{/if}
</div>

<style>
	.swipe {
		--_labelled: calc(
			var(--k-sizing-icon-large) + var(--k-spacing-xxs) * 3 + var(--k-type-label-small-size) * var(--k-type-label-small-line-height)
		);
		isolation: isolate;
		position: relative;
		width: 100%;
		/* Sideways only. A row lifted to be moved has a shadow, and grows, above and below. */
		overflow-x: clip;
	}
	.swipe[data-swipeable] {
		/* Up and down is the page's, and the browser is told so before a finger lands. */
		touch-action: pan-y pinch-zoom;
		user-select: none;
		-webkit-user-select: none;
	}
	/* What it was pressed on isn't being pressed any more. */
	.swipe:global([data-k-dragging]) :global(.k-press) {
		scale: none;
	}
	.swipe:global([data-k-dragging]) :global(.k-press)::after {
		background-color: transparent;
	}

	.content {
		/* A ring round what is in here would be clipped by it, so each is drawn inside instead. */
		--k-sizing-focus-ring-offset: calc(var(--k-sizing-focus-ring-width) * -1);
		position: relative;
		z-index: 1;
		overflow: clip;
		border-radius: var(--_content-radius);
		corner-shape: var(--_content-corner);
	}
	/* The row's corners in the group, by the group's own count: see `group-corners.css`. */
	.content[data-grouped] {
		--_flat: calc(4px * var(--k-corner-scale));
		--_top: min(var(--_content-radius), calc(var(--_flat) + (1 - var(--k-joined-start, 0)) * 9999px));
		--_bottom: min(var(--_content-radius), calc(var(--_flat) + (1 - var(--k-joined-end, 0)) * 9999px));
		border-radius: var(--_top) var(--_top) var(--_bottom) var(--_bottom);
	}
	.content:focus {
		outline: none;
	}
	.content:focus-visible {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}

	.strip {
		position: absolute;
		inset: 0;
	}
</style>
