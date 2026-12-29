<script lang="ts" module>
	import type { HTMLInputAttributes } from 'svelte/elements';
	import type { ScrubberColours, ScrubberSegment, ScrubberSpeeds } from './scrubber.ts';
	import type { ValueRange } from './value-range.ts';

	/**
	 * `class` and `style` go on the whole control. Everything else that isn't named
	 * here (`name`, `aria-label`) goes on the `<input type="range">` it holds.
	 */
	export interface ScrubberProps extends Omit<HTMLInputAttributes, 'children' | 'value' | 'type' | 'min' | 'max' | 'step' | 'size' | 'disabled'> {
		/** Where the playhead is. Bind it, or give it and listen to `onValueChange`. */
		value?: number;
		/** Called with the new value as the timeline moves under the finger, and after it is thrown. */
		onValueChange?: (value: number) => void;
		/** The playhead can't be moved. */
		disabled?: boolean;
		/** The values at its start and its end, as `[0, 1]`. */
		valueRange?: ValueRange;
		/** How many places it comes to rest at between the two ends. With none it can rest anywhere. */
		steps?: number;
		/** The stretches drawn along it. One with a `label` is somewhere the keys and a screen reader can go. */
		segments?: readonly ScrubberSegment[];
		/** Where a line is drawn across it: the hours, say. */
		ticks?: readonly number[];
		/**
		 * How much of the range is across its width: a quarter of it, unless it is
		 * given. It scrolls under a playhead that stays in the middle. With `null` the
		 * whole range is in view, and the playhead moves.
		 */
		visibleSpan?: number | null;
		/** The speeds the finger is given by being pulled off the track, up for slower and down for faster. */
		speeds?: Partial<ScrubberSpeeds>;
		/** What a value is in words, "9:42", for a screen reader. Without it a scrubber is read as a percentage. */
		stateDescription?: (value: number) => string;
		/** Called when it has come to rest: after a drag, a throw, a tap or a key. */
		onValueChangeFinished?: () => void;
		/** The scrubber's colours. Any left out is the theme's. */
		colours?: Partial<ScrubberColours>;
	}
</script>

