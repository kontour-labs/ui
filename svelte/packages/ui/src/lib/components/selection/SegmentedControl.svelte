<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { IconSource } from '../../foundation/index.ts';

	export interface SegmentedControlProps<T> extends Omit<HTMLAttributes<HTMLDivElement>, 'children' | 'role'> {
		/** What there is to choose from, in order. */
		options: readonly T[];
		/** The chosen one. One that isn't in `options`, or `undefined`, is none of them. `bind:value` keeps yours in step. */
		value?: T;
		/** Hears each change the reader makes, a drag's as it passes from one to the next. */
		onValueChange?: (value: T) => void;
		/** None of them can be chosen. */
		disabled?: boolean;
		/** What each is called. The option itself, as text, where it is left out. */
		optionLabel?: (option: T) => string;
		/** A glyph before each label, or before some. */
		optionIcon?: (option: T) => IconSource | undefined;
		/** Its name in a form, whose value is `optionValue`'s. */
		name?: string;
		/** A form can't be sent until one is chosen. */
		required?: boolean;
		/** What a form sends for an option. The option itself, as text, where it is left out. */
		optionValue?: (option: T) => string;
	}
</script>

<script lang="ts" generics="T">
	import { hapticSurface } from '@kontour-labs/haptics';
	import { onMount, untrack } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import Icon from '../../foundation/Icon.svelte';
	import SelectionIndicatorBox from '../../foundation/SelectionIndicatorBox.svelte';
	import { indicatorParts, selectionIndicatorItem, SelectionIndicatorState } from '../../foundation/selection-indicator.ts';
	import { clamp } from '../../interaction/clamp.ts';
	import { boundaryHysteresis, DetentTicker, stickyStretch } from '../../interaction/detents.ts';
	import { followBand, RubberBand } from '../../interaction/rubber-band.svelte.ts';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import { useMotion } from '../../theme/theme-motion.ts';
	import { drags, dragSlop } from './drag.ts';
	import { choiceEarly, onFormReset, settleChoice } from './native-input.ts';
	import { endStopTravel } from './switch-thumb.ts';

	const uid = $props.id();

	let {
		options,
		value = $bindable(),
		onValueChange,
		disabled = false,
		optionLabel = String,
		optionIcon,
		optionValue = String,
		name = `${uid}-choice`,
		required = false,
		id = uid,
		class: className,
		...rest
	}: SegmentedControlProps<T> = $props();

	/** How far toward a dragging finger the thumb leans, as a share of the way there. */
	const dragPull = 0.45;
	/** How much of its length the thumb loses against an end. */
	const squash = 0.16;
	/** How far a drag may go up or down for each pixel along, and still be this control's rather than the page's. */
	const steepest = 2.5;

	const feedback = useFeedback();
	const motion = useMotion();
	const ticker = new DetentTicker({ intent: 'snap' });
	const band = new RubberBand();
	const marker = new SelectionIndicatorState();

	let group: HTMLElement | undefined = $state();
	/** One above another, when the longest label doesn't fit beside the rest. */
	let stacked = $state(false);
	const chosen = $derived(options.indexOf(value as T));
	const icons = $derived(options.map((option) => optionIcon?.(option)));

	const initial = untrack(() => chosen);
	const early = untrack(() => choiceEarly(id ?? uid));
	if (early !== undefined) untrack(() => (value = options[early]));
	onMount(() => {
		if (early !== undefined && value !== undefined) onValueChange?.(value);
	});

	function choose(index: number) {
		if (index !== chosen) {
			value = options[index];
			onValueChange?.(options[index]!);
		}
		void settleChoice(group ?? null, () => chosen);
	}

	const reset = () => {
		const at = [...(group?.querySelectorAll('input') ?? [])].findIndex((input) => input.checked);
		if (at === chosen) return;
		value = options[at];
		if (at >= 0) onValueChange?.(options[at]!);
	};

	const fits: Attachment<HTMLElement> = (control) => {
		const measure = control.querySelector<HTMLElement>('[data-measure]')!;
		const look = () => {
			const { width } = measure.getBoundingClientRect();
			const room = measure.parentElement!.clientWidth;
			if (!room) return;
			stacked = Math.ceil(width) * options.length > room + 0.5;
		};
		const sizes = new ResizeObserver(look);
		sizes.observe(control);
		sizes.observe(measure);
		$effect(() => {
			void options.length;
			untrack(look);
		});
		return () => sizes.disconnect();
	};

	const slides: Attachment<HTMLElement> = (control) => {
		const segments = control.querySelector<HTMLElement>('[data-segments]')!;
		const parts = indicatorParts(marker);
		/** Where the finger is along the control, which its ends stop, and how far past them the rest is. */
		let at = 0;
		let over = 0;
		let length = 0;
		/** Where the thumb's middle stops at each end, or the finger where it was nearer the end than that. */
		let [near, far] = [0, 0];
		const rtl = () => !stacked && getComputedStyle(control).direction === 'rtl';

		const place = () => {
			const count = options.length;
			const segment = length / count;
			const mirrored = (index: number) => (rtl() ? count - 1 - index : index);
			const current = chosen < 0 ? -1 : mirrored(chosen);
			const index = mirrored(stickyStretch(at / segment, current, count, boundaryHysteresis / segment));
			ticker.at(index);
			if (index !== chosen) choose(index);
			parts.reach({ [stacked ? 'y' : 'x']: at, pull: dragPull }, 'drag');
		};

		return drags(control, {
			// Stacked, a drag up or down is the page's unless it has hold of the thumb.
			accepts: (event) =>
				!disabled && options.length > 0 && (!stacked || !!(event.target as Element).closest('[data-k-indicator-selected]')),
			claims: (dx, dy) => {
				const [along, across] = stacked ? [Math.abs(dy), Math.abs(dx)] : [Math.abs(dx), Math.abs(dy)];
				if (Math.hypot(along, across) < dragSlop) return undefined;
				return along * steepest >= across;
			},
			start: (event) => {
				const box = segments.getBoundingClientRect();
				length = stacked ? box.height : box.width;
				at = clamp(stacked ? event.clientY - box.top : event.clientX - box.left, 0, length);
				over = 0;
				const half = length / options.length / 2;
				[near, far] = [Math.min(half, at), Math.max(length - half, at)];
				ticker.reset();
				ticker.at(chosen);
				place();
			},
			move: (dx, dy) => {
				// What went past the end is owed: the thumb waits until the finger is level with it again.
				const before = at + over;
				const raw = before + (stacked ? dy : dx);
				at = clamp(raw, 0, length);
				over = raw - at;
				place();
				if (motion.reduceMotion) return;
				// The thumb stops with its middle half a segment in, and the finger goes on.
				const past = (from: number) => from - clamp(from, near, far);
				followBand(band, past(before), past(raw), endStopTravel);
				// One that started nearer the end than that has pushed nothing until it has come in and gone back.
				const half = length / options.length / 2;
				[near, far] = [clamp(raw, near, half), clamp(raw, length - half, far)];
			},
			end: () => {
				ticker.reset();
				parts.reach(undefined, 'drag');
				void band.release(motion.spring('snappy'));
			},
		});
	};

	const squeeze = $derived(clamp(Math.abs(band.offset) / endStopTravel) * squash);
