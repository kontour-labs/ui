<script lang="ts" module>
	import type { SVGAttributes } from 'svelte/elements';
	import type { Colour, Length } from '../../theme/css.ts';

	export interface CircularStepProgressProps extends Omit<SVGAttributes<SVGSVGElement>, 'children' | 'role'> {
		/** The step it is on, from 1, or `null` when there is no saying. */
		current: number | null;
		/** How many there are. */
		total: number;
		/** What a screen reader hears. "Step 2 of 5" where it is left out. */
		'aria-label'?: string;
		/** Whether the current step is still being done, which runs a bar along it rather than filling it. */
		working?: boolean;
		/** How far through the current step it is, from 0 to 1, where that is known. It takes the place of `working`. */
		stepProgress?: number;
		/** The steps so far. */
		colour?: Colour;
		/** The steps not yet done. `outline`, and stronger in high contrast, where it is left out. */
		trackColour?: Colour;
		/** The square it is drawn in. */
		size?: Length;
		/** How thick the ring is. */
		strokeWidth?: Length;
		/** How long each step is beside the others, for steps that aren't the same amount of work. One each. */
		weights?: readonly number[];
		/** The space between two steps. With none they run into one another. */
		gap?: Length;
	}
</script>

<script lang="ts">
	import { useTheme } from '../../theme/context.svelte.ts';
	import { colourValue, lengthValue, styles } from '../../theme/css.ts';
	import { chaseDelay } from './chase-delay.svelte.ts';
	import { noGap, restFraction, stepShares, stepsAt, useLineEnds, useSquarePill } from './progress.ts';
	import { spokenName } from '../../interaction/spoken-name.ts';

	let {
		current,
		total,
		'aria-label': label,
		working = false,
		stepProgress,
		colour = 'primary',
		trackColour,
		size = 40,
		strokeWidth = 4,
		weights,
		gap = 4,
		class: className,
		style,
		...rest
	}: CircularStepProgressProps = $props();

	const theme = useTheme();
	const lineEnds = useLineEnds();
	const square = useSquarePill();
	const steps = $derived(stepsAt(current, total, working, stepProgress));
	const shares = $derived(stepShares(total, weights));
	/** Where each step begins, and the last one ends, as a share of the ring. */
	const begins = $derived.by(() => {
		let at = 0;
		return [0, ...shares.map((share) => (at += share))];
	});
	const seamless = $derived(total === 1 || noGap(gap));
	const delay = chaseDelay(() => steps.filled);
	/** A step's place. The two ends of the ring stay where they are, whatever is near them. */
	const where = (index: number) => ({
		style: styles({
			'--_index': index,
			'--_begin': begins[index],
			'--_finish': begins[index + 1],
			'--_begin-moves': index === 0 ? 0 : 1,
			'--_finish-moves': index === total - 1 ? 0 : 1,
		}),
	});
	const words = $derived(
		current === null
			? theme.strings.inProgress
			: theme.strings.stepOfCount(theme.formats.quantity(current), theme.formats.quantity(total), working || stepProgress !== undefined),
	);
</script>

<!--
@component
`StepProgress` round a ring, from twelve o'clock.

