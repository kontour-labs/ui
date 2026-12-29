<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { IconSource } from '../../foundation/index.ts';
	import type { Length } from '../../theme/css.ts';
	import type { RatingColours } from './rating.ts';

	export interface RatingProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children' | 'role'> {
		/** The score, 0 to `count`. Any fraction of a mark can be shown. `bind:value` keeps yours in step. */
		value?: number;
		/** Hears each change the reader makes, a drag's as it goes. */
		onValueChange?: (value: number) => void;
		/** Hears when they have finished: a finger lifted, or a key pressed. Where to save it. */
		onValueChangeFinished?: () => void;
		/** What is being scored: "Your rating", "Average rating". */
		'aria-label': string;
		/** Shows a score and doesn't ask for one. */
		readonly?: boolean;
		/** No score can be given. */
		disabled?: boolean;
		/** How many marks. */
		count?: number;
		/** Whether a half can be chosen. */
		allowHalf?: boolean;
		/** Whether pressing the score again takes it away. */
		allowZero?: boolean;
		/** A mark not reached. An outline star where it is left out. */
		icon?: IconSource;
		/** One that is. A solid star where it is left out. */
		filledIcon?: IconSource;
		/** How large each mark is. The theme's large icon where it is left out. */
		markSize?: Length;
		/** The marks' colours. Any left out is the theme's. */
		colours?: Partial<RatingColours>;
		/** How the score is said. "3 out of 5" where it is left out. */
		stateDescription?: (value: number) => string;
		/** Its name in a form. */
		name?: string;
		/** A form can't be sent until a score is given. */
		required?: boolean;
	}
</script>