</script>

<!--
@component
A few choices side by side, with a thumb on the chosen one.

```svelte
<SegmentedControl aria-label="Show" options={['Day', 'Week', 'Month']} bind:value={span} />

<SegmentedControl
	aria-label="How to travel"
	options={modes}
	bind:value={mode}
	optionLabel={(mode) => mode.name}
	optionIcon={(mode) => mode.icon}
/>
```

It fills the width it is given, and stacks the choices when their labels don't
fit in it. It is a group of radios to a screen reader, to the keyboard and to a
form. To move between parts of a page, use tabs.
-->
{#if options.length}
	<div
		{...rest}
		bind:this={group}
		{id}
		class={['control', 'k-type-label-medium', className]}
		role="radiogroup"
		data-stacked={stacked ? '' : undefined}
		data-disabled={disabled ? '' : undefined}
		{@attach fits}
		{@attach slides}
		{@attach hapticSurface}
		{@attach onFormReset(reset)}
	>
		<SelectionIndicatorBox state={marker} sizing="fill">
			{#snippet indicator()}
				<div
					class="thumb"
					style:scale={squeeze ? (stacked ? `1 ${1 - squeeze}` : `${1 - squeeze} 1`) : undefined}
					style:transform-origin={band.offset > 0 ? '100% 100%' : '0 0'}
				></div>
			{/snippet}
			<div class="segments" data-segments>
				<!-- As wide as the widest label, and drawn by CSS so that nothing reads it twice. -->
				<span class="measure" data-measure aria-hidden="true">
					{#each options as option, index (index)}
						<span data-text={optionLabel(option)} data-icon={icons.some(Boolean) ? '' : undefined}></span>
					{/each}
				</span>
				{#each options as option, index (index)}
					<label
						class="segment"
						{...selectionIndicatorItem(index, index === chosen)}
						data-k-indicator-leans={disabled ? undefined : ''}
					>
						<input
							type="radio"
							{name}
							{required}
							{disabled}
							value={optionValue(option)}
							checked={index === chosen}
							defaultChecked={index === initial}
							onchange={() => {
								feedback.tap();
								choose(index);
							}}
						/>
						{#if icons[index]}<Icon icon={icons[index]} size="var(--k-sizing-icon-small)" />{/if}
						<span class="label">{optionLabel(option)}</span>
					</label>
				{/each}
			</div>
		</SelectionIndicatorBox>
	</div>
{/if}

<style>
	.control {
		--_inner: max(0px, var(--k-shape-field) - var(--k-segmented-track-padding));
		--_segment: calc(max(var(--k-sizing-control-height-medium), var(--k-sizing-min-touch-target)) - 2 * var(--k-segmented-track-padding));
		position: relative;
		box-sizing: border-box;
		width: 100%;
		padding: var(--k-segmented-track-padding);
		border-radius: var(--k-shape-field);
		corner-shape: var(--k-corner-shape-capsule);
		background-color: var(--k-colour-surface-sunken);
		color: var(--k-colour-content-muted);
		/* The thumb's shadow falls on the track, and not on the page under it. */
		overflow: clip;
		text-transform: var(--k-label-case);
		/* Along it is the drag's, and across it is still the page's to scroll. */
		touch-action: pan-y;
		user-select: none;
		-webkit-user-select: none;
		-webkit-tap-highlight-color: transparent;
	}
	.control::after {
		content: '';
		position: absolute;
		inset: 0;
		border: var(--k-sizing-border-width) solid color-mix(in srgb, var(--k-colour-outline) calc(var(--k-high-contrast) * 100%), transparent);
		border-radius: inherit;
		corner-shape: inherit;
		pointer-events: none;
	}

	.segments {
		position: relative;
		display: grid;
		grid-auto-columns: minmax(0, 1fr);
		grid-auto-flow: column;
	}
	.control[data-stacked] .segments {
		grid-auto-flow: row;
	}

	.segment {
		position: relative;
		display: flex;
		align-items: center;
		justify-content: center;
		gap: 6px;
		box-sizing: border-box;
		min-width: 0;
		min-height: var(--_segment);
		padding-inline: var(--k-spacing-xxs);
		border-radius: var(--_inner);
		corner-shape: var(--k-corner-shape-capsule);
		cursor: pointer;
		touch-action: inherit;
		transition: color var(--k-motion-tween-fast);
	}
	.control[data-stacked] .segment {
		min-height: max(var(--_segment), var(--k-sizing-min-touch-target));
		touch-action: manipulation;
	}
	.control[data-stacked] .segment:has(> input:checked) {
		touch-action: none;
	}
	.segment:has(> input:checked) {
		color: var(--k-colour-content);
	}
	.control[data-disabled] .segment {
		color: var(--k-colour-content-disabled);
		cursor: default;
	}
	.segment:has(> input:focus-visible) {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}

	/* The track is part of what a finger may press, for a segment not as tall as one. */
	input {
		position: absolute;
		inset: 0;
		width: 100%;
		height: 100%;
		margin: 0;
		opacity: 0;
		cursor: inherit;
		touch-action: inherit;
	}
	.segment::before {
		content: '';
		position: absolute;
		inset-block: calc(var(--k-segmented-track-padding) * -1);
		inset-inline: 0;
	}
	.control[data-stacked] .segment::before {
		content: none;
	}

	.label {
		overflow: hidden;
		min-width: 0;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.measure {
		position: absolute;
		display: grid;
		visibility: hidden;
		height: 0;
		overflow: hidden;
		padding-inline: var(--k-spacing-xxs);
	}
	.measure > span {
		grid-area: 1 / 1;
		white-space: nowrap;
	}
	.measure > span::after {
		content: attr(data-text);
	}
	.measure > [data-icon] {
		padding-inline-start: calc(var(--k-sizing-icon-small) + 6px);
	}

	.thumb {
		border-radius: var(--_inner);
		corner-shape: var(--k-corner-shape-capsule);
		background-color: var(--k-colour-surface-indicator);
		box-shadow: var(--k-elevation-medium);
	}
	.control[data-disabled] .thumb {
		background-color: var(--k-colour-surface);
		box-shadow: none;
	}
</style>
