<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';

	export interface ChipGroupProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** The chips. */
		children: Snippet;
	}
</script>

<script lang="ts">
	let { children, class: className, ...rest }: ChipGroupProps = $props();
</script>

<!--
@component
Chips side by side, going on to another line when they run out of room.

```svelte
<ChipGroup role="group" aria-label="Show">
	<FilterChip bind:selected={buses}>Buses</FilterChip>
	<FilterChip bind:selected={trains}>Trains</FilterChip>
</ChipGroup>
```

The space between them is `gap`, in your own CSS, and where they start `justify-content`.
-->
<div {...rest} class={['chips', className]}>{@render children()}</div>

<style>
	.chips {
		display: flex;
		flex-wrap: wrap;
		gap: var(--k-spacing-xs);
	}
</style>