<script lang="ts">
	import { hapticSurface } from '@kontour-labs/haptics';
	import { onMount, untrack } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import Icon from '../../foundation/Icon.svelte';
	import { clamp } from '../../interaction/clamp.ts';
	import { boundaryHysteresis, DetentTicker, stickyPick } from '../../interaction/detents.ts';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { colourValue, lengthValue, styles } from '../../theme/css.ts';
	import { dragSlop } from './drag.ts';
	import { choiceEarly, onFormReset, settleChoice } from './native-input.ts';
	import { ratingAt, ratingKeyTarget } from './rating.ts';

	const uid = $props.id();
	const theme = useTheme();
	const feedback = useFeedback();
	const ticker = new DetentTicker();

	let {
		value = $bindable(0),
		onValueChange,
		onValueChangeFinished,
		'aria-label': label,
		readonly = false,
		disabled = false,
		count = 5,
		allowHalf = false,
		allowZero = true,
		icon,
		filledIcon,
		markSize,
		colours,
		stateDescription,
		name = `${uid}-score`,
		required = false,
		id = uid,
		class: className,
		style,
		...rest
	}: RatingProps = $props();

	let group: HTMLElement | undefined = $state();
	const score = $derived(clamp(value, 0, count));
	const chosen = $derived(Math.ceil(score) - 1);
	const marks = $derived(Array.from({ length: count }, (_, index) => index));

	const outOf = (written: string) => theme.strings.outOf(written, theme.formats.quantity(count));
	const written = (number: number) => (Number.isInteger(number) ? theme.formats.integer(number) : theme.formats.decimal(number, 1));
	const spoken = $derived(stateDescription ? stateDescription(score) : outOf(written(score)));

	const initial = untrack(() => score);
	const early = untrack(() => (readonly ? undefined : choiceEarly(id ?? uid)));
	if (early !== undefined) value = early + 1;
	onMount(() => {
		if (early !== undefined) onValueChange?.(value);
	});

	function change(next: number) {
		if (next !== score) {
			value = next;
			onValueChange?.(next);
		}
		void settleChoice(group ?? null, () => chosen);
	}

	/** Set by a pointer, whose click has nothing left to do. */
	let handled = false;

	/** A press from anything that isn't a pointer: the keyboard, or a screen reader. */
	function click(index: number) {
		if (handled) {
			handled = false;
			void settleChoice(group ?? null, () => chosen);
			return;
		}
		const next = allowZero && index + 1 === score ? 0 : index + 1;
		if (next !== score) feedback.tap();
		change(next);
		onValueChangeFinished?.();
	}

	function key(event: KeyboardEvent, index: number) {
		if (disabled || event.ctrlKey || event.metaKey || event.altKey) return;
		// The browser's own radio ignores a press when it is already the chosen one, which here takes the score away.
		if (event.key === ' ' || event.key === 'Enter') {
			event.preventDefault();
			if (!event.repeat) click(index);
			return;
		}
		const rtl = getComputedStyle(event.currentTarget as HTMLElement).direction === 'rtl';
		const next = ratingKeyTarget(event.key, score, { count, allowHalf, allowZero }, rtl);
		if (next === undefined) return;
		event.preventDefault();
		if (next !== score) {
			feedback.tap();
			change(next);
			onValueChangeFinished?.();
		}
		group?.querySelectorAll('input')[clamp(Math.ceil(next) - 1, 0, count - 1)]?.focus();
	}

	/** A press sets the score as it lands, and a drag carries it along. */
	const scores: Attachment<HTMLElement> = (row) => {
		let pointer: number | undefined;
		let held = -1;
		let onScore = false;
		let [fromX, fromY, furthest] = [0, 0, 0];

		const detentAt = (x: number) => {
			const places = [...row.querySelectorAll('label')].map((mark) => mark.getBoundingClientRect());
			const at = ratingAt(x, places, { count, allowHalf, allowZero }, getComputedStyle(row).direction === 'rtl');
			return at === undefined ? -1 : Math.round(at * 2);
		};
		const set = (x: number, pressing: boolean) => {
			const detent = pressing ? detentAt(x) : stickyPick(held, x, boundaryHysteresis, detentAt);
			if (detent < 0) return;
			held = detent;
			const next = detent / 2;
			if (pressing) {
				ticker.reset();
				onScore = next === score && next > 0;
				if (next !== score) feedback.tap();
			}
			ticker.at(detent);
			if (next !== score) change(next);
		};

		const down = (event: PointerEvent) => {
			if (disabled || event.button !== 0 || pointer !== undefined) return;
			pointer = event.pointerId;
			[fromX, fromY, furthest] = [event.clientX, event.clientY, 0];
			set(event.clientX, true);
			window.addEventListener('pointermove', moved);
			window.addEventListener('pointerup', up);
			window.addEventListener('pointercancel', up);
		};
		const moved = (event: PointerEvent) => {
			if (event.pointerId !== pointer) return;
			furthest = Math.max(furthest, Math.hypot(event.clientX - fromX, event.clientY - fromY));
			set(event.clientX, false);
		};
		const up = (event: PointerEvent) => {
			if (event.pointerId !== pointer) return;
			if (allowZero && event.type === 'pointerup' && onScore && furthest < dragSlop) {
				feedback.tap();
				change(0);
			}
			// Its click, if it has one, comes before anything else does.
			handled = true;
			setTimeout(() => (handled = false));
			stop();
			ticker.reset();
			onValueChangeFinished?.();
		};
		const stop = () => {
			pointer = undefined;
			held = -1;
			window.removeEventListener('pointermove', moved);
			window.removeEventListener('pointerup', up);
			window.removeEventListener('pointercancel', up);
		};
		row.addEventListener('pointerdown', down);
		row.dataset.ready = '';
		return () => {
			row.removeEventListener('pointerdown', down);
			stop();
		};
	};


	const shared = $derived({
		class: ['rating', className],
		style: styles(
			{
				'--_filled': colourValue(colours?.filled),
				'--_empty': colourValue(colours?.empty),
				'--_filled-disabled': colourValue(colours?.filledDisabled),
				'--_empty-disabled': colourValue(colours?.emptyDisabled),
				'--_mark': lengthValue(markSize),
			},
			style,
		),
	});
</script>

<!--
@component
A score out of a few marks, usually stars: to give one, or to show one.

```svelte
<Rating aria-label="Your rating" bind:value={score} onValueChangeFinished={save} />
<Rating aria-label="Average rating" value={4.3} readonly />
```

