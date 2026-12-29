<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLInputAttributes } from 'svelte/elements';
	import type { Slot } from '../../foundation/slot.ts';
	import type { DialColours } from '../display/dial.ts';
	import type { ValueRange } from './value-range.ts';

	/**
	 * `class` and `style` go on the whole control. Everything else that isn't named
	 * here (`name`, `form`, `aria-label`, `aria-describedby`) goes on the
	 * `<input type="range">` it holds.
	 */
	export interface KnobProps extends Omit<HTMLInputAttributes, 'children' | 'value' | 'type' | 'min' | 'max' | 'step' | 'size' | 'disabled'> {
		/** Where it is turned to. Bind it, or give it and listen to `onValueChange`. */
		value?: number;
		/** Called with the new value as the reader turns it, many times in a drag. */
		onValueChange?: (value: number) => void;
		/** It doesn't turn. */
		disabled?: boolean;
		/** The values at its start and its end, as `[0, 1]`. */
		valueRange?: ValueRange;
		/** How many places it stops at between the two ends, each with a mark. With none it can stop anywhere. */
		steps?: number;
		/** Its width and height in pixels. It is smaller where there is less room. */
		size?: number;
		/** How far it turns, in degrees from 30 to 360, with the gap at the bottom. */
		sweepAngle?: number;
		/** How thick its arc is, in pixels. */
		thickness?: number;
		/** The dial's colours. Any left out is the theme's. */
		colours?: Partial<DialColours>;
		/** What a value is in words, "24 km/h", for a screen reader. Without it a knob is read as a percentage. */
		stateDescription?: (value: number) => string;
		/** Called when the reader lets go and it has stopped, or after a key: the time to save it. */
		onValueChangeFinished?: () => void;
		/** Whether a tap on it, or Enter, opens its value to be typed. Only one that shows a figure can be. */
		editable?: boolean;
		/** The figure on its face, in the units of `value`. */
		children?: Snippet;
		/** What the figure is of, small and under it. */
		label?: Slot;
	}
</script>

