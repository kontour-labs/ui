<!-- The toasts there is room for, one in front of another, and the hand on them. -->
<script lang="ts">
	import { onMount, tick, untrack } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { IconSource } from '../icons/icon-data.ts';
	import { focusAgain, inHand } from '../input/input-kind.ts';
	import { DetentTicker } from '../interaction/detents.ts';
	import { useFeedback } from '../interaction/use-feedback.ts';
	import { styles } from '../theme/css.ts';
	import { SpringValue, SpringValues } from '../theme/spring-value.ts';
	import { useMotion } from '../theme/theme-motion.ts';
	import { insetsWithin, type Insets, type OverlayAlignment } from './anchoring.ts';
	import { innerHost, useOverlayHost } from './overlay-host-state.svelte.ts';
	import { ToastClocks } from './toast-clocks.ts';
	import { toastGesture } from './toast-gesture.ts';
	import { innerToasts, type Toast, type ToastCountdown, type ToastHostState, type ToastPosition } from './toast-host-state.svelte.ts';
	import { depths, passesTheLine, toastTravel, type Point } from './toast-maths.ts';
	import ToastCard from './ToastCard.svelte';
	import { keyboardTaken, onWindowRoom, windowEdges, windowInsets } from './window-room.ts';

	interface Props {
		toasts: ToastHostState;
		position: ToastPosition;
		alignment: OverlayAlignment;
		maxVisible: number;
		showDismiss: boolean;
		dismissIcon: IconSource;
		dismissLabel: string;
		countdown: ToastCountdown;
		rest: HTMLAttributes<HTMLDivElement>;
	}
	let { toasts: given, position, alignment, maxVisible, showDismiss, dismissIcon, dismissLabel, countdown, rest }: Props = $props();

	const inner = $derived(innerToasts(given));
	const overlays = innerHost(useOverlayHost());
	const motion = useMotion();
	const feedback = useFeedback();
	const atBottom = $derived(position === 'bottom');
	const room = $derived(Math.max(1, maxVisible));

	let element: HTMLElement;

	// The stack gathered up, to be sent away whole.

	/** Whether a finger has it gathered now. */
	let holding = $state(false);
	/** What is gathered: all that could be dismissed as the hold began. One that comes after is news, and isn't swept away unseen. */
	let members = $state.raw<ReadonlySet<Toast>>(new Set());
	/** What was drawn as the hold began, and is until it ends, or a new one would take the front from under the finger. */
	let frozen = $state.raw<readonly Toast[]>([]);
	/** Whether what was gathered has been let go past the line. */
	let sent = $state(false);
	/** How far each has been drawn in under the front, 0 to 1. */
	let merge = $state(0);
	const merging = new SpringValue(0, { onframe: () => (merge = merging.value) });

	// A stack sent away goes as one pill, so what stays is counted as if it had gone.
	const goingAsOne = (toast: Toast) => sent && members.has(toast) && !toast.showing;
	const visible = $derived.by(() => {
		const counted = inner.toasts.filter((each) => !goingAsOne(each)).slice(-room);
		return inner.toasts.filter((each) => goingAsOne(each) || counted.includes(each));
	});
	const shown = $derived(holding ? frozen : visible);
	const places = $derived(depths(shown, (each) => members.has(each)));
	const front = $derived(shown.at(-1));

	const gatherable = () => inner.toasts.filter((each) => each.dismissible && each.showing);
	const canGather = $derived(!sent && front?.dismissible === true && front.showing && gatherable().length > 1);

	/** What stays comes into view behind the pill, wherever it was waiting, so that it is seen to be staying. */
	const toHold = () => {
		const staying = room > 1 ? inner.toasts.filter((each) => !each.dismissible && each.showing).slice(1 - room) : [];
		return inner.toasts.filter((each) => visible.includes(each) || staying.includes(each));
	};

	function sendAway(which: Iterable<Toast>, from?: Point) {
		for (const each of [...which]) {
			// One that was waiting for room has nothing to be seen leaving.
			if (!shown.includes(each)) {
				inner.remove(each);
				continue;
			}
			if (from && each.showing) each.leftFrom = from;
			inner.dismissByHand(each);
		}
	}

	const comeApart = () => {
		members = new Set();
		frozen = [];
		sent = false;
	};
	$effect(() => {
		if (!sent || inner.toasts.some((each) => members.has(each))) return;
		untrack(() => {
			merging.snapTo(0);
			comeApart();
		});
	});

	// The front one's drag, which the ones behind lean with.

	/** As far as the finger has gone. Where that puts a toast is `travel`. */
	let pull = $state.raw<Point>({ x: 0, y: 0 });
	const settling = new SpringValues([0, 0], { threshold: 0.1, onframe: () => (pull = { x: settling.values[0]!, y: settling.values[1]! }) });
	let size = $state.raw({ width: 0, height: 0 });
	const travel = $derived(toastTravel(pull, size.height, atBottom));

	let past = false;
	const threshold = new DetentTicker({ intent: 'dragThreshold', back: 'dragThresholdBack' });
	const wouldGo = () => (past = front?.dismissible === true && passesTheLine(pull, size.height, atBottom, past));

	const gesture = toastGesture({
		press: () => (held = true),
		canGather: () => canGather,
		gather() {
			settling.stop();
			frozen = toHold();
			members = new Set(gatherable());
			holding = true;
			feedback.perform('longPress');
			if (motion.reduceMotion) merging.snapTo(1);
			else void merging.animateTo(1, motion.spring('default'));
		},
		start: () => settling.stop(),
		pull(dx, dy) {
			pull = { x: pull.x + dx, y: pull.y + dy };
			threshold.at(wouldGo() ? 1 : 0);
		},
		end(lifted) {
			const leaving = lifted && wouldGo();
			threshold.reset();
			past = false;
			held = false;
			// It keeps where it was let go. The pull goes home, and the ones behind ease back with it.
			if (leaving && front) sendAway(holding ? members : [front], travel);
			if (holding) {
				sent = leaving;
				holding = false;
				if (!leaving && motion.reduceMotion) {
					merging.snapTo(0);
					comeApart();
				} else if (!leaving) {
					void merging.animateTo(0, motion.spring('default')).then((apart) => apart && comeApart());
				}
			}
			if (!pull.x && !pull.y) return;
			settling.snapTo([pull.x, pull.y]);
			void settling.animateTo([0, 0], motion.spring('snappy'));
		},
	});

	// The clocks, and what stops them.

	let held = $state(false);
	let hovered = $state(false);
	let focused = $state(false);
	let away = $state(false);
	const clocks = new ToastClocks(untrack(() => given));
	$effect.pre(() => {
		void front;
		untrack(() => {
			// They were on the one that has gone, and not on this. A pointer that is on this as well says so itself.
			held = hovered = focused = false;
			// Nor was the pull, unless it is on its way home, which it finishes.
			if (!settling.running) pull = { x: 0, y: 0 };
			past = false;
			threshold.reset();
		});
	});
	$effect(() => {
		void inner.clears;
		for (const each of inner.toasts) void each.showing;
		const reading = { visible, stopped: held || hovered || focused || holding || away };
		untrack(() => {
			clocks.sync(reading);
			// One sent away before there was room for it has nothing to be seen leaving.
			for (const each of inner.toasts) if (!each.showing && !shown.includes(each)) inner.remove(each);
		});
	});
	onMount(() => () => {
		clocks.stop();
		merging.stop();
		settling.stop();
	});

	// The keyboard. A toast never takes the focus, so there is a key that goes to it, and back.

	/** What had the focus before a toast did. */
	let cameFrom: HTMLElement | undefined;
	const focusin = (event: FocusEvent) => {
		focused = true;
		if (event.relatedTarget instanceof HTMLElement && !element.contains(event.relatedTarget)) cameFrom = event.relatedTarget;
	};
	const focusout = (event: FocusEvent) => {
		if (!(event.relatedTarget instanceof Node && element.contains(event.relatedTarget))) focused = false;
	};
	/** For a toast that is about to lose what has the focus in it. */
	const giveBack = () => {
		focused = false;
		void tick().then(() => {
			const { activeElement } = document;
			if (!activeElement || activeElement === document.body || element?.contains(activeElement)) focusAgain(cameFrom);
		});
	};
	const jump = (event: KeyboardEvent) => {
		if (event.key !== 'F8' || event.defaultPrevented) return;
		const { activeElement } = document;
		if (activeElement instanceof HTMLElement && element.contains(activeElement)) {
			event.preventDefault();
			// Safari has nothing to go back to after a click, and the toast's clock still has to start again.
			activeElement.blur();
			return focusAgain(cameFrom);
		}
		const control = element.querySelector<HTMLElement>('[data-front] [data-look="card"] button:not([tabindex="-1"])');
		if (!control) return;
		event.preventDefault();
		cameFrom = inHand();
		control.focus({ preventScroll: true });
	};

	// Where it stands: clear of the notch, the keyboard, and a bar along the foot of the window.

	/** How near the foot a bar has to end to be along it: a floating one is, and one half-way down a page isn't. */
	const barReach = 96;
	let insets = $state.raw<Insets>({ left: 0, top: 0, right: 0, bottom: 0 });
	let foot = $state(0);
	const lifting = new SpringValue(0, { threshold: 0.1, onframe: () => (foot = lifting.value) });
	onMount(() => {
		let before = '';
		let placed = false;
		const follow = () => {
			const over = element.parentElement!.getBoundingClientRect();
			let lift = 0;
			for (const bar of atBottom ? overlays.bars : []) {
				const at = bar.getBoundingClientRect();
				if (at.height > 0 && over.bottom - at.bottom <= barReach) lift = Math.max(lift, over.bottom - at.top);
			}
			const { top, bottom } = keyboardTaken();
			const now = [over.left, over.top, over.right, over.bottom, window.innerWidth, window.innerHeight, top, bottom, lift, atBottom].join();
			if (now === before) return;
			before = now;
			insets = insetsWithin(windowInsets(), windowEdges(over));
			const to = Math.max(insets.bottom, lift);
			if (!placed) lifting.snapTo(to);
			else if (to !== lifting.target) void lifting.animateTo(to, motion.spring('default'));
			placed = true;
		};
		const deaf = onWindowRoom(follow);
		follow();
		// Each frame, since nothing says that a bar has moved.
		let next = requestAnimationFrame(function again() {
			follow();
			next = requestAnimationFrame(again);
		});
		return () => {
			cancelAnimationFrame(next);
			deaf();
			lifting.stop();
		};
	});