<script lang="ts">
	import { hapticSurface } from '@kontour-labs/haptics';
	import '../../interaction/press.css';
	import { onMount, untrack } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import { DetentTicker, EndStopLatch } from '../../interaction/detents.ts';
	import { clamp } from '../../interaction/clamp.ts';
	import { focusFromPress } from '../../interaction/press-focus.ts';
	import { animated } from '../../theme/animated.svelte.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { colourValue, styles } from '../../theme/css.ts';
	import { SpringValue } from '../../theme/spring-value.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import { RangeInput, setEarly } from './range-input.ts';
	import { finerTicks, labelOf, playheadReach, rateOf, scrubberColours, speedAt, speedsOf, visibleShare } from './scrubber.ts';
	import { checkRange, fractionOf, plainKey, sliderKeyTarget, valueAt } from './slider.ts';
	import { isRtl, trackDrag } from './track-drag.ts';
	import { throwFriction, throwIt, throwLength, Velocity } from './velocity.ts';

	const theme = useTheme();
	const motion = useMotion();
	const uid = $props.id();

	let {
		value = $bindable(0),
		onValueChange,
		disabled = false,
		valueRange = [0, 1],
		steps = 0,
		segments = [],
		ticks = [],
		visibleSpan = (valueRange[1] - valueRange[0]) * visibleShare,
		speeds = {},
		stateDescription,
		onValueChangeFinished,
		colours,
		id = uid,
		class: className,
		style,
		onkeydown,
		...rest
	}: ScrubberProps = $props();

	/** How far a finger goes before it is a drag and not a tap, in pixels. */
	const slop = { mouse: 2, touch: 6 };
	/** A throw slower than this, in pixels a second, only comes to rest. */
	const slowestThrow = 50;

	const early = untrack(() => setEarly(id ?? uid));
	if (early !== undefined) value = untrack(() => stepped(early));
	const initial = untrack(() => value);
	onMount(() => {
		if (early !== undefined) onValueChange?.(value);
	});

	$effect.pre(() => checkRange('Scrubber', valueRange));
	untrack(() => checkRange('Scrubber', valueRange));

	const range = $derived(valueRange[1] - valueRange[0]);
	const span = $derived(visibleSpan !== null && visibleSpan > 0 && visibleSpan < range ? visibleSpan : undefined);
	const scrolls = $derived(span !== undefined);
	const all = $derived(speedsOf(speeds, theme.strings));
	const pulls = $derived(all.slower.length > 0 || all.faster.length > 0);
	const ordered = $derived(segments.filter((it) => it.end >= it.start).sort((a, b) => a.start - b.start));
	const boundaries = $derived([...new Set(ordered.flatMap((it) => [it.start, it.end]))].sort((a, b) => a - b));
	const labelled = $derived(ordered.filter((it) => it.label !== undefined));

	const ticker = new DetentTicker();
	const speedTicker = new DetentTicker({ intent: 'dragThreshold', back: 'dragThresholdBack' });
	const endStop = new EndStopLatch();
	const velocity = new Velocity();

	let width = $state(0);
	let fingerDown = $state(false);
	/** Which speed the finger is at: 0 its own, 1 and up slower, -1 and down faster. */
	let tier = $state(0);
	/** Let go of while it was slowed, which is putting it down exactly and not throwing it. */
	let slowed = false;
	const zoom = animated(
		() => rateOf(all, tier),
		() => motion.spring('snappy'),
	);

	// What is drawn goes on its own while it moves: between the steps that are
	// reported, and after the last of them until it is at rest.
	let moving = $state(false);
	/** The finger that has it, where all of it is in view. */
	let finger: number | undefined;
	let shown = $state(0);
	const at = $derived(moving ? shown : value);
	/** On its way from one value to another, 0 to 1, so that near enough is the same in any units. */
	const glide = new SpringValue(0, { threshold: 0.001, onframe: () => glided() });
	let [gone, aim] = [0, 0];
	let finishes = false;
	let stopThrow: (() => void) | undefined;
	$effect(() => () => {
		glide.stop();
		stopThrow?.();
	});

	const within = (it: number) => clamp(it, valueRange[0], valueRange[1]);

	function stepped(it: number, up = false): number {
		const [low, high] = valueRange;
		if (steps <= 0 || low === high) return within(it);
		const along = fractionOf(it, valueRange) * (steps + 1);
		return valueAt(valueRange, (up ? Math.ceil(along - 1e-4) : Math.round(along)) / (steps + 1));
	}

	const boundaryIndex = (it: number) => boundaries.filter((edge) => it >= edge).length;
	/** How much of the range a pixel is, now. */
	const perPx = () => ((span ?? range) * zoom.value) / Math.max(1, scrolls ? width : width - playheadReach * 2);

	function change(next: number, tell = true) {
		if (next === value) return;
		value = next;
		if (tell) input.say('input', next);
		onValueChange?.(next);
	}

	function finish(tell = true) {
		if (tell) input.say('change', value);
		onValueChangeFinished?.();
	}

	/** Takes hold of what is drawn, wherever it has got to. Answers whether it was moving. */
	function hold(): boolean {
		const was = moving;
		glide.stop();
		stopThrow?.();
		stopThrow = undefined;
		shown = at;
		moving = true;
		return was;
	}

	function atRest() {
		moving = false;
		// It may have come to rest under a finger that is still down.
		if (finger === undefined) {
			ticker.reset();
			endStop.clear();
		}
		if (finishes) finish();
	}

	function glided() {
		shown = within(gone + (aim - gone) * glide.value);
		if (scrolls) ticker.at(boundaryIndex(shown));
	}

	/** Says a value at once, and takes what is drawn there after it. */
	async function goTo(to: number, thenFinish = true) {
		if (glide.running && aim === to) {
			finishes ||= thenFinish;
			return;
		}
		const speed = glide.running ? glide.velocity * (aim - gone) : 0;
		hold();
		change(to);
		finishes = thenFinish;
		if (shown !== to && !(motion.reduceMotion && scrolls)) {
			[gone, aim] = [shown, to];
			ticker.reset();
			glide.snapTo(0);
			if (!(await glide.animateTo(1, motion.spring('snappy'), { velocity: speed / (to - gone) }))) return;
		}
		atRest();
	}

	/** Moves the timeline by so much, saying each step it comes to. `false` at an end. */
	function scrollTo(wanted: number): boolean {
		const next = within(wanted);
		endStop.at(range === 0 ? 0 : (wanted - valueRange[0]) / range);
		if (next !== shown) {
			shown = next;
			ticker.at(boundaryIndex(next));
			change(stepped(next));
		}
		return next === wanted;
	}

	function letGo(speed: number) {
		const from = shown;
		const per = perPx();
		let thrown = Math.abs(speed) < slowestThrow ? 0 : speed;
		if (thrown && steps > 0) {
			// Onto the step nearest to where it would have stopped, by the same friction.
			thrown = ((stepped(from + throwLength(thrown, throwFriction) * per) - from) / per) * throwFriction;
		}
		if (!thrown) return void goTo(stepped(from));
		stopThrow = throwIt({
			velocity: thrown,
			friction: throwFriction,
			threshold: 0.5,
			onframe: (gone) => scrollTo(from + gone * per),
			onend: () => {
				stopThrow = undefined;
				void goTo(stepped(shown));
			},
		});
	}

	function valueUnder(x: number, box: DOMRect, rtl: boolean): number {
		const from = x - (box.left + box.width / 2);
		return within(at + (rtl ? -from : from) * perPx());
	}

	/** Which speed the finger is at, from where it is. Before the drag hears of it, so that a move goes at its own speed. */
	const pull: Attachment<HTMLElement> = (element) => {
		let finger: number | undefined;
		const down = (event: PointerEvent) => {
			if (disabled || event.button !== 0 || finger !== undefined) return;
			finger = event.pointerId;
			fingerDown = true;
			slowed = false;
			tier = 0;
			speedTicker.reset();
			speedTicker.at(0);
		};
		const move = (event: PointerEvent) => {
			if (event.pointerId !== finger || !pulls) return;
			const box = element.getBoundingClientRect();
			const next = speedAt(all, tier, box.top - event.clientY, event.clientY - box.bottom);
			if (next === tier) return;
			tier = next;
			speedTicker.at(Math.abs(next));
		};
		const up = (event: PointerEvent) => {
			if (event.pointerId !== finger) return;
			finger = undefined;
			slowed = tier !== 0;
			tier = 0;
			fingerDown = false;
		};
		element.addEventListener('pointerdown', down, true);
		element.addEventListener('pointermove', move, true);
		element.addEventListener('pointerup', up, true);
		element.addEventListener('pointercancel', up, true);
		return () => {
			element.removeEventListener('pointerdown', down, true);
			element.removeEventListener('pointermove', move, true);
			element.removeEventListener('pointerup', up, true);
			element.removeEventListener('pointercancel', up, true);
		};
	};

	/**
	 * The timeline under the finger. Sideways is always its own, and so is the way
	 * that slows it or speeds it up; the page is scrolled the other way from here as
	 * from anywhere. Which it is has to be said at the finger's first movement:
	 * after that the browser has begun to scroll and doesn't ask again.
	 */
	const scroll: Attachment<HTMLElement> = (element) => {
		let finger: { id: number; x: number; y: number; mouse: boolean; dragging: boolean; caught: boolean; rtl: boolean } | undefined;
		let owned: boolean | undefined;
		let touched = { x: 0, y: 0 };
		const ours = (dx: number, dy: number) => Math.abs(dx) >= Math.abs(dy) || (dy < 0 ? all.slower.length > 0 : all.faster.length > 0);

		const touchStart = (event: TouchEvent) => {
			const touch = event.touches[0]!;
			if (event.touches.length > 1) return;
			owned = undefined;
			touched = { x: touch.clientX, y: touch.clientY };
		};
		const touchMove = (event: TouchEvent) => {
			if (disabled) return;
			const touch = event.touches[0]!;
			const [dx, dy] = [touch.clientX - touched.x, touch.clientY - touched.y];
			if (dx || dy) owned ??= ours(dx, dy);
			if (owned && event.cancelable) event.preventDefault();
		};
		const refuse = (event: MouseEvent) => {
			if (!disabled && event.button === 0) event.preventDefault();
		};
		const down = (event: PointerEvent) => {
			if (disabled || event.button !== 0 || finger) return;
			finger = {
				id: event.pointerId,
				x: event.clientX,
				y: event.clientY,
				mouse: event.pointerType === 'mouse',
				dragging: false,
				// A finger put down on a throw stops it.
				caught: moving,
				rtl: isRtl(element),
			};
			velocity.reset();
			velocity.add(event.clientX, event.timeStamp);
			if (moving) hold();
			element.setPointerCapture(event.pointerId);
			focusFromPress(input.element);
		};
		const move = (event: PointerEvent) => {
			if (event.pointerId !== finger?.id) return;
			velocity.add(event.clientX, event.timeStamp);
			if (!finger.dragging) {
				const [dx, dy] = [event.clientX - finger.x, event.clientY - finger.y];
				const enough = finger.caught ? 0 : finger.mouse ? slop.mouse : slop.touch;
				// A mouse has no page to scroll, so it waits to go sideways.
				if (finger.mouse ? Math.abs(dx) <= enough : Math.hypot(dx, dy) <= enough || !ours(dx, dy)) return;
				finger.dragging = true;
				finger.x += Math.sign(dx) * Math.min(Math.abs(dx), enough);
				if (!finger.caught) {
					hold();
					ticker.reset();
					ticker.at(boundaryIndex(shown));
					endStop.arm();
				}
			}
			const by = event.clientX - finger.x;
			finger.x = event.clientX;
			if (by) scrollTo(shown + (finger.rtl ? by : -by) * perPx());
		};
		const up = (event: PointerEvent) => {
			if (event.pointerId !== finger?.id) return;
			const { dragging, caught, rtl } = finger;
			finger = undefined;
			if (dragging) {
				const speed = event.type === 'pointerup' && !slowed ? velocity.at(event.timeStamp) : 0;
				letGo(rtl ? speed : -speed);
			} else if (caught) {
				letGo(0);
			} else if (event.type === 'pointerup') {
				void goTo(stepped(valueUnder(event.clientX, element.getBoundingClientRect(), rtl)));
			}
		};

		let wheeling: ReturnType<typeof setTimeout> | undefined;
		const wheel = (event: WheelEvent) => {
			const sideways = event.shiftKey && !event.deltaX ? event.deltaY : event.deltaX;
			if (disabled || event.ctrlKey || !sideways || (!event.shiftKey && Math.abs(event.deltaY) > Math.abs(sideways))) return;
			event.preventDefault();
			if (!wheeling) {
				hold();
				ticker.reset();
				ticker.at(boundaryIndex(shown));
				endStop.arm();
			}
			const pixels = event.deltaMode === WheelEvent.DOM_DELTA_PIXEL ? sideways : sideways * 16;
			scrollTo(shown + (isRtl(element) ? -pixels : pixels) * perPx());
			clearTimeout(wheeling);
			// A wheel never says that it has stopped.
			wheeling = setTimeout(() => {
				wheeling = undefined;
				if (!finger) letGo(0);
			}, 150);
		};

		element.addEventListener('touchstart', touchStart, { passive: true });
		element.addEventListener('touchmove', touchMove, { passive: false });
		element.addEventListener('mousedown', refuse);
		element.addEventListener('pointerdown', down);
		element.addEventListener('pointermove', move);
		element.addEventListener('pointerup', up);
		element.addEventListener('pointercancel', up);
		element.addEventListener('wheel', wheel, { passive: false });
		return () => {
			clearTimeout(wheeling);
			element.removeEventListener('touchstart', touchStart);
			element.removeEventListener('touchmove', touchMove);
			element.removeEventListener('mousedown', refuse);
			element.removeEventListener('pointerdown', down);
			element.removeEventListener('pointermove', move);
			element.removeEventListener('pointerup', up);
			element.removeEventListener('pointercancel', up);
			element.removeEventListener('wheel', wheel);
		};
	};

	/** The whole of it in view: a slider's drag, which sets it where the finger lands. */
	let raw = 0;
	const fit = trackDrag({
		inset: playheadReach,
		disabled: () => disabled,
		focus: () => input.element,
		start(id, along) {
			if (finger !== undefined) return false;
			finger = id;
			endStop.arm();
			raw = valueAt(valueRange, clamp(along));
			void goTo(stepped(raw), false);
			ticker.reset();
			ticker.at(boundaryIndex(raw));
			return;
		},
		move(id, by) {
			if (id !== finger) return;
			if (glide.running) hold();
			moving = true;
			const wanted = raw + by * range * zoom.value;
			raw = within(wanted);
			shown = raw;
			endStop.at(range === 0 ? 0 : (wanted - valueRange[0]) / range);
			ticker.at(boundaryIndex(raw));
			change(stepped(raw));
		},
		end(id) {
			if (id !== finger) return;
			finger = undefined;
			void goTo(stepped(raw));
		},
	});

	function nextSegment(from: number): number | undefined {
		return labelled.find((it) => it.start > from + range * 1e-6)?.start;
	}
	function previousSegment(from: number): number | undefined {
		const here = labelled.findLast((it) => from >= it.start && from <= it.end);
		if (here && from > here.start + range * 1e-6) return here.start;
		return labelled.findLast((it) => it.start < from - range * 1e-6)?.start;
	}
	function go(to: number | undefined) {
		if (to !== undefined && !disabled) void goTo(stepped(to, true));
	}

	const key: typeof onkeydown = (event) => {
		onkeydown?.(event);
		if (disabled || event.defaultPrevented || !plainKey(event)) return;
		const rtl = isRtl(event.currentTarget);
		const page = event.key === 'PageDown' || event.key === 'PageUp';
		if (page && labelled.length) {
			event.preventDefault();
			return go(event.key === 'PageDown' ? nextSegment(value) : previousSegment(value));
		}
		// Along a timeline a page down is later, where on a slider it is less.
		const named = event.key === 'PageDown' ? 'PageUp' : event.key === 'PageUp' ? 'PageDown' : event.key;
		const next = sliderKeyTarget(named, value, valueRange, valueRange, steps, rtl);
		if (next === undefined) return;
		event.preventDefault();
		void goTo(stepped(next));
	};

	const input = new RangeInput(
		(next) => {
			hold();
			change(stepped(next), false);
			moving = false;
			finish(false);
		},
		() => (fingerDown ? value : undefined),
	);
	$effect(() => {
		void [valueRange, steps, scrolls];
		input.hold(value);
	});

	const words = $derived.by(() => {
		const said = stateDescription?.(value);
		const inside = segments.findLast((it) => it.label !== undefined && value >= it.start && value <= it.end)?.label;
		if (said !== undefined && inside !== undefined) return theme.strings.sentences([said, inside]);
		return said ?? inside ?? theme.formats.percent(fractionOf(value, valueRange));
	});

	// Where the range starts and ends, as shares of the width: of the control's
	// where it scrolls, and of the track's where all of it is in view.
	const drawnZoom = $derived(scrolls ? zoom.value : Math.min(1, zoom.value));
	const run = $derived.by(() => {
		if (span !== undefined) {
			const across = span * drawnZoom;
			return { start: 0.5 + (valueRange[0] - at) / across, length: range / across };
		}
		return { start: fractionOf(at, valueRange) * (1 - 1 / drawnZoom), length: 1 / drawnZoom };
	});
	const head = $derived(scrolls ? 0.5 : fractionOf(at, valueRange));

	/** How gone the edge is, 0 to 1: as far as the timeline goes on past it. Before it has been measured, all or nothing. */
	const fade = (past: number) => (scrolls || drawnZoom < 1 ? (width ? clamp((past * width) / 24) : past > 0 ? 1 : 0) : 0);
	const fades = $derived([fade(-run.start), fade(run.start + run.length - 1)]);

	const slowest = $derived(all.slower.at(-1)?.rate ?? 1);
	const barHeight = $derived(12 + 12 * (slowest >= 1 ? 0 : clamp((1 - Math.min(1, zoom.value)) / (1 - slowest))));
	const marks = $derived(ticks.filter((it) => it >= valueRange[0] && it <= valueRange[1]));
	const finer = $derived(finerTicks(marks, all.slower.map((it) => it.rate), zoom.value));
	const placed = (it: number) => (range === 0 ? 0 : ((it - valueRange[0]) / range) * 100);

	const speedLabel = $derived(fingerDown ? labelOf(all, tier) : undefined);
	let labelWidth = $state(0);
	const labelStart = $derived.by(() => {
		const centre = scrolls ? width / 2 : playheadReach + (width - playheadReach * 2) * head;
		return clamp(centre - labelWidth / 2, 0, Math.max(0, width - labelWidth));
	});