<script lang="ts">
	import { hapticSurface } from '@kontour-labs/haptics';
	import { flushSync, onMount, untrack } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import { clamp } from '../../interaction/clamp.ts';
	import { focusFromPress } from '../../interaction/press-focus.ts';
	import { DetentTicker, DragTexture, EndStopLatch } from '../../interaction/detents.ts';
	import { animated } from '../../theme/animated.svelte.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { styles } from '../../theme/css.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import { dialColours, DialGeometry } from '../display/dial.ts';
	import DialArcs from '../display/DialArcs.svelte';
	import DialReadout from '../display/DialReadout.svelte';
	import { colourStops } from '../display/scale-colours.ts';
	import { decideAfter, flick, knobEditDigits, knobKeyTarget, knobTravel, pressSlop, spinFriction } from './knob.ts';
	import { KnobTurnReader } from './knob-turn-reader.ts';
	import { RangeInput, setEarly } from './range-input.ts';
	import { checkRange, detentPull, fractionOf, plainKey, snapFraction, snapValue } from './slider.ts';
	import { throwIt, Velocity } from './velocity.ts';

	const theme = useTheme();
	const motion = useMotion();
	const uid = $props.id();

	let {
		value = $bindable(0),
		onValueChange,
		disabled = false,
		valueRange = [0, 1],
		steps = 0,
		size = 96,
		sweepAngle = 270,
		thickness = 6,
		colours,
		stateDescription,
		onValueChangeFinished,
		editable = true,
		children,
		label,
		id = uid,
		class: className,
		style,
		onkeydown,
		...rest
	}: KnobProps = $props();

	/** Clear of the arc: the face inside it, and the marks outside. */
	const faceGap = 6;
	const tickGap = 3;
	const tickLength = 4;

	// Where it was put before the page's JavaScript arrived is the reader's, and is kept.
	const early = untrack(() => setEarly(id ?? uid));
	if (early !== undefined) value = untrack(() => snapValue(valueRange, steps, early));
	const initial = untrack(() => value);
	onMount(() => {
		if (early !== undefined) onValueChange?.(value);
	});

	$effect.pre(() => checkRange('Knob', valueRange));
	untrack(() => checkRange('Knob', valueRange));

	const ticker = new DetentTicker();
	const texture = new DragTexture();
	const endStop = new EndStopLatch();
	const reader = new KnobTurnReader();
	const input = new RangeInput((next) => {
		change(snapValue(valueRange, steps, next), false);
		finish(false);
	});

	let measured = $state<number>();
	const side = $derived(measured || size);
	const radius = $derived(Math.max(1, side / 2 - (steps > 0 ? tickGap + tickLength : 0) - thickness / 2));
	const geometry = $derived(new DialGeometry(side / 2, radius, sweepAngle));
	const face = $derived(Math.max(1, radius - thickness / 2 - faceGap));
	const stops = $derived(colourStops(disabled ? 'contentDisabled' : (colours?.indicator ?? 'primary'), valueRange));
	const ticks = $derived.by(() => {
		if (steps <= 0) return [];
		const edge = radius + thickness / 2 + tickGap;
		return Array.from({ length: steps + 2 }, (_, i) => [geometry.pointAt(i / (steps + 1), edge), geometry.pointAt(i / (steps + 1), edge + tickLength)] as const);
	});

	let held = $state(false);
	/** Where the hand has turned it to, past the ends as well, while it has it or it is still spinning. */
	let raw = $state<number>();
	let stopSpin: (() => void) | undefined;

	const fraction = $derived(fractionOf(value, valueRange));
	// Between two steps the notch leans towards the hand without leaving the step it is on.
	const detented = $derived(steps > 0 && !motion.reduceMotion);
	const leaning = animated(
		() => (detented && raw !== undefined ? fraction + (clamp(raw) - fraction) * detentPull : fraction),
		() => (detented ? motion.spring('snappy') : null),
	);
	const drawn = $derived(detented ? clamp(leaning.value) : fraction);
	const notch = $derived([geometry.pointAt(drawn, face * 0.45), geometry.pointAt(drawn, face * 0.85)] as const);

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

	function turnTo(at: number) {
		const to = clamp(at);
		if (steps > 0) ticker.at(Math.round(to * (steps + 1)));
		else texture.at(to);
		change(snapFraction(valueRange, steps, to));
	}

	function letGo() {
		raw = undefined;
		ticker.reset();
		endStop.clear();
		texture.reset();
		finish();
	}

	/** Stops it where it has got to, if it is spinning. */
	function catchIt() {
		if (!stopSpin) return;
		stopSpin();
		stopSpin = undefined;
		letGo();
	}

	function spin(velocity: number) {
		const from = clamp(raw!);
		stopSpin = throwIt({
			velocity,
			friction: spinFriction,
			threshold: 0.002,
			onframe(gone) {
				raw = from + gone;
				const past = raw >= 1 || raw <= 0;
				if (past) endStop.reached(raw >= 1 ? 1 : -1);
				turnTo(raw);
				return !past;
			},
			onend() {
				stopSpin = undefined;
				letGo();
			},
		});
	}

	/** The input is as round as the arc, so the corners of the square are the page's, to scroll. */
	const turning: Attachment<HTMLInputElement> = (element) => {
		let finger: { id: number; from: DOMPoint; dragging: boolean } | undefined;
		const across = new Velocity();
		const down = new Velocity();

		const press = (event: PointerEvent) => {
			if (event.button !== 0 || disabled || finger) return;
			finger = { id: event.pointerId, from: new DOMPoint(event.clientX, event.clientY), dragging: false };
			element.setPointerCapture(event.pointerId);
			focusFromPress(element);
		};
		const move = (event: PointerEvent) => {
			if (event.pointerId !== finger?.id) return;
			const at = { x: event.clientX, y: event.clientY };
			across.add(at.x, event.timeStamp);
			down.add(at.y, event.timeStamp);
			if (!finger.dragging) {
				if (Math.hypot(at.x - finger.from.x, at.y - finger.from.y) < pressSlop) return;
				finger.dragging = true;
				catchIt();
				held = true;
				raw = fraction;
				const box = element.getBoundingClientRect();
				const { start, sweep } = geometry;
				reader.start({
					at: finger.from,
					centre: { x: box.x + box.width / 2, y: box.y + box.height / 2 },
					radius,
					start,
					sweep,
					fraction,
					travel: knobTravel,
					decideAfter,
				});
				ticker.reset();
				if (steps > 0) ticker.at(Math.round(fraction * (steps + 1)));
				endStop.arm();
			}
			raw = (raw ?? fraction) + reader.move(at);
			endStop.at(raw);
			turnTo(raw);
		};
		const up = (event: PointerEvent) => {
			if (event.pointerId !== finger?.id) return;
			const { dragging } = finger;
			finger = undefined;
			held = false;
			const velocity = { x: across.at(event.timeStamp), y: down.at(event.timeStamp) };
			across.reset();
			down.reset();
			if (dragging) {
				const speed = event.type === 'pointerup' && !motion.reduceMotion ? reader.release(velocity, flick) : undefined;
				if (speed === undefined) letGo();
				else spin(speed);
			} else if (event.type === 'pointerup' && canEdit) {
				const box = element.getBoundingClientRect();
				if (Math.hypot(event.clientX - box.x - box.width / 2, event.clientY - box.y - box.height / 2) > radius) return;
				catchIt();
				edit();
			}
		};
		// The browser's own range input would follow the finger as well, by its own
		// rules. Both of its beginnings are refused, and the focus given by hand.
		const refuse = (event: Event) => {
			if (!disabled && event.cancelable) event.preventDefault();
		};

		element.addEventListener('mousedown', refuse);
		element.addEventListener('touchstart', refuse, { passive: false });
		element.addEventListener('pointerdown', press);
		element.addEventListener('pointermove', move);
		element.addEventListener('pointerup', up);
		element.addEventListener('pointercancel', up);
		element.addEventListener('lostpointercapture', up);
		return () => {
			stopSpin?.();
			element.removeEventListener('mousedown', refuse);
			element.removeEventListener('touchstart', refuse);
			element.removeEventListener('pointerdown', press);
			element.removeEventListener('pointermove', move);
			element.removeEventListener('pointerup', up);
			element.removeEventListener('pointercancel', up);
			element.removeEventListener('lostpointercapture', up);
		};
	};

	const canEdit = $derived(editable && !disabled && children !== undefined);
	let editing = $state(false);
	let field = $state<HTMLInputElement>();

	function edit() {
		editing = true;
		// Now, and not when Svelte next draws: a phone opens its keyboard only for a focus given during the tap.
		flushSync();
		field!.value = theme.formats.decimal(value, knobEditDigits(valueRange[1] - valueRange[0], steps));
		field!.focus({ preventScroll: true });
		field!.select();
	}

	function closeEditor(keep: boolean, fromKeys: boolean) {
		// Taking the field away blurs it, which is not a second answer.
		if (!editing) return;
		const typed = theme.formats.parseDecimal(field!.value.trim());
		editing = false;
		if (fromKeys) input.element?.focus({ preventScroll: true });
		if (!keep || typed === null) return;
		const next = clamp(typed, ...valueRange);
		change(steps > 0 ? snapValue(valueRange, steps, next) : next);
		finish();
	}

	const typed = (event: KeyboardEvent) => {
		event.stopPropagation();
		if (event.isComposing || (event.key !== 'Enter' && event.key !== 'Escape')) return;
		event.preventDefault();
		closeEditor(event.key === 'Enter', true);
	};

	const key: typeof onkeydown = (event) => {
		onkeydown?.(event);
		if (disabled || event.defaultPrevented || !plainKey(event)) return;
		if (canEdit && (event.key === 'Enter' || event.key === ' ')) {
			event.preventDefault();
			edit();
			return;
		}
		const next = knobKeyTarget(event.key, fraction, steps);
		if (next === undefined) return;
		event.preventDefault();
		change(snapFraction(valueRange, steps, next));
		finish();
	};

	$effect(() => {
		// Last, and by hand: a browser fits a value to the range it has when it is given it.
		void [valueRange, steps];
		input.hold(value);
	});
	$effect(() => {
		if (!canEdit) editing = false;
	});
