<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';

	export interface ControlGroupProps extends HTMLAttributes<HTMLDivElement> {
		/** The buttons, drawn as one control. */
		children: Snippet;
	}
</script>

<script lang="ts">
	let { children, ...rest }: ControlGroupProps = $props();
</script>

<!--
@component
Floating controls that stand together above a sheet, and one under another
beside it. Each is a `FloatingControl` with a place of its own:

```svelte
<ControlGroup>
	<FloatingControl atFullHeight="beside"><IconButton icon={IconStack2} aria-label="Layers" /></FloatingControl>
	<FloatingControl atFullHeight="beside"><IconButton icon={IconCurrentLocation} aria-label="Recentre" /></FloatingControl>
</ControlGroup>
```
-->
<div {...rest} class={['group', rest.class]}>{@render children()}</div>

<style>
	.group {
		display: flex;
		align-items: flex-start;
		gap: var(--k-spacing-xs);
	}
</style>