Pressing the score again takes it away, unless `allowZero` is off.
-->
{#snippet glyphs(index: number)}
	<span class="glyphs" style:--_given={clamp(score - index)} aria-hidden="true">
		<span class="empty"><Icon icon={icon ?? theme.icons.star} size="100%" /></span>
		<span class="filled"><Icon icon={filledIcon ?? theme.icons.starFilled} size="100%" /></span>
	</span>
{/snippet}

{#if readonly}
	<div {...rest} {...shared} {id} role="img" aria-label="{label}, {spoken}">
		{#each marks as index (index)}{@render glyphs(index)}{/each}
	</div>
{:else}
	<div
		{...rest}
		{...shared}
		bind:this={group}
		{id}
		role="radiogroup"
		aria-label={label}
		aria-describedby={`${uid}-said`}
		aria-disabled={disabled || undefined}
		data-asks
		{@attach scores}
		{@attach hapticSurface}
		{@attach onFormReset(() => change(initial))}
	>
		<span id={`${uid}-said`} hidden>{spoken}</span>
		{#each marks as index (index)}
			<label class="mark">
				<input
					class="score"
					type="radio"
					{name}
					{required}
					{disabled}
					value={index === chosen ? score : index + 1}
					checked={index === chosen}
					defaultChecked={index === Math.ceil(initial) - 1}
					aria-label={outOf(theme.formats.integer(index + 1))}
					onclick={() => click(index)}
					onkeydown={(event) => key(event, index)}
				/>
				{@render glyphs(index)}
			</label>
		{/each}
	</div>
{/if}

<style>
	.rating {
		--_filled: var(--k-colour-warning-solid);
		--_empty: var(--k-colour-outline-strong);
		--_filled-disabled: var(--k-colour-content-disabled);
		--_empty-disabled: var(--k-colour-outline);
		--_mark: var(--k-sizing-icon-large);
		--_filled-now: var(--_filled);
		--_empty-now: var(--_empty);
		display: inline-flex;
		align-items: center;
		gap: var(--k-spacing-xxs);
		max-width: 100%;
	}
	.rating[data-asks] {
		min-height: var(--k-sizing-min-touch-target);
		cursor: pointer;
		/* A press is a score already, so it can't also be the start of a scroll. */
		touch-action: none;
		user-select: none;
		-webkit-user-select: none;
		-webkit-tap-highlight-color: transparent;
	}
	.rating[aria-disabled] {
		--_filled-now: var(--_filled-disabled);
		--_empty-now: var(--_empty-disabled);
		cursor: default;
	}

	.mark {
		position: relative;
		display: grid;
		flex: 0 1 auto;
		place-items: center;
		align-self: stretch;
		min-width: 0;
		border-radius: var(--k-shape-small);
		corner-shape: var(--k-corner-shape);
		cursor: inherit;
	}
	.mark:has(> .score:focus-visible) {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}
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

	.glyphs {
		--_fill: var(--_given);
		position: relative;
		display: grid;
		width: var(--_mark);
		max-width: 100%;
		aspect-ratio: 1;
		pointer-events: none;
	}
		.glyphs > span {
		display: grid;
		place-items: center;
		grid-area: 1 / 1;
	}
	.empty {
		color: var(--_empty-now);
	}
	.filled {
		color: var(--_filled-now);
		--_rest: calc(50% - var(--_fill) * 50%);
		/* All of the rest at the end, whichever side that is. */
		clip-path: inset(0 calc(var(--_rest) * (1 + var(--k-direction, 1))) 0 calc(var(--_rest) * (1 - var(--k-direction, 1))));
		transition:
			clip-path var(--k-motion-spring-snappy),
			scale var(--k-motion-spring-bouncy);
	}
	.rating[data-asks] .filled {
		scale: calc(0.92 + 0.08 * min(1, var(--_fill) * 1000));
	}

	/* Chosen before the page's JavaScript arrived, which the marks can work out for themselves. */
	.rating[data-asks]:not([data-ready]):has(.score:checked):not(:has(.score[checked]:checked)) .glyphs {
		--_fill: 0;
	}
	.rating[data-asks]:not([data-ready]):not(:has(.score[checked]:checked)) .mark:is(:has(> .score:checked), :has(~ .mark > .score:checked)) .glyphs {
		--_fill: 1;
	}
</style>
