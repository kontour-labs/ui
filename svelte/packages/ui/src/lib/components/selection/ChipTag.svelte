<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Tone } from '../../theme/tone.ts';
	import '../../theme/tone.css';

	export interface ChipTagProps extends Omit<HTMLAttributes<HTMLSpanElement>, 'children'> {
		/** The count, or a word or two: "3", "New". */
		children: Snippet;
		/** What kind of thing it says. */
		tone?: Tone;
	}
</script>

<script lang="ts">
	let { children, tone = 'neutral', class: className, ...rest }: ChipTagProps = $props();
</script>

<!--
@component
A count or a word at the end of a chip, in a pill of its own.

```svelte
<FilterChip bind:selected={buses}>Buses <ChipTag tone="accent">3</ChipTag></FilterChip>
```

It is part of the chip's name: a screen reader hears "Buses 3".
-->
<span {...rest} class={['tag', 'k-type-label-small', className]} data-k-chip-tag data-k-tone={tone}>{@render children()}</span>

<style>
	.tag {
		--k-icon-size: 12px;
		position: relative;
		display: inline-flex;
		flex: none;
		align-items: center;
		gap: 2px;
		padding: 2px 6px;
		border-radius: var(--k-shape-capsule);
		corner-shape: var(--k-corner-shape-capsule);
		background-color: var(--k-tone-solid);
		color: var(--k-tone-on-solid);
	}
	.tag[data-k-tone='neutral'] {
		background-color: var(--k-chip-tag, var(--k-colour-surface));
		color: var(--k-colour-content-muted);
	}
	:global(:is(:disabled, [aria-disabled='true'], [data-disabled], label:has(> input:disabled))) .tag {
		background-color: var(--k-colour-surface-sunken);
		color: var(--k-colour-content-disabled);
	}
	.tag[data-k-tone='neutral']::after,
	:global(:is(:disabled, [aria-disabled='true'], [data-disabled], label:has(> input:disabled))) .tag::after {
		content: '';
		position: absolute;
		inset: 0;
		border: var(--k-sizing-border-width) solid color-mix(in srgb, var(--k-colour-outline) calc(var(--k-high-contrast) * 100%), transparent);
		border-radius: inherit;
		corner-shape: inherit;
		pointer-events: none;
	}
</style>
