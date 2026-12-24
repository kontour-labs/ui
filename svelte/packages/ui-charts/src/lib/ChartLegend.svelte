<script lang="ts">
	import { Text, useFeedback } from '@kontour-labs/ui';
	import { hapticPress } from '@kontour-labs/ui/internal';
	import type { ChartColours } from './looks.ts';
	import type { ChartModel } from './model.ts';
	import type { CellScale } from './resolve.ts';
	import type { ChartSeriesVisibilityState } from './series-visibility.svelte.ts';
	import { seriesKey } from './series.ts';
	import Swatch from './Swatch.svelte';

	interface Props {
		model: ChartModel;
		colours: ChartColours;
		patterns: boolean;
		/** Whether each is on a line of its own. */
		stacked: boolean;
		disabled: boolean;
		scale?: CellScale;
		visibility?: ChartSeriesVisibilityState;
	}
	let { model, colours, patterns, stacked, disabled, scale, visibility }: Props = $props();

	const feedback = useFeedback();
	const named = $derived(model.series.filter((it) => it.name.trim()));
</script>

<!--
	Kept from a screen reader, which has heard every series in the chart's summary:
	except where each entry is a checkbox that hides its series.
-->
<div class={['legend', { stacked }]} data-chart-legend>
	{#each named as series (seriesKey(series))}
		{const shown = $derived(visibility?.isShown(series) ?? true)}
		{#if visibility}
			<label class={['entry k-type-label-medium', { off: !shown, disabled }]}>
				<input
					type="checkbox"
					{@attach hapticPress}
					checked={shown}
					{disabled}
					onchange={(event) => {
						const on = event.currentTarget.checked;
						feedback.toggle(on);
						if (on) visibility.show(series);
						else visibility.hide(series);
					}}
				/>
				<Swatch {model} {series} {colours} {patterns} {shown} />
				<span>{series.name}</span>
			</label>
		{:else}
			<span class="entry k-type-label-medium" aria-hidden="true"><Swatch {model} {series} {colours} {patterns} /><span>{series.name}</span></span>
		{/if}
	{/each}
	{#if scale}
		<span class="entry" aria-hidden="true">
			<Text textStyle="labelMedium">{scale.write(scale.low)}</Text>
			<span class="ramp" style:--_ramp={colours.ramp.join(', ')}></span>
			<Text textStyle="labelMedium">{scale.write(scale.high)}</Text>
		</span>
	{/if}
</div>

<style>
	.legend {
		display: flex;
		flex-wrap: wrap;
		gap: var(--k-spacing-xxs) var(--k-spacing-sm);
	}
	.stacked {
		flex-flow: column;
		align-items: flex-start;
	}
	.entry {
		position: relative;
		display: inline-flex;
		align-items: center;
		gap: var(--k-spacing-xxs);
		min-width: 0;
	}
	label {
		cursor: pointer;
		border-radius: var(--k-shape-extra-small);
		-webkit-tap-highlight-color: transparent;
	}
	/* A finger's reach, with no room kept for it: the rows are as close as they are without. */
	label::before {
		content: '';
		position: absolute;
		inset: calc(var(--k-spacing-xxs) / -2) calc(var(--k-spacing-sm) / -2);
	}
	.disabled {
		cursor: default;
	}
	/* Its swatch says that it is hidden. Its name is still there to be read. */
	.off {
		color: var(--k-colour-content-muted);
	}
	input {
		position: absolute;
		inset: 0;
		margin: 0;
		opacity: 0;
		pointer-events: none;
	}
	label:has(> input:focus-visible) {
		outline: var(--k-sizing-focus-ring-width) solid var(--k-colour-focus-ring);
		outline-offset: var(--k-sizing-focus-ring-offset);
	}
	.ramp {
		width: 72px;
		height: 12px;
		border-radius: var(--k-shape-extra-small);
		background: linear-gradient(calc(90deg * var(--k-direction, 1)) in oklab, var(--_ramp));
	}
</style>
