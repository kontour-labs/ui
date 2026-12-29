<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { SliderColours } from './slider.ts';
	import type { ValueRange } from './value-range.ts';

	/**
	 * `class`, `style` and everything that isn't named here go on the group that
	 * holds the two thumbs, so its `aria-label` is what the range is of.
	 */
	export interface RangeSliderProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** Both ends of what is chosen. Bind it, or give it and listen to `onValueChange`. */
		value?: ValueRange;
		/** Called with both ends as the reader changes either, many times in a drag. */
		onValueChange?: (value: ValueRange) => void;
		/** Neither thumb moves. */
		disabled?: boolean;
		/** The values at the start and the end of the track, as `[0, 1]`. */
		valueRange?: ValueRange;
		/** The least there can be between the two. A thumb that gets this close pushes the other along. */
		minDistance?: number;
		/** How many places it stops at between the two ends. With none it can stop anywhere. */
		steps?: number;
		/** Smaller marks between each two steps. They are only marks: a thumb doesn't stop at them. */
		minorTicks?: number;
		/** Whether the steps are marked on the track. */
		showTicks?: boolean;
		/** What the first thumb is called. */
		startLabel?: string;
		/** What the second thumb is called. */
		endLabel?: string;
		/** The range in words, "9:00 to 17:00", for a screen reader. Both thumbs say it. */
		stateDescription?: (value: ValueRange) => string;
		/** What is shown over a thumb while it is held. */
		valueLabel?: (value: number) => string;
		/** Called when the last finger lets go, or after a key. */
		onValueChangeFinished?: () => void;
		/** What the start is called in a form. */
		startName?: string;
		/** What the end is called in a form. */
		endName?: string;
		/** The slider's colours. Any left out is the theme's. */
		colours?: Partial<SliderColours>;
	}
</script>

