<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { IconSource } from '../../foundation/index.ts';
	import type { Length } from '../../theme/css.ts';
	import type { ButtonSize } from '../action/button.ts';
	import type { ValueRange } from './value-range.ts';

	export interface StepperProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children' | 'role'> {
		/** The number. `bind:value` keeps yours in step. */
		value?: number;
		/** Hears each change the reader makes. */
		onValueChange?: (value: number) => void;
		/** What is being counted: "Adults". */
		'aria-label': string;
		/** Neither button can be pressed. */
		disabled?: boolean;
		/** The least and the most it goes to. */
		valueRange?: ValueRange;
		/** How much each press changes it by. */
		step?: number;
		/** How large the buttons are. */
		size?: ButtonSize;
		/** The least room the number has. It has room for the longest it can reach anyway, so the buttons never move. */
		valueWidth?: Length;
		/** How the number is written. A whole number as the theme's locale has it, where it is left out. */
		format?: (value: number) => string;
		/** The glyph of the button that takes away. */
		decrementIcon?: IconSource;
		/** The glyph of the button that adds. */
		incrementIcon?: IconSource;
		/** What a screen reader calls the button that takes away. "Decrease" where it is left out. */
		decrementLabel?: string;
		/** What a screen reader calls the button that adds. "Increase" where it is left out. */
		incrementLabel?: string;
		/** Rolls the digits from one number to the next. */
		animateValue?: boolean;
		/** Its name in a form. */
		name?: string;
	}
</script>

<script lang="ts">
	import { untrack } from 'svelte';
	import { clamp } from '../../interaction/clamp.ts';
	import { useFeedback } from '../../interaction/use-feedback.ts';
	import { useTheme } from '../../theme/context.svelte.ts';
	import { lengthValue } from '../../theme/css.ts';
	import IconButton from '../action/IconButton.svelte';
	import AnimatedCounter from '../display/AnimatedCounter.svelte';
	import { onFormReset } from './native-input.ts';
	import { widestCandidates } from './stepper.ts';

	const theme = useTheme();
	const feedback = useFeedback();

	let {
		value = $bindable(0),
		onValueChange,
		'aria-label': label,
		disabled = false,
		valueRange = [0, 99],
		step = 1,
		size = 'medium',
		valueWidth = 40,
		format = (number) => theme.formats.integer(number),
		decrementIcon = theme.icons.dash,
		incrementIcon = theme.icons.plus,
		decrementLabel = theme.strings.decrease,
		incrementLabel = theme.strings.increase,
		animateValue = false,
		name,
		class: className,
		...rest
	}: StepperProps = $props();

	const range = $derived.by(() => {
		if (valueRange[1] < valueRange[0]) {
			throw new Error(
				`Stepper was given an empty valueRange ([${valueRange.join(', ')}]). It needs at least one value to show. ` +
					'A range worked out from a count is empty when the count is zero, and then the stepper is best not shown at all.',
			);
		}
		return valueRange;
	});
	const shown = $derived(clamp(value, range[0], range[1]));

	const initial = untrack(() => shown);

	function set(to: number) {
		if (to === shown) return;
		value = to;
		onValueChange?.(to);
	}

	function change(by: number) {
		feedback.tap();
		set(clamp(shown + by, range[0], range[1]));
	}
</script>

<!--
@component
A small whole number, changed one at a time.

```svelte
<Stepper aria-label="Adults" bind:value={adults} valueRange={[1, 9]} />
<Stepper aria-label="Bags" bind:value={bags} valueRange={[0, 4]} format={(n) => (n === 1 ? '1 bag' : `${n} bags`)} />
```

For a number that is quicker to type than to count to, use a text field.
-->
{#snippet stepButton(icon: IconSource, says: string, by: number, possible: boolean)}
	<IconButton {icon} variant="tertiary" {size} aria-label={says} disabled={disabled || !possible} onclick={() => change(by)} />
{/snippet}

<div
	{...rest}
	class={['stepper', className]}
	role="group"
	aria-label={label}
	aria-disabled={disabled || undefined}
	{@attach onFormReset(() => set(initial))}
>
	{@render stepButton(decrementIcon, decrementLabel, -step, shown - step >= range[0])}
	<!-- Said when it changes, which is all a screen reader has to go by. Not an `output`, whose words a form's reset wipes. -->
	<span class="value k-type-title-medium" aria-live="polite" style:min-width={lengthValue(valueWidth)}>
		<span class="now">
			{#if animateValue}<AnimatedCounter value={shown} {format} />{:else}{format(shown)}{/if}
		</span>
		{#each widestCandidates(range, step) as candidate (candidate)}
			<span class={['room', animateValue && 'rolls']} data-text={format(candidate)} aria-hidden="true"></span>
		{/each}
	</span>
	{@render stepButton(incrementIcon, incrementLabel, step, shown + step <= range[1])}
	{#if name}<input type="hidden" {name} value={shown} {disabled} />{/if}
</div>

<style>
	.stepper {
		display: inline-flex;
		align-items: center;
		gap: var(--k-spacing-xxs);
	}
	.value {
		display: grid;
		justify-items: center;
		text-align: center;
		user-select: none;
		-webkit-user-select: none;
	}
	.stepper[aria-disabled] .value {
		color: var(--k-colour-content-disabled);
	}
	.now,
	.room {
		grid-area: 1 / 1;
		white-space: nowrap;
	}
	/* A counter is a box in a line, and would sit on the line's baseline and not in its middle. */
	.now:has(> :global(*)) {
		display: flex;
	}
	/* Room for the longest there will be, written by CSS so that nothing reads it. */
	.room {
		visibility: hidden;
		height: 0;
	}
	/* As the digits that roll are, each as wide as the widest. */
	.room.rolls {
		font-variant-numeric: tabular-nums;
	}
	.room::after {
		content: attr(data-text);
	}
</style>
