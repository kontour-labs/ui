<script lang="ts" module>
	import type { HTMLInputAttributes } from 'svelte/elements';

	export interface SwitchProps extends Omit<HTMLInputAttributes, 'checked' | 'type' | 'children' | 'disabled'> {
		/** Whether it is on. `bind:checked` keeps yours in step. */
		checked?: boolean;
		/** Hears each change the reader makes, the moment a drag passes the middle. */
		onCheckedChange?: (checked: boolean) => void;
		/** It stays as it is, and can't be pressed. */
		disabled?: boolean;
	}
</script>

<script lang="ts">
	import { hapticSurface } from '@kontour-labs/haptics';
	import { onMount, tick, untrack } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import { clamp } from '../../interaction/clamp.ts';
	import { DetentTicker } from '../../interaction/detents.ts';
	import { press } from '../../interaction/press.ts';
	import { followBand, RubberBand } from '../../interaction/rubber-band.svelte.ts';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import { SpringValue } from '../../theme/spring-value.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import { drags, dragSlop } from './drag.ts';
	import { changeInput, checkedEarly, onFormReset } from './native-input.ts';
	import { enclosingSelectionRow } from './selection-row.ts';
	import { endStopTravel, sideOf, thumbAt, thumbStretch, travel } from './switch-thumb.ts';

	const uid = $props.id();

	let {
		checked = $bindable(false),
		onCheckedChange,
		disabled = false,
		id = uid,
		onchange,
		class: className,
		style,
		...rest
	}: SwitchProps = $props();

	const row = enclosingSelectionRow();
	const feedback = useFeedback();
	const motion = useMotion();
	const crossing = new DetentTicker({ intent: 'dragThreshold', back: 'dragThresholdBack' });
	const band = new RubberBand();
	let input: HTMLInputElement | undefined = $state();

	const on = $derived(row ? row.selected : checked);

	const initial = untrack(() => checked);
	const early = untrack(() => (row ? undefined : checkedEarly(id ?? uid)));
	if (early !== undefined) checked = early;
	onMount(() => {
		if (early !== undefined) onCheckedChange?.(early);
	});

	async function change(now: boolean) {
		if (now === checked) return;
		checked = now;
		onCheckedChange?.(now);
		// A caller may have turned it down, and the browser's own has changed already.
		await tick();
		if (input && input.checked !== checked) input.checked = checked;
	}

	/** Sends the thumb where the value is, unless a finger has it. */
	let settle: ((on: boolean) => void) | undefined;
	$effect(() => {
		const to = on;
		untrack(() => settle?.(to));
	});

	/**
	 * One position, which a finger moves and a spring moves, so that a thumb let
	 * go of goes on from where it was left.
	 */
	const thumb: Attachment<HTMLElement> = (control) =>
		untrack(() => {
			// The part Svelte never writes a `style` on, so that a caller's own doesn't wipe these.
			const track = control.querySelector<HTMLElement>('[data-k-switch-track]')!;
			const draw = () => {
				const at = clamp(position.value);
				const { left, width, wall } = thumbAt(at, {
					press: pressed.value,
					speed: motion.reduceMotion ? 0 : position.velocity,
					band: band.offset,
				});
				track.style.setProperty('--_at', String(at));
				track.style.setProperty('--_left', `${left}px`);
				track.style.setProperty('--_width', `${width}px`);
				track.dataset.wall = wall < 0 ? 'start' : wall > 0 ? 'end' : '';
			};
			const position = new SpringValue(on ? 1 : 0, { threshold: 0.002, onframe: draw });
			const pressed = new SpringValue(1, { threshold: 0.002, onframe: draw });
			let held = false;
			let dragging = false;
			let side = on;
			/** Where the finger has it, which the end stops. */
			let raw = 0;
			/** How much further past that end the finger is, which it has to come back from before the thumb moves again. */
			let over = 0;

			const stretch = () => {
				const to = (held || dragging) && !motion.reduceMotion ? thumbStretch : 1;
				if (pressed.target !== to) void pressed.animateTo(to, motion.spring('bouncy'));
			};
			settle = (to) => {
				if (dragging) return;
				if (position.target !== +to || (!position.running && position.value !== +to)) void position.animateTo(+to, motion.spring('snappy'));
			};

			const target = () => (row ? row.input : input);
			const live = () => {
				const element = target();
				return !!element && !element.disabled;
			};
			const stopDragging = drags(control, {
				// A radio can only be chosen, and a drag has nothing to say to one.
				accepts: () => live() && target()?.type === 'checkbox',
				claims: (dx, dy) => (Math.abs(dx) >= dragSlop ? true : Math.abs(dy) > dragSlop * 2 ? false : undefined),
				start: () => {
					raw = clamp(position.value);
					over = 0;
					position.snapTo(raw);
					side = on;
					dragging = true;
					crossing.at(+side);
					stretch();
				},
				move: (dx) => {
					const by = getComputedStyle(control).direction === 'rtl' ? -dx : dx;
					const before = over;
					const wanted = raw + over + by / travel;
					raw = clamp(wanted);
					over = wanted - raw;
					if (!motion.reduceMotion) followBand(band, before * travel, over * travel, endStopTravel);
					const now = sideOf(raw, side);
					if (now !== side) {
						side = now;
						crossing.at(+now);
						const element = target();
						if (element) changeInput(element, now);
					}
					position.snapTo(raw);
				},
				end: () => {
					dragging = false;
					crossing.reset();
					void band.release(motion.spring('bouncy'));
					stretch();
					// Home, whichever that is by now: the caller may have turned it down.
					void tick().then(() => settle?.(on));
				},
			});

			const holder = row?.element ?? control;
			const down = (event: PointerEvent) => {
				if (event.button !== 0 || !live()) return;
				held = true;
				stretch();
			};
			const up = () => {
				held = false;
				stretch();
			};
			const key = (event: KeyboardEvent) => {
				if (event.key !== ' ' || !live()) return;
				held = true;
				stretch();
			};
			holder.addEventListener('pointerdown', down);
			holder.addEventListener('keydown', key);
			holder.addEventListener('keyup', up);
			holder.addEventListener('focusout', up);
			window.addEventListener('pointerup', up);
			window.addEventListener('pointercancel', up);

			// A band springs back in its own time.
			const springing = $effect.root(() => {
				$effect(() => {
					void band.offset;
					untrack(draw);
				});
			});
			track.dataset.driven = '';
			draw();

			return () => {
				settle = undefined;
				stopDragging();
				springing();
				position.stop();
				pressed.stop();
				holder.removeEventListener('pointerdown', down);
				holder.removeEventListener('keydown', key);
				holder.removeEventListener('keyup', up);
				holder.removeEventListener('focusout', up);
				window.removeEventListener('pointerup', up);
				window.removeEventListener('pointercancel', up);
			};
		});