</script>

<svelte:window onkeydown={jump} />
<svelte:document
	{@attach () => {
		const look = () => (away = document.hidden);
		look();
		document.addEventListener('visibilitychange', look);
		return () => document.removeEventListener('visibilitychange', look);
	}}
/>

<div
	{...rest}
	bind:this={element}
	class={['toasts', rest.class]}
	data-position={position}
	style={styles(
		{
			'--_along': alignment === 'centre' ? 'center' : alignment,
			padding: atBottom ? `0 ${insets.right}px ${foot}px ${insets.left}px` : `${insets.top}px ${insets.right}px 0 ${insets.left}px`,
		},
		rest.style,
	)}
>
	{#each shown as toast, index (toast)}
		<ToastCard
			{toast}
			depth={places[index]!}
			isFront={toast === front}
			{atBottom}
			gathered={members.has(toast)}
			{travel}
			{size}
			{countdown}
			{dismissIcon}
			{dismissLabel}
			gathering={members.has(toast) && (holding || sent)}
			merge={members.has(toast) ? merge : 0}
			count={toast === front && members.has(toast) && (holding || toast.leftFrom) ? members.size : undefined}
			showDismiss={showDismiss && toast.dismissible}
			canDismissAll={toast === front && canGather}
			gesture={toast === front ? gesture : undefined}
			remaining={() => clocks.remaining(toast)}
			onSize={(width, height) => (size = { width, height })}
			onHover={(over) => (hovered = over)}
			onGone={() => inner.remove(toast)}
			onLosingFocus={giveBack}
			{focusin}
			{focusout}
			onAction={() => {
				toast.onAction?.();
				inner.dismissByHand(toast);
			}}
			onDismiss={() => inner.dismissByHand(toast)}
			onDismissAll={() => sendAway(gatherable())}
		/>
	{/each}
</div>

<style>
	/* All in the one place, each over the last. */
	.toasts {
		position: absolute;
		inset: 0;
		display: grid;
		grid-template: minmax(0, 1fr) / minmax(0, 1fr);
		align-items: end;
		justify-items: var(--_along);
		box-sizing: border-box;
	}
	.toasts[data-position='top'] {
		align-items: start;
	}
</style>
