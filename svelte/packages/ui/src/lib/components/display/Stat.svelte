<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Slot } from '../../foundation/slot.ts';

	/** Whether a change is a good one, which is not whether it went up: fewer delays are `positive`. */
	export type StatTrend = 'positive' | 'negative' | 'neutral';

	export interface StatProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** What the figure is of. */
		label?: Slot;
		/** The figure. */
		value?: Slot;
		/** A line more about it. */
		supporting?: Slot;
		/** How it has changed. */
		trend?: Slot;
		/** What the change means, which gives it its colour. */
		trendDirection?: StatTrend;
		/**
		 * The whole of it as one sentence, for a screen reader, in place of its
		 * parts one after another. For a figure that sounds wrong as written.
		 */
		announcement?: string;
		/** Which side its lines are lined up on. */
		alignment?: 'start' | 'center' | 'end';
	}
</script>

<script lang="ts">
	import Icon from '../../foundation/Icon.svelte';
	import { isRedacted } from '../../foundation/redaction.ts';
	import SlotContent from '../../foundation/SlotContent.svelte';
	import { useTheme } from '../../theme/context.svelte.ts';

	let {
		label,
		value,
		supporting,
		trend,
		trendDirection = 'neutral',
		announcement,
		alignment = 'start',
		class: className,
		...rest
	}: StatProps = $props();

	const theme = useTheme();
	const redacted = isRedacted();

	/** What it is comes first when it is heard, and the figure first when it is seen. */
	const spoken = $derived(
		announcement ?? theme.strings.sentences([label, value, supporting, trend].filter((it) => typeof it === 'string' && it.trim() !== '') as string[]),
	);
	/** A part that has been said already. A snippet's words aren't known here, so it is left to be read. */
	const said = (part: Slot) => (!redacted() && (announcement !== undefined || typeof part === 'string') ? 'true' : undefined);
	const sentiment = $derived(trendDirection === 'positive' ? theme.icons.success : trendDirection === 'negative' ? theme.icons.danger : undefined);
</script>

<!--
@component
One figure and what it is of.

```svelte
<Stat value="4 min" label="Next departure" supporting="Platform 2" />
<Stat value="94%" label="On time" trend="2% better than last week" trendDirection="positive" />
```
-->
<div {...rest} class={['stat', className]} data-alignment={alignment}>
	{#if spoken && !redacted()}<span class="spoken">{spoken}</span>{/if}
	{#if value}<span class="value k-type-display-small" aria-hidden={said(value)}><SlotContent content={value} /></span>{/if}
	{#if label}<span class="label k-type-label-medium" aria-hidden={said(label)}><SlotContent content={label} /></span>{/if}
	{#if supporting}<span class="supporting k-type-body-small" aria-hidden={said(supporting)}><SlotContent content={supporting} /></span>{/if}
	{#if trend}
		<span class="trend k-type-label-small" data-trend={trendDirection} aria-hidden={said(trend)}>
			{#if sentiment}<span class="sentiment"><Icon icon={sentiment} /></span>{/if}
			<SlotContent content={trend} />
		</span>
	{/if}
</div>

<style>
	.stat {
		position: relative;
		display: flex;
		flex-direction: column;
		align-items: flex-start;
		gap: var(--k-spacing-xxs);
		min-width: 0;
	}

	.stat[data-alignment='center'] {
		align-items: center;
		text-align: center;
	}

	.stat[data-alignment='end'] {
		align-items: flex-end;
		text-align: end;
	}

	.spoken {
		position: absolute;
		width: 1px;
		height: 1px;
		overflow: hidden;
		clip-path: inset(50%);
		user-select: none;
	}

	.value,
	.label,
	.supporting,
	.trend {
		text-box: var(--k-text-box, trim-both text);
	}

	.value {
		max-width: 100%;
		/* Across only: a figure this large is taller than its line in some browsers. */
		overflow-x: clip;
		text-overflow: ellipsis;
		white-space: nowrap;
	}

	.label,
	.supporting {
		display: -webkit-box;
		-webkit-box-orient: vertical;
		-webkit-line-clamp: 2;
		line-clamp: 2;
		overflow: hidden;
	}

	.label {
		color: var(--k-colour-content-muted);
	}

	.supporting {
		color: var(--k-colour-content-subtle);
	}

	.trend {
		--k-icon-size: var(--k-sizing-icon-small);
		display: flex;
		align-items: center;
		gap: var(--k-spacing-xxs);
		color: var(--k-colour-content-muted);
	}

	.trend[data-trend='positive'] {
		color: var(--k-colour-success-solid);
	}

	.trend[data-trend='negative'] {
		color: var(--k-colour-danger-solid);
	}

	/* The colour isn't the only thing that says so, for a reader who has asked for more to tell things apart by. */
	.sentiment {
		width: calc(var(--k-icon-size) * var(--k-high-contrast));
		margin-inline-end: calc(var(--k-spacing-xxs) * (var(--k-high-contrast) - 1));
		overflow: hidden;
	}
</style>
