<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Colour, Length } from '../../theme/css.ts';

	export interface StepProgressProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children' | 'role'> {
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
		/** How thick the bar is. */
		height?: Length;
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
	import { noGap, stepShares, stepsAt } from './progress.ts';
	import { spokenName } from '../../interaction/spoken-name.ts';

	let {
		current,
		total,
		'aria-label': label,
		working = false,
		stepProgress,
		colour = 'primary',
		trackColour,
		height = 4,
		weights,
		gap = 4,
		class: className,
		style,
		...rest
	}: StepProgressProps = $props();

	const theme = useTheme();
	const steps = $derived(stepsAt(current, total, working, stepProgress));
	const shares = $derived(stepShares(total, weights));
	const delay = chaseDelay(() => steps.filled);
	const words = $derived(
		current === null
			? theme.strings.inProgress
			: theme.strings.stepOfCount(theme.formats.quantity(current), theme.formats.quantity(total), working || stepProgress !== undefined),
	);
</script>

<!--
@component
How far through a set of steps something is: a bar in as many pieces as there are steps.

```svelte
<StepProgress current={2} total={5} />
<StepProgress current={2} total={5} working />
```
-->
{#if total > 0}
	<div
		{...rest}
		role="progressbar"
		aria-label={label ?? words}
		aria-valuemin={current === null ? undefined : 0}
		aria-valuemax={current === null ? undefined : total}
		aria-valuenow={steps.value}
		aria-valuetext={current === null ? undefined : label === undefined ? theme.formats.percent((steps.value ?? 0) / total) : words}
		{@attach spokenName}
		class={['steps', className]}
		data-indeterminate={current === null ? '' : undefined}
		style={styles(
			{
				'--_colour': colourValue(colour),
				'--_track': colourValue(trackColour),
				'--_height': lengthValue(height),
				'--_gap': noGap(gap) ? '0px' : lengthValue(gap),
				'--_seam': noGap(gap) ? 1 : 0,
				'--k-steps-filled': steps.filled,
				'--k-steps-melt': current === null ? 1 : 0,
				'--_chase-delay': `${delay.value}ms`,
			},
			style,
		)}
	>
		{#each shares as share, index (index)}
			<span class="step" style:--_index={index} style:flex-grow={share}>
				{#if current === null}
					{#if index === 0}<span class="rest k-chase-rest"></span>{/if}
				{:else if index === steps.busy}
					{#key `${current}/${total}`}
						<span class="k-chase k-chase-bar"></span>
						<span class="k-chase k-chase-bar"></span>
					{/key}
					<span class="rest k-chase-rest"></span>
				{:else}
					<span class="fill"></span>
				{/if}
			</span>
		{/each}
		{#if current === null}
			<span class="k-chase k-chase-bar"></span>
			<span class="k-chase k-chase-bar"></span>
		{/if}
	</div>
{/if}

<style>
	.steps {
		/* Its own, and not that of a gauge it is in. */
		--_track: initial;
		/* How far a step goes under its neighbours, so that there is no notch between their round ends. */
		--_reach: calc(min(var(--k-shape-capsule), var(--_height) / 2) * max(var(--_seam), var(--k-steps-melt)));
		position: relative;
		isolation: isolate;
		display: flex;
		gap: calc(var(--_gap) * (1 - var(--k-steps-melt)));
		width: 100%;
		height: var(--_height);
		transition:
			--k-steps-filled var(--k-motion-spring-default),
			--k-steps-melt var(--k-motion-tween-default);
	}

	.step {
		--_before: var(--_reach);
		--_after: var(--_reach);
		position: relative;
		flex: 0 1 0;
		min-width: 0;
	}

	.step:first-of-type {
		--_before: 0px;
	}

	/* The bars that chase along the whole row come after the last step, so it isn't the last of its type. */
	.step:nth-last-of-type(1),
	.steps[data-indeterminate] .step:nth-last-of-type(3) {
		--_after: 0px;
	}

	/* Every track is under every fill, so that a step's doesn't cover the end of the one before. */
	.step::before {
		content: '';
		position: absolute;
		inset-block: 0;
		inset-inline: calc(-1 * var(--_before)) calc(-1 * var(--_after));
		border-radius: var(--k-shape-capsule);
		background: var(--_track, color-mix(in srgb, var(--k-colour-inactive) calc(var(--k-high-contrast) * 100%), var(--k-colour-outline)));
	}

	.fill,
	.rest {
		position: absolute;
		z-index: 1;
		inset-block: 0;
		inset-inline-start: calc(-1 * var(--_before));
		border-radius: var(--k-shape-capsule);
		background: var(--_colour);
	}

	.rest {
		width: calc(35% + var(--_before));
	}

	/* Round where the filling stops. It goes under the next step only once that has some of its own to cover it. */
	.fill {
		--_much: clamp(0, var(--k-steps-filled) - var(--_index), 1);
		--_some: min(1, var(--_much) * 100000);
		--_past: clamp(0, (var(--k-steps-filled) - var(--_index) - 1) * 100000, 1);
		width: calc(var(--_much) * 100% + var(--_before) * var(--_some) + var(--_after) * var(--_past));
	}

	.steps .k-chase-bar {
		z-index: 1;
	}
</style>