```svelte
<CircularStepProgress current={2} total={5} />
<CircularStepProgress current={2} total={5} working />
```
-->
{#if total > 0}
	<svg
		{...rest}
		role="progressbar"
		aria-label={label ?? words}
		aria-valuemin={current === null ? undefined : 0}
		aria-valuemax={current === null ? undefined : total}
		aria-valuenow={steps.value}
		aria-valuetext={current === null ? undefined : label === undefined ? theme.formats.percent((steps.value ?? 0) / total) : words}
		{@attach spokenName}
		class={['k-ring', 'ring', className]}
		data-square={square() && !seamless && current !== null ? '' : undefined}
		style={styles(
			{
				'--_colour': colourValue(colour),
				'--_track': colourValue(trackColour),
				'--_size': lengthValue(size),
				'--_line': lengthValue(strokeWidth),
				'--_gap': seamless ? '0px' : lengthValue(gap),
				'--_seam': seamless ? 1 : 0,
				'--_least': Math.min(...shares),
				'--_ends': lineEnds(),
				'--k-steps-filled': steps.filled,
				'--k-steps-melt': current === null ? 1 : 0,
				'--_chase-delay': `${delay.value}ms`,
			},
			style,
		)}
	>
		<g>
			{#each shares as _, index (index)}
				<rect class="k-ring-part step track" {...where(index)} />
			{/each}
			{#each shares as _, index (index)}
				<g class="step" {...where(index)}>
					{#if current === null}
						{#if index === 0}<rect class="k-ring-part rest k-chase-rest" style:--_much={restFraction} />{/if}
					{:else if index === steps.busy}
						{#key `${current}/${total}`}
							<rect class="k-ring-part chase k-chase" />
							<rect class="k-ring-part chase k-chase" />
						{/key}
						<rect class="k-ring-part rest k-chase-rest" style:--_much={restFraction} />
					{:else}
						<rect class={['k-ring-part', 'fill', { last: index === total - 1 }]} />
					{/if}
				</g>
			{/each}
			{#if current === null}
				<rect class="k-ring-part whole k-chase" />
				<rect class="k-ring-part whole k-chase" />
			{/if}
		</g>
	</svg>
{/if}

<style>
	@property --k-step-start {
		syntax: '<length>';
		inherits: true;
		initial-value: 0px;
	}

	@property --k-step-end {
		syntax: '<length>';
		inherits: true;
		initial-value: 0px;
	}

	.ring {
		/* Its own, and not that of a gauge it is in. */
		--_track: initial;
		/* Half the space between two steps, and never so much that the shortest has no ink. */
		--_half: calc(min(var(--_gap) * (1 - var(--k-steps-melt)), var(--_least) * var(--k-ring-round) / 2) / 2);
		/* How far a step goes under its neighbours, so that there is no notch between their round ends. */
		--_reach: calc(var(--_line) / 2 * var(--_ends) * max(var(--_seam), var(--k-steps-melt)));
		transition:
			--k-steps-filled var(--k-motion-spring-default),
			--k-steps-melt var(--k-motion-tween-default);
	}

	.ring > g {
		transform: scaleX(var(--k-direction, 1));
		transform-origin: center;
	}

	/* Where a step's ink starts and ends, past twelve o'clock. */
	.step {
		--k-step-start: calc(var(--_begin) * var(--k-ring-round) + var(--_half));
		--k-step-end: calc(var(--_finish) * var(--k-ring-round) - var(--_half));
	}

	/*
	 * On a square ring, a space near a corner would leave a stub of a step on the
	 * far side of it. The space moves along to where there is room for more.
	 */
	.ring[data-square] .step {
		--_clear: calc(var(--_half) + var(--_line) * 2.5);
		--_begin-off: calc(var(--_begin) * var(--k-ring-round) - var(--_begin-corner));
		--_begin-corner: calc(round(var(--_begin) * var(--k-ring-round) - var(--k-ring-round) / 8, var(--k-ring-round) / 4) + var(--k-ring-round) / 8);
		--_finish-off: calc(var(--_finish) * var(--k-ring-round) - var(--_finish-corner));
		--_finish-corner: calc(round(var(--_finish) * var(--k-ring-round) - var(--k-ring-round) / 8, var(--k-ring-round) / 4) + var(--k-ring-round) / 8);
		--k-step-start: calc(
			var(--_begin) * var(--k-ring-round) + var(--_half) + var(--_begin-moves) *
				(
					clamp(-1 * var(--_clear), (var(--_begin-off) + 0.001px) * 10000, var(--_clear)) -
						clamp(-1 * var(--_clear), var(--_begin-off), var(--_clear))
				)
		);
		--k-step-end: calc(
			var(--_finish) * var(--k-ring-round) - var(--_half) + var(--_finish-moves) *
				(
					clamp(-1 * var(--_clear), (var(--_finish-off) + 0.001px) * 10000, var(--_clear)) -
						clamp(-1 * var(--_clear), var(--_finish-off), var(--_clear))
				)
		);
	}

	.track {
		--_colour: var(--_track, color-mix(in srgb, var(--k-colour-inactive) calc(var(--k-high-contrast) * 100%), var(--k-colour-outline)));
		--k-ring-from: calc(var(--k-step-start) - var(--_reach));
		--k-ring-to: calc(var(--k-step-end) + var(--_reach));
	}

	/* Round where the filling stops. It goes under the next step only once that has some of its own to cover it. */
	.fill {
		--_much: clamp(0, var(--k-steps-filled) - var(--_index), 1);
		--_past: clamp(0, (var(--k-steps-filled) - var(--_index) - 1) * 100000, 1);
	}

	/* The last one closes the ring, over the start of the first. */
	.fill.last {
		--_past: clamp(0, 2 + (var(--k-steps-filled) - var(--_index) - 1) * 100000, 2);
	}

	.fill,
	.rest {
		--k-ring-from: calc(var(--k-step-start) - var(--_reach) * min(1, var(--_much) * 100000) * min(1, var(--_index)));
		--k-ring-to: calc(var(--k-step-start) + (var(--k-step-end) - var(--k-step-start)) * var(--_much) + var(--_reach) * var(--_past, 0));
	}

	.chase {
		--k-ring-from: calc(var(--k-step-start) + (var(--k-step-end) - var(--k-step-start)) * var(--k-chase-back));
		--k-ring-to: calc(var(--k-step-start) + (var(--k-step-end) - var(--k-step-start)) * var(--k-chase-front));
	}

	.whole {
		--k-ring-from: calc(var(--k-ring-round) * var(--k-chase-back));
		--k-ring-to: calc(var(--k-ring-round) * var(--k-chase-front));
	}
</style>