<script lang="ts">
	import { hapticSurface } from '@kontour-labs/haptics';
	import './slider.css';
	import { onMount, untrack } from 'svelte';
	import { boundaryHysteresis, DetentTicker, DragTexture, EndStopLatch, stickyStep } from '../../interaction/detents.ts';
	import { clamp } from '../../interaction/clamp.ts';
	import { focusFromPress } from '../../interaction/press-focus.ts';
	import { followBand, RubberBand } from '../../interaction/rubber-band.svelte.ts';
	import { animated } from '../../theme/animated.svelte.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { styles } from '../../theme/css.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import { LabelLinger } from './label-linger.svelte.ts';
	import { RangeInput, setEarly } from './range-input.ts';
	import { checkRange, detentPull, endStopTravel, fractionOf, plainKey, rangeGap, sliderColours, sliderKeyTarget, snapFraction, snapValue, thumbAspect, trackInset, valueAt } from './slider.ts';
	import SliderThumb from './SliderThumb.svelte';
	import SliderTicks from './SliderTicks.svelte';
	import SliderValueLabel from './SliderValueLabel.svelte';
	import { ThumbGrip } from './thumb-grip.svelte.ts';
	import { isRtl, trackDrag } from './track-drag.ts';

	const theme = useTheme();
	const motion = useMotion();
	const uid = $props.id();

	let {
		value = $bindable([0, 1]),
		onValueChange,
		disabled = false,
		valueRange = [0, 1],
		minDistance = 0,
		steps = 0,
		minorTicks = 0,
		showTicks = steps > 0,
		startLabel = theme.strings.rangeStart,
		endLabel = theme.strings.rangeEnd,
		stateDescription,
		valueLabel,
		onValueChangeFinished,
		startName,
		endName,
		colours,
		class: className,
		style,
		...rest
	}: RangeSliderProps = $props();

	/** Two thumbs this near are as good as touching. */
	const contact = 1e-4;
	/** A press on both thumbs, and this evenly between them, is for whichever way it then goes. */
	const between = 0.01;
	/** Between two labels that would otherwise overlap. */
	const labelsApart = 8;

	const early = untrack(() => [setEarly(`${uid}-start`), setEarly(`${uid}-end`)] as const);
	const moved = early.some((it) => it !== undefined);
	if (moved) {
		value = untrack(() => {
			const start = snapValue(valueRange, steps, early[0] ?? value[0]);
			return [start, Math.max(start, snapValue(valueRange, steps, early[1] ?? value[1]))];
		});
	}
	const initial = untrack(() => value);
	let live = $state(false);
	onMount(() => {
		live = true;
		if (moved) onValueChange?.(value);
	});

	$effect.pre(() => checkRange('RangeSlider', valueRange));
	untrack(() => checkRange('RangeSlider', valueRange));

	const span = $derived(valueRange[1] - valueRange[0]);
	const gap = $derived(rangeGap(minDistance, valueRange, steps));
	const gapFraction = $derived(span === 0 ? 0 : gap / span);
	const detented = $derived(steps > 0 && !motion.reduceMotion);

	/** One of the two, 0 the start and 1 the end, and the finger that may have it. */
	class RangeThumb {
		held = $state(false);
		/** Whether its finger has moved since. */
		carrying = $state(false);
		/** Where the finger has got to, kept where this thumb can go, and what it is owed past that. */
		drag = $state(0);
		over = 0;

		readonly which: 0 | 1;
		readonly input: RangeInput;
		readonly #moving: { readonly value: number };
		readonly #hand: ThumbGrip;
		readonly #label: { readonly value: number };
		readonly ticker = new DetentTicker();
		readonly texture = new DragTexture();
		readonly wall = new EndStopLatch();
		readonly band = new RubberBand();
		readonly linger = new LabelLinger(() => this.held);

		constructor(which: 0 | 1) {
			this.which = which;
			this.input = new RangeInput((next) => {
				set(this, next, false);
				finish(this, false);
			});
			// Here and not beside the rest, because they ask at once for a thumb that knows which it is.
			this.#moving = animated(
				() => this.target,
				() => (this.carrying && !detented ? null : motion.spring('snappy')),
			);
			this.#hand = new ThumbGrip(() => this.held, motion);
			this.#label = animated(
				() => (valueLabel && (this.held || this.linger.lingering) ? 1 : 0),
				() => motion.spring('snappy'),
			);
		}

		readonly fraction = $derived.by(() => fractionOf(value[this.which], valueRange));
		readonly target = $derived.by(() => (detented && this.carrying ? this.fraction + (this.drag - this.fraction) * detentPull : this.fraction));
		readonly eased = $derived.by(() => (this.carrying && !detented ? this.fraction : clamp(this.#moving.value)));
		/** How far off the finger is, as a share of the track. */
		readonly reach = $derived.by(() => (this.carrying ? this.drag : this.target) - this.eased);
		readonly scale = $derived.by(() => 1 + 0.25 * this.#hand.value);
		readonly aspect = $derived.by(() => 1 + (thumbAspect - 1) * this.#hand.value);
		readonly shown = $derived.by(() => (valueLabel ? this.#label.value : 0));
		labelWidth = $state(0);

		/** Pushed into the end of the track. */
		meets(share: number) {
			this.#hand.meets(share);
		}

		/** Where a finger or a key may put it. */
		readonly bounds = $derived.by((): ValueRange =>
			this.which === 0
				? [valueRange[0], Math.max(valueRange[0], valueRange[1] - gap)]
				: [Math.min(valueRange[1], valueRange[0] + gap), valueRange[1]],
		);
	}

	const start = new RangeThumb(0);
	const end = new RangeThumb(1);
	const thumbs = [start, end] as const;
	const bump = new EndStopLatch('bump');
	const otherOf = (thumb: RangeThumb) => (thumb === start ? end : start);

	interface Finger {
		press: number;
		thumb?: RangeThumb;
		moved: boolean;
	}
	const fingers = new Map<number, Finger>();
	/** What was last said in this gesture, so that a thumb pushed along stays where it was pushed to. */
	let emitted: ValueRange | undefined;

	let width = $state(0);
	let rtl = $state(false);

	// A thumb that is pushed goes with the one pushing it, at the least distance
	// and leaning the same way, as if the two were one.
	const pusher = $derived(start.held && !end.held ? start : end.held && !start.held ? end : undefined);
	const pushing = $derived(pusher !== undefined && end.fraction - start.fraction <= gapFraction + contact);
	const drawn = $derived([
		pushing && pusher === end ? clamp(Math.min(start.eased, end.eased - gapFraction)) : start.eased,
		pushing && pusher === start ? clamp(Math.max(end.eased, start.eased + gapFraction)) : end.eased,
	] as const);
	const track = $derived(Math.max(0, width - trackInset * 2));
	const nudge = $derived.by(() => {
		if (start.shown <= 0 || end.shown <= 0) return 0;
		return Math.max(0, (start.labelWidth + end.labelWidth) / 2 + labelsApart - (drawn[1] - drawn[0]) * track) / 2;
	});

	function change(next: ValueRange, tell = true) {
		emitted = next;
		const last = value;
		if (next[0] === last[0] && next[1] === last[1]) return;
		value = next;
		if (tell) for (const { which, input } of thumbs) if (next[which] !== last[which]) input.say('input', next[which]);
		onValueChange?.(next);
	}

	function finish(thumb: RangeThumb, tell = true) {
		if (tell) thumb.input.say('change', value[thumb.which]);
		onValueChangeFinished?.();
	}

	/** The nearest value to `at`, keeping to the step a finger is already on until it is clear of it. */
	function snapHeld(thumb: RangeThumb, at: number, length: number): number {
		if (steps <= 0 || span === 0 || !thumb.carrying) return snapFraction(valueRange, steps, at);
		const count = steps + 1;
		const on = Math.round(fractionOf((emitted ?? value)[thumb.which], valueRange) * count);
		return valueAt(valueRange, stickyStep(at, on, count, (boundaryHysteresis / length) * count) / count);
	}

	function tick(thumb: RangeThumb, next: number) {
		if (steps <= 0 || span === 0) return;
		if (!thumb.carrying) thumb.ticker.reset();
		thumb.ticker.at(Math.round(fractionOf(next, valueRange) * (steps + 1)));
	}

	/** Puts one thumb at `next`, and pushes the other out of its way unless a finger has it. */
	function put(thumb: RangeThumb, next: number, tell = true) {
		tick(thumb, next);
		const now = emitted ?? value;
		const [low, high] = valueRange;
		if (thumb === start) {
			const at = clamp(next, low, Math.max(low, (end.held ? now[1] : high) - gap));
			change([at, end.held ? now[1] : Math.min(high, Math.max(now[1], at + gap))], tell);
		} else {
			const at = clamp(next, Math.min(high, (start.held ? now[0] : low) + gap), high);
			change([start.held ? now[0] : Math.max(low, Math.min(now[0], at - gap)), at], tell);
		}
	}

	/** A key, or a screen reader. */
	function set(thumb: RangeThumb, next: number, tell = true) {
		if (!fingers.size) emitted = undefined;
		put(thumb, snapValue(valueRange, steps, clamp(next, ...thumb.bounds)), tell);
		if (!fingers.size) emitted = undefined;
		otherOf(thumb).linger.lapse();
		thumb.linger.poke();
	}

	function grab(finger: Finger, thumb: RangeThumb, from: number) {
		finger.thumb = thumb;
		thumb.held = true;
		thumb.carrying = false;
		thumb.drag = from;
		thumb.over = 0;
		thumb.wall.arm();
		if (!otherOf(thumb).held) otherOf(thumb).linger.lapse();
		focusFromPress(thumb.input.element);
	}

	/** Takes up `thumb` and brings it to where the finger landed. */
	function take(finger: Finger, thumb: RangeThumb) {
		grab(finger, thumb, finger.press);
		put(thumb, snapFraction(valueRange, steps, finger.press));
	}

	function release(thumb: RangeThumb) {
		thumb.held = false;
		thumb.carrying = false;
		thumb.over = 0;
	}

	const pastTheTrack = (at: number) => (at > 1 ? at - 1 : at < 0 ? at : 0);

	const drag = trackDrag({
		inset: trackInset,
		disabled: () => disabled,
		start(id, at, length) {
			if (fingers.size >= 2) return false;
			const finger: Finger = { press: clamp(at), moved: false };
			const [first] = fingers.values();
			fingers.set(id, finger);
			if (!first) {
				emitted = undefined;
				// The nearer thumb comes to the finger at once, as a slider's one thumb does.
				const [toStart, toEnd] = [Math.abs(finger.press - start.fraction), Math.abs(finger.press - end.fraction)];
				// Under a finger that is on both, neither has anywhere to come from.
				const either = Math.abs(toStart - toEnd) < between && Math.max(toStart, toEnd) * length <= trackInset;
				if (!either) take(finger, toEnd < toStart || finger.press > end.fraction ? end : start);
				const now = emitted ?? value;
				bump.arm(fractionOf(now[1], valueRange) - fractionOf(now[0], valueRange) - gapFraction <= contact ? 1 : 0);
			} else if (first.thumb && first.moved) {
				take(finger, otherOf(first.thumb));
			} else {
				// Two fingers down before either has moved: the one nearer the start has the start.
				if (first.thumb) release(first.thumb);
				const [low, high] = finger.press < first.press ? [finger, first] : [first, finger];
				grab(low, start, low.press);
				grab(high, end, high.press);
				// Neither pushes the other, so the one that makes room goes first.
				const both = [start, end].map((thumb, i) => () => put(thumb, snapFraction(valueRange, steps, [low, high][i]!.press)));
				if (high.press > fractionOf((emitted ?? value)[1], valueRange)) both.reverse();
				for (const each of both) each();
			}
			return;
		},
		move(id, by, length) {
			const finger = fingers.get(id);
			if (!finger) return;
			finger.moved = true;
			// From where the thumb is, since it could as well have been the other one.
			if (!finger.thumb) grab(finger, by < 0 ? start : end, (by < 0 ? start : end).fraction);
			const thumb = finger.thumb!;
			const other = otherOf(thumb);
			thumb.carrying = true;
			const last = thumb.drag + thumb.over;
			const raw = last + by;
			thumb.drag = thumb === start ? clamp(raw, 0, 1 - gapFraction) : clamp(raw, gapFraction, 1);
			thumb.wall.at(raw);
			// Past the track, what is over is owed until the finger is level again. Short
			// of it, the finger has gone where only the other thumb can.
			const apart = raw - thumb.drag;
			const owed = pastTheTrack(raw) !== 0 || (thumb.over !== 0 && apart !== 0 && apart > 0 === thumb.over > 0);
			thumb.over = owed ? apart : 0;
			if (!motion.reduceMotion) {
				followBand(thumb.band, pastTheTrack(last) * length, pastTheTrack(raw) * length, endStopTravel);
				thumb.meets(thumb.band.offset / endStopTravel);
			}
			if (other.held) {
				// Neither finger pushes the other's thumb, so this one stops against it.
				const against = other.carrying ? other.drag : fractionOf((emitted ?? value)[other.which], valueRange);
				thumb.drag = thumb === start ? clamp(thumb.drag, 0, Math.max(0, against - gapFraction)) : clamp(thumb.drag, Math.min(1, against + gapFraction), 1);
			}
			put(thumb, snapHeld(thumb, thumb.drag, length));
			if (steps <= 0) thumb.texture.at(thumb.drag);
			const now = emitted ?? value;
			bump.touching(fractionOf(now[1], valueRange) - fractionOf(now[0], valueRange) - gapFraction - contact);
		},
		end(id) {
			const finger = fingers.get(id);
			if (!finger) return;
			fingers.delete(id);
			// A press on both that went nowhere is the start's.
			const thumb = finger.thumb ?? start;
			if (!finger.thumb) put(thumb, snapFraction(valueRange, steps, finger.press));
			thumb.ticker.reset();
			if (finger.thumb) {
				thumb.band.release(motion.spring('gentle'));
				thumb.wall.clear();
				thumb.texture.reset();
				release(thumb);
			}
			if (fingers.size) return;
			bump.clear();
			emitted = undefined;
			finish(thumb);
		},
	});

	const key = (event: KeyboardEvent & { currentTarget: HTMLInputElement }, thumb: RangeThumb) => {
		if (disabled || event.defaultPrevented || !plainKey(event)) return;
		rtl = isRtl(event.currentTarget);
		const next = sliderKeyTarget(event.key, value[thumb.which], valueRange, thumb.bounds, steps, rtl);
		if (next === undefined) return;
		event.preventDefault();
		set(thumb, next);
		finish(thumb);
	};

	$effect(() => {
		// Last, and by hand: a browser fits a value to the range it has when it is given it.
		for (const { which, input, bounds } of thumbs) {
			void [bounds, steps];
			input.hold(value[which]);
		}
		rtl = start.input.element ? isRtl(start.input.element) : false;
	});
</script>

<!--
@component
Chooses a stretch of a track, by both of its ends.

```svelte
<RangeSlider
	bind:value={hours}
	valueRange={[0, 24]}
	steps={23}
	minDistance={1}
	aria-label="Depart between"
	stateDescription={([from, to]) => `${from}:00 to ${to}:00`}
/>
```
-->
<div
	role="group"
	aria-disabled={disabled ? true : undefined}
	{...rest}
	class={['k-slider two', className]}
	data-held={start.held || end.held ? '' : undefined}
	data-disabled={disabled ? '' : undefined}
	style={styles(sliderColours(colours), style)}
	bind:clientWidth={width}
	{@attach drag}{@attach hapticSurface}
>
	<span class="k-slider-rail">
		<span class="k-slider-track"></span>
		<span class="k-slider-indicator" style:inset-inline-start="{drawn[0] * 100}%" style:width="{Math.max(0, drawn[1] - drawn[0]) * 100}%"></span>
		{#if showTicks}<SliderTicks {steps} {minorTicks} from={drawn[0]} to={drawn[1]} />{/if}
		{#each thumbs as thumb (thumb.which)}
			<SliderThumb
				which={thumb.which}
				at={drawn[thumb.which]}
				scale={thumb.scale}
				aspect={thumb.aspect}
				reach={(pushing && pusher ? pusher : thumb).reach * track}
				squash={thumb.band.offset}
				raised={thumb === start && pusher === start}
			/>
		{/each}
	</span>
	{#each thumbs as thumb (thumb.which)}
		{#if valueLabel && thumb.shown > 0}
			<SliderValueLabel
				text={valueLabel(value[thumb.which])}
				at={drawn[thumb.which]}
				within={width}
				scale={thumb.scale}
				shown={thumb.shown}
				grows={!motion.reduceMotion}
				{rtl}
				nudge={thumb === start ? -nudge : nudge}
				bind:width={thumb.labelWidth}
			/>
		{/if}
		<input
			type="range"
			class="k-slider-input"
			data-which={thumb.which}
			id="{uid}-{thumb === start ? 'start' : 'end'}"
			name={thumb === start ? startName : endName}
			aria-label={thumb === start ? startLabel : endLabel}
			aria-valuetext={stateDescription?.(value) ?? theme.formats.percent(fractionOf(value[thumb.which], thumb.bounds))}
			min={thumb.bounds[0]}
			max={thumb.bounds[1]}
			step={steps > 0 && span !== 0 ? span / (steps + 1) : 'any'}
			{disabled}
			defaultValue={initial[thumb.which]}
			style:inset-inline-start="calc(var(--_inset) + (100% - var(--_inset) * 2) * {drawn[thumb.which]})"
			style:pointer-events={live ? undefined : 'none'}
			onkeydown={(event) => key(event, thumb)}
			{@attach thumb.input.attach}
		/>
	{/each}
</div>
