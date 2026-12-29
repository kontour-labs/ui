<script lang="ts" module>
	import type { HTMLInputAttributes } from 'svelte/elements';
	import type { SliderColours } from './slider.ts';
	import type { ValueRange } from './value-range.ts';

	/**
	 * `class` and `style` go on the whole control. Everything else that isn't named
	 * here (`name`, `form`, `aria-label`, `aria-describedby`) goes on the
	 * `<input type="range">` it holds.
	 */
	export interface SliderProps extends Omit<HTMLInputAttributes, 'children' | 'value' | 'type' | 'min' | 'max' | 'step' | 'size' | 'disabled'> {
		/** Where it is set to. Bind it, or give it and listen to `onValueChange`. */
		value?: number;
		/** Called with the new value as the reader changes it, many times in a drag. */
		onValueChange?: (value: number) => void;
		/** The thumb doesn't move. */
		disabled?: boolean;
		/** The values at its start and its end, as `[0, 1]`. */
		valueRange?: ValueRange;
		/** How many places it stops at between the two ends. With none it can stop anywhere. */
		steps?: number;
		/** Smaller marks between each two steps. They are only marks: the thumb doesn't stop at them. */
		minorTicks?: number;
		/** Whether the steps are marked on the track. */
		showTicks?: boolean;
		/** What a value is in words, "24 km/h", for a screen reader. Without it a slider is read as a percentage. */
		stateDescription?: (value: number) => string;
		/** What is shown over the thumb while it is held. */
		valueLabel?: (value: number) => string;
		/** Called when the reader lets go, or after a key: the time to save it, or to search. */
		onValueChangeFinished?: () => void;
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
	import { followBand, RubberBand } from '../../interaction/rubber-band.svelte.ts';
	import { animated } from '../../theme/animated.svelte.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { styles } from '../../theme/css.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import { LabelLinger } from './label-linger.svelte.ts';
	import { RangeInput, setEarly } from './range-input.ts';
	import { checkRange, detentPull, endStopTravel, fractionOf, plainKey, sliderColours, sliderKeyTarget, snapFraction, snapValue, thumbAspect, trackInset, valueAt } from './slider.ts';
	import SliderThumb from './SliderThumb.svelte';
	import SliderTicks from './SliderTicks.svelte';
	import SliderValueLabel from './SliderValueLabel.svelte';
	import { ThumbGrip } from './thumb-grip.svelte.ts';
	import { isRtl, trackDrag } from './track-drag.ts';

	const theme = useTheme();
	const motion = useMotion();
	const uid = $props.id();

	let {
		value = $bindable(0),
		onValueChange,
		disabled = false,
		valueRange = [0, 1],
		steps = 0,
		minorTicks = 0,
		showTicks = steps > 0,
		stateDescription,
		valueLabel,
		onValueChangeFinished,
		colours,
		id = uid,
		class: className,
		style,
		onkeydown,
		...rest
	}: SliderProps = $props();

	// Where it was put before the page's JavaScript arrived is the reader's, and is kept.
	const early = untrack(() => setEarly(id ?? uid));
	if (early !== undefined) value = untrack(() => snapValue(valueRange, steps, early));
	const initial = untrack(() => value);
	onMount(() => {
		if (early !== undefined) onValueChange?.(value);
	});

	$effect.pre(() => checkRange('Slider', valueRange));
	untrack(() => checkRange('Slider', valueRange));

	const ticker = new DetentTicker();
	const texture = new DragTexture();
	const endStop = new EndStopLatch();
	const band = new RubberBand();
	const input = new RangeInput((next) => {
		change(snapValue(valueRange, steps, next), false);
		finish(false);
		linger.poke();
	});

	let width = $state(0);
	let rtl = $state(false);
	/** The finger that has it, and whether that has moved: a press on the track is not a drag until it does. */
	let finger = $state<number>();
	let carrying = $state(false);
	/** Where the finger has got to, kept inside the track, and how far past it the rest is. */
	let dragged = $state(0);
	let over = 0;
	let step = -1;

	const fraction = $derived(fractionOf(value, valueRange));
	const held = $derived(finger !== undefined);
	// Between two steps the thumb leans towards the finger without leaving the step it is on.
	const detented = $derived(steps > 0 && !motion.reduceMotion);
	const target = $derived(detented && carrying ? fraction + (dragged - fraction) * detentPull : fraction);

	const moving = animated(
		() => target,
		() => (carrying && !detented ? null : motion.spring('snappy')),
	);
	const drawn = $derived(carrying && !detented ? fraction : clamp(moving.value));
	const hand = new ThumbGrip(() => held, motion);
	const thumb = $derived({
		scale: 1 + 0.25 * hand.value,
		aspect: 1 + (thumbAspect - 1) * hand.value,
		reach: ((carrying ? dragged : target) - drawn) * Math.max(0, width - trackInset * 2),
		squash: band.offset,
	});
	const linger = new LabelLinger(() => held);
	const label = animated(
		() => (valueLabel && (held || linger.lingering) ? 1 : 0),
		() => motion.spring('snappy'),
	);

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

	function set(at: number, give = 0) {
		if (steps <= 0 || valueRange[0] === valueRange[1]) return change(snapFraction(valueRange, steps, at));
		const count = steps + 1;
		step = stickyStep(at, carrying ? step : -1, count, give * count);
		// Landing on a step with a tap is not crossing one, so nothing is felt.
		if (!carrying) ticker.reset();
		ticker.at(step);
		change(valueAt(valueRange, step / count));
	}

	const drag = trackDrag({
		inset: trackInset,
		disabled: () => disabled,
		focus: () => input.element,
		start(id, at) {
			if (finger !== undefined) return false;
			finger = id;
			dragged = clamp(at);
			over = 0;
			carrying = false;
			endStop.arm();
			set(dragged);
		},
		move(id, by, track) {
			if (id !== finger) return;
			carrying = true;
			// What went past the end is owed: the thumb waits until the finger is level with it again.
			const raw = dragged + over + by;
			const before = over;
			dragged = clamp(raw);
			over = raw - dragged;
			set(dragged, boundaryHysteresis / track);
			if (steps <= 0) texture.at(dragged);
			endStop.at(raw);
			if (!motion.reduceMotion) {
				followBand(band, before * track, over * track, endStopTravel);
				hand.meets(band.offset / endStopTravel);
			}
		},
		end(id) {
			if (id !== finger) return;
			finger = undefined;
			carrying = false;
			over = 0;
			ticker.reset();
			texture.reset();
			endStop.clear();
			band.release(motion.spring('gentle'));
			finish();
		},
	});

	const key: typeof onkeydown = (event) => {
		onkeydown?.(event);
		if (disabled || event.defaultPrevented || !plainKey(event)) return;
		rtl = isRtl(event.currentTarget);
		const next = sliderKeyTarget(event.key, value, valueRange, valueRange, steps, rtl);
		if (next === undefined) return;
		event.preventDefault();
		change(snapValue(valueRange, steps, next));
		finish();
		linger.poke();
	};

	$effect(() => {
		// Last, and by hand: a browser fits a value to the range it has when it is given it.
		void [valueRange, steps];
		input.hold(value);
		rtl = input.element ? isRtl(input.element) : false;
	});
</script>

<!--
@component
Chooses a value along a track, by feel rather than by number.

```svelte
<Slider
	bind:value={speed}
	valueRange={[2, 7]}
	steps={9}
	aria-label="Walking speed"
	stateDescription={(it) => `${theme.formats.decimal(it)} km/h`}
/>
```
-->
<div
	class={['k-slider', className]}
	data-held={held ? '' : undefined}
	data-disabled={disabled ? '' : undefined}
	style={styles(sliderColours(colours), style)}
	bind:clientWidth={width}
	{@attach drag}{@attach hapticSurface}
>
	<span class="k-slider-rail">
		<span class="k-slider-track"></span>
		<span class="k-slider-indicator" style:width="{drawn * 100}%"></span>
		{#if showTicks}<SliderTicks {steps} {minorTicks} to={drawn} />{/if}
		<SliderThumb at={drawn} {...thumb} />
	</span>
	{#if valueLabel && label.value > 0}
		<SliderValueLabel text={valueLabel(value)} at={drawn} within={width} scale={thumb.scale} shown={label.value} grows={!motion.reduceMotion} {rtl} />
	{/if}
	<input
		aria-valuetext={stateDescription?.(value) ?? theme.formats.percent(fraction)}
		{...rest}
		type="range"
		class="k-slider-input"
		min={valueRange[0]}
		max={valueRange[1]}
		step={steps > 0 && valueRange[0] !== valueRange[1] ? (valueRange[1] - valueRange[0]) / (steps + 1) : 'any'}
		{id}
		{disabled}
		defaultValue={initial}
		onkeydown={key}
		{@attach input.attach}
	/>
</div>