</script>

<!--
@component
A value turned round a dial: dragged up or right for more, or round with the
finger, and thrown. Where it shows a figure, a tap opens it to be typed.

```svelte
<Knob bind:value={volume} valueRange={[0, 100]} aria-label="Volume" label="Volume">
	{Math.round(volume)}
</Knob>
```
-->
<div
	class={['knob', className]}
	data-held={held ? '' : undefined}
	data-disabled={disabled ? '' : undefined}
	style={styles({ '--_size': `${size}px`, ...dialColours(disabled ? { tick: colours?.tick, thumbRing: colours?.thumbRing } : colours) }, style)}
	bind:clientWidth={measured}
	{@attach editing ? undefined : hapticSurface}
>
	<svg class="dial" viewBox="0 0 {side} {side}" aria-hidden="true">
		<DialArcs {geometry} {thickness} {stops} at={drawn} />
		{#each ticks as [inner, outer], i (i)}
			<line class="tick" x1={inner.x} y1={inner.y} x2={outer.x} y2={outer.y} />
		{/each}
		<circle class="ring" cx={side / 2} cy={side / 2} r={face} />
		<circle class="face" cx={side / 2} cy={side / 2} style:r="calc({face}px - var(--k-sizing-border-width))" />
		<line class="notch" x1={notch[0].x} y1={notch[0].y} x2={notch[1].x} y2={notch[1].y} />
	</svg>
	<input
		aria-valuetext={stateDescription?.(value) ?? theme.formats.percent(fraction)}
		{...rest}
		type="range"
		class="input"
		min={valueRange[0]}
		max={valueRange[1]}
		step={steps > 0 && valueRange[0] !== valueRange[1] ? (valueRange[1] - valueRange[0]) / (steps + 1) : 'any'}
		{id}
		{disabled}
		defaultValue={initial}
		onkeydown={key}
		style:inset="{side / 2 - radius - thickness}px"
		style:width="{(radius + thickness) * 2}px"
		{@attach input.attach}
		{@attach turning}
	/>
	{#if editing}
		<input
			class="field k-type-title-medium"
			style:width="{radius * 1.3}px"
			type="text"
			inputmode="decimal"
			enterkeyhint="done"
			autocomplete="off"
			aria-label={theme.strings.editValue}
			bind:this={field}
			onkeydown={typed}
			onblur={() => closeEditor(true, false)}
		/>
	{:else if children || label !== undefined}
		<span class="readout"><DialReadout figure={children} {label} textStyle="titleMedium" /></span>
	{/if}
	{#if canEdit}
		<!-- A screen reader on a phone has no Enter to press on the dial itself. -->
		<button type="button" class="unseen" tabindex="-1" onclick={edit}>{theme.strings.editValue}</button>
	{/if}
</div>

<style>
	.knob {
		--_track: color-mix(in srgb, var(--k-colour-inactive) calc(var(--k-high-contrast) * 100%), var(--k-colour-surface-sunken));
		--_tick: var(--k-colour-outline);
		--_needle: var(--k-colour-content);
		--_thumb: var(--k-colour-surface-raised);
		--_thumb-ring: var(--k-colour-outline);

		position: relative;
		display: inline-grid;
		place-items: center;
		box-sizing: border-box;
		flex-shrink: 0;
		width: var(--_size);
		max-width: 100%;
		aspect-ratio: 1;
		border-radius: 50%;
		color: var(--k-colour-content);
		user-select: none;
		-webkit-user-select: none;
		-webkit-tap-highlight-color: transparent;
	}
	.knob[data-disabled] {
		--_track: var(--k-colour-surface-sunken);
		--_needle: var(--k-colour-content-disabled);
		--_thumb: var(--k-colour-surface);
		--_caption: var(--k-colour-content-disabled);
		color: var(--k-colour-content-disabled);
	}
	.knob:has(.input:focus-visible:not([data-k-press-focus])) {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}
	.input {
		position: absolute;
		height: auto;
		aspect-ratio: 1;
		margin: 0;
		/* Chrome gives a range input the corners that a `border-radius` cuts off. */
		clip-path: circle();
		opacity: 0;
		cursor: grab;
		touch-action: none;
	}
	.knob[data-held] .input {
		cursor: grabbing;
	}
	.knob[data-disabled] .input {
		cursor: default;
		touch-action: auto;
	}
	.dial {
		position: absolute;
		inset: 0;
		width: 100%;
		height: 100%;
		overflow: visible;
	}
	.tick,
	.notch {
		stroke-linecap: var(--k-line-cap);
	}
	.tick {
		stroke: var(--_tick);
		stroke-width: calc(var(--k-sizing-border-width) * 1.5);
	}
	.ring {
		fill: var(--_thumb-ring);
	}
	.face {
		fill: var(--_thumb);
	}
	.notch {
		stroke: var(--_needle);
		stroke-width: 3px;
	}
	.readout {
		position: relative;
		max-width: 100%;
		pointer-events: none;
	}
	.field {
		position: relative;
		box-sizing: border-box;
		margin: 0;
		padding: 0;
		border: 0;
		outline: 0;
		background: none;
		color: var(--k-colour-content);
		caret-color: var(--k-colour-accent-solid);
		text-align: center;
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
	/* The browser's own slider stands in for a dial that nothing will turn. */
	@media (scripting: none) {
		.input {
			position: static;
			max-width: 100%;
			aspect-ratio: auto;
			clip-path: none;
			opacity: 1;
			accent-color: var(--k-colour-primary);
			touch-action: auto;
		}
		.dial,
		.readout,
		.unseen {
			display: none;
		}
	}
</style>