</script>

<!--
@component
Goes through a recording: a timeline to drag, throw and slow down.

```svelte
<Scrubber
	bind:value={at}
	valueRange={[0, ride.seconds]}
	segments={ride.runs.map((it) => ({ start: it.start, end: it.end, label: it.name }))}
	aria-label="Replay"
	stateDescription={clock}
/>
```
-->
{#key scrolls}
	<div
		class={['scrubber', { fits: !scrolls }, className]}
		data-held={fingerDown ? '' : undefined}
		data-disabled={disabled ? '' : undefined}
		style={styles(scrubberColours(colours), style)}
		bind:clientWidth={width}
		{@attach pull}
		{@attach scrolls ? scroll : fit}
		{@attach scrolls ? undefined : hapticSurface}
	>
		<span class="band">
			<span
				class={['ground', { before: scrolls && run.start <= 0, after: scrolls && run.start + run.length >= 1 }]}
				style:inset-inline-start="{scrolls ? run.start * 100 : 0}%"
				style:width="{scrolls ? run.length * 100 : 100}%"
			></span>
		</span>
		<span class="contents" style:--_fade-before={fades[0]} style:--_fade-after={fades[1]}>
			<span class="band">
				<span class="run" style:inset-inline-start="{run.start * 100}%" style:width="{run.length * 100}%">
					{#each marks as mark, i (i)}
						<span class="tick" style:inset-inline-start="{placed(mark)}%"></span>
					{/each}
					{#each finer as mark, i (i)}
						{#each ['top', 'bottom'] as side (side)}
							<span
								class={['tick', 'finer', side]}
								style:inset-inline-start="{placed(mark.at)}%"
								style:height="calc((100% - {barHeight}px) / 2 * {mark.length})"
								style:opacity={mark.alpha}
							></span>
						{/each}
					{/each}
					{#each ordered as segment, i (i)}
						<span
							class="segment"
							style:inset-inline-start="calc({placed(segment.start)}% + 1px)"
							style:width="max(0px, calc({placed(segment.end) - placed(segment.start)}% - 2px))"
							style:height="{barHeight}px"
							style:--_own={colourValue(segment.colour)}
						></span>
					{/each}
				</span>
			</span>
		</span>
		<span class="band open">
			<span class="head ring" style:inset-inline-start="{head * 100}%"></span>
			<span class="head" style:inset-inline-start="{head * 100}%"></span>
		</span>
		{#if speedLabel}
			<span class="speed k-type-label-small" aria-hidden="true" bind:offsetWidth={labelWidth} style:inset-inline-start="{labelStart}px">{speedLabel}</span>
		{/if}
		<input
			aria-valuetext={words}
			{...rest}
			type="range"
			class="input"
			min={valueRange[0]}
			max={valueRange[1]}
			step={steps > 0 && range !== 0 ? range / (steps + 1) : 'any'}
			{id}
			{disabled}
			defaultValue={initial}
			onkeydown={key}
			{@attach input.attach}
		/>
		{#if labelled.length}
			<!-- For a screen reader on a phone, which has no page keys. The keyboard has, so they are no stop of its. -->
			<button type="button" class="unseen" tabindex="-1" {disabled} onclick={() => go(previousSegment(value))}>{theme.strings.previousSegment}</button>
			<button type="button" class="unseen" tabindex="-1" {disabled} onclick={() => go(nextSegment(value))}>{theme.strings.nextSegment}</button>
		{/if}
		<span class="unseen" aria-live="polite">{speedLabel ?? ''}</span>
	</div>
{/key}

<style>
	.scrubber {
		--_track: var(--k-colour-surface-sunken);
		--_segment: var(--k-colour-accent-solid);
		--_tick: color-mix(in srgb, var(--k-colour-content-subtle) calc(var(--k-high-contrast) * 100%), var(--k-colour-outline));
		--_playhead: var(--k-colour-content);
		--_playhead-ring: var(--k-colour-surface);
		--_track-disabled: var(--k-colour-surface-sunken);
		--_segment-disabled: var(--k-colour-content-disabled);
		--_playhead-disabled: var(--k-colour-content-disabled);
		--_edge: var(--k-colour-outline);

		--_track-now: var(--_track);
		--_tick-now: var(--_tick);
		--_playhead-now: var(--_playhead);

		position: relative;
		isolation: isolate;
		flex-shrink: 0;
		box-sizing: border-box;
		width: 100%;
		min-width: 0;
		height: 44px;
		/* Up and down is the page's until a finger's first movement says otherwise. */
		touch-action: pan-y;
		user-select: none;
		-webkit-user-select: none;
		-webkit-tap-highlight-color: transparent;
		cursor: grab;
	}
	.scrubber[data-held] {
		cursor: grabbing;
	}
	.fits {
		touch-action: none;
	}
	.scrubber[data-disabled] {
		cursor: default;
		--_track-now: var(--_track-disabled);
		--_tick-now: var(--_segment-disabled);
		--_playhead-now: var(--_playhead-disabled);
		--_edge: var(--_segment-disabled);
	}
	.scrubber:has(.input:focus-visible:not([data-k-press-focus])) {
		border-radius: var(--k-shape-small);
		corner-shape: var(--k-corner-shape);
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}

	.band,
	.contents {
		position: absolute;
		inset: 0;
		pointer-events: none;
	}
	.band {
		overflow: clip;
	}
	.band.open {
		overflow: visible;
	}
	/* Half the playhead at each end, so that it is whole at both. */
	.fits .band {
		inset-inline: 6px;
	}

	.ground {
		position: absolute;
		inset-block: 0;
		box-sizing: border-box;
		border: calc(var(--k-high-contrast) * var(--k-sizing-border-width)) solid var(--_edge);
		border-radius: var(--k-shape-small);
		corner-shape: var(--k-corner-shape);
		background-color: var(--_track-now);
	}
	/* It goes on past that edge, so it has no corner there. */
	.ground.before {
		border-inline-start-width: 0;
		border-start-start-radius: 0;
		border-end-start-radius: 0;
	}
	.ground.after {
		border-inline-end-width: 0;
		border-start-end-radius: 0;
		border-end-end-radius: 0;
	}

	.contents {
		--_width: min(24px, 40%);
		--_towards: calc(90deg * var(--k-direction, 1));
		/* More contrast is for seeing where things end, so nothing fades out then. */
		mask-image: linear-gradient(
			var(--_towards),
			rgb(0 0 0 / max(var(--k-high-contrast), 1 - var(--_fade-before))) 0,
			#000 var(--_width),
			#000 calc(100% - var(--_width)),
			rgb(0 0 0 / max(var(--k-high-contrast), 1 - var(--_fade-after))) 100%
		);
	}

	.run {
		position: absolute;
		inset-block: 0;
		overflow: clip;
	}
	.tick {
		position: absolute;
		inset-block: 0;
		width: var(--k-sizing-border-width);
		margin-inline-start: calc(var(--k-sizing-border-width) / -2);
		background-color: var(--_tick-now);
	}
	.finer.top {
		inset-block-end: auto;
	}
	.finer.bottom {
		inset-block-start: auto;
	}
	.segment {
		position: absolute;
		inset-block-start: 50%;
		translate: 0 -50%;
		border-radius: 999px;
		background-color: var(--_own, var(--_segment));
	}
	[data-disabled] .segment {
		background-color: var(--_segment-disabled);
	}

	.head {
		--_grow: 0px;
		--_ink: var(--_playhead-now);
		position: absolute;
		inset-block: 0;
		width: calc(12px + var(--_grow) * 2);
		margin-inline-start: calc(-6px - var(--_grow));
		background: linear-gradient(var(--_ink), var(--_ink)) center / calc(2px + var(--_grow) * 2) 100% no-repeat;
	}
	.head::before,
	.head::after {
		content: '';
		position: absolute;
		inset-inline: 0;
		height: calc(4px + var(--_grow) * 2);
		border-radius: 999px;
		background-color: var(--_ink);
	}
	.head::before {
		inset-block-start: calc(var(--_grow) * -1);
	}
	.head::after {
		inset-block-end: calc(var(--_grow) * -1);
	}
	.head.ring {
		--_grow: var(--k-sizing-border-width);
		--_ink: var(--_playhead-ring);
	}

	.speed {
		position: absolute;
		inset-block-end: calc(100% + var(--k-spacing-xxs));
		color: var(--k-colour-content-muted);
		white-space: nowrap;
		pointer-events: none;
	}

	.input {
		position: absolute;
		inset: 0;
		width: 100%;
		height: 100%;
		margin: 0;
		opacity: 0;
		cursor: inherit;
		touch-action: inherit;
	}

	.unseen {
		position: absolute;
		width: 1px;
		height: 1px;
		margin: 0;
		padding: 0;
		border: 0;
		overflow: hidden;
		clip-path: inset(50%);
		white-space: nowrap;
	}

	/* With no script nothing would move it, so the browser's own slider is shown in its place. */
	@media (scripting: none) {
		.input {
			opacity: 1;
			accent-color: var(--_playhead-now);
		}
		.band,
		button.unseen {
			display: none;
		}
	}
</style>