</script>

<!--
@component
A setting that is on or off, and changes as soon as it is pressed.

```svelte
<Switch aria-label="Live vehicles" bind:checked={live} />
```

It can be dragged as well as pressed. In a list, put it in a `SelectionRow`,
whose whole row is then the thing to press. The row has the state, and the
switch draws it:

```svelte
<SelectionRow role="switch" label="Show live vehicles" bind:selected={live}>
	{#snippet trailing()}<Switch />{/snippet}
</SelectionRow>
```
-->
<span class={['switch', className]} {style} data-k-switch {@attach thumb} {@attach hapticSurface}>
	{#if !row}
		<input
			{...rest}
			bind:this={input}
			{id}
			type="checkbox"
			role="switch"
			defaultChecked={initial}
			{checked}
			{disabled}
			onchange={(event) => {
				// A drag has said so already, as it passed the middle.
				if (event.isTrusted) feedback.toggle(event.currentTarget.checked);
				void change(event.currentTarget.checked);
				onchange?.(event);
			}}
			{@attach press}
			{@attach onFormReset(() => input && void change(input.checked))}
		/>
	{/if}
	<span class="track" data-k-switch-track aria-hidden="true">
		<span class="thumb">
			<svg viewBox="-12 -12 24 24" width="24" height="24">
				<path class="on" d="M-6.24 0L-1.872 4.368L6.24 -4.368" />
				<path class="off" d="M-4.992 0H4.992" />
			</svg>
		</span>
	</span>
</span>

<style>
	/*
	 * Where the thumb is comes from the input alone until JavaScript is here, and
	 * after that from a spring that a finger can take hold of.
	 */
	.switch {
		--_at: 0;
		--_left: calc(2px + 20px * var(--_at));
		--_width: 24px;
		--_track-on: var(--k-colour-primary);
		--_track-off: var(--k-colour-inactive);
		--_thumb: var(--k-colour-on-primary);
		/* What is over what in here is its own affair, and never over what covers the page. */
		isolation: isolate;
		position: relative;
		display: inline-grid;
		flex: none;
		place-items: center;
		min-width: 48px;
		min-height: max(28px, var(--k-sizing-min-touch-target));
		vertical-align: middle;
		/* Along it is the drag's, and across it is still the page's to scroll. */
		touch-action: pan-y;
		cursor: pointer;
		user-select: none;
		-webkit-user-select: none;
		-webkit-tap-highlight-color: transparent;
	}

	input {
		position: absolute;
		inset: 0;
		z-index: 1;
		width: 100%;
		height: 100%;
		margin: 0;
		opacity: 0;
		cursor: inherit;
		touch-action: inherit;
	}

	.switch:is(:has(> input:checked), :global([data-k-selection-row]:has(> input:checked) *)) {
		--_at: 1;
	}
	.switch:is(:has(> input:disabled), :global([data-k-selection-row]:has(> input:disabled) *)) {
		--_track-on: var(--k-colour-content-disabled);
		--_track-off: var(--k-colour-content-disabled);
		--_thumb: var(--k-colour-surface);
		cursor: default;
	}

	.track {
		position: relative;
		display: block;
		width: 48px;
		height: 28px;
		border-radius: var(--k-shape-pill);
		corner-shape: var(--k-corner-shape-capsule);
		background-color: color-mix(in oklab, var(--_track-on) calc(var(--_at) * 100%), var(--_track-off));
	}
	.thumb {
		position: absolute;
		inset-block-start: 2px;
		inset-inline-start: var(--_left);
		display: grid;
		place-items: center;
		width: var(--_width);
		height: 24px;
		border-radius: var(--k-shape-pill);
		corner-shape: var(--k-corner-shape-capsule);
		background-color: var(--_thumb);
	}
	/* Pushed against an end, that end stays round and the free one flattens. A theme with a squarer pill keeps its own corners. */
	.track:global(:is([data-wall='start'], [data-wall='end'])) .thumb {
		--_wall: min(12px, var(--_width) * 2 / 3);
		--_free: calc(var(--_width) - var(--_wall));
		--_half: min(var(--k-shape-pill), 12px);
		border-start-start-radius: min(var(--k-shape-pill), var(--_at-start)) var(--_half);
		border-end-start-radius: min(var(--k-shape-pill), var(--_at-start)) var(--_half);
		border-start-end-radius: min(var(--k-shape-pill), var(--_at-end)) var(--_half);
		border-end-end-radius: min(var(--k-shape-pill), var(--_at-end)) var(--_half);
		--_at-start: var(--_free);
		--_at-end: var(--_wall);
	}
	.track:global([data-wall='start']) .thumb {
		--_at-start: var(--_wall);
		--_at-end: var(--_free);
	}

	.track:not([data-driven]),
	.track:not([data-driven]) .thumb {
		transition:
			background-color var(--k-motion-tween-fast),
			inset-inline-start var(--k-motion-spring-snappy);
	}

	/* A shape for each state, where colour alone isn't enough. */
	svg {
		overflow: visible;
		opacity: var(--k-high-contrast);
	}
	path {
		fill: none;
		stroke-width: var(--k-sizing-border-width-strong);
		stroke-linecap: round;
		stroke-linejoin: round;
	}
	.on {
		stroke: var(--_track-on);
		opacity: var(--_at);
	}
	.off {
		stroke: var(--_track-off);
		opacity: calc(1 - var(--_at));
	}

	.switch:has(> input:focus-visible) .track {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}
</style>
