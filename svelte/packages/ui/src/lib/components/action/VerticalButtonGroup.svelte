<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Shape } from '../../theme/css.ts';
	import type { ButtonSize, ButtonVariant } from './button.ts';

	export interface VerticalButtonGroupProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** A `ButtonGroupItem` for each action. */
		children: Snippet;
		/** Switches off every button in it. One by itself is the item's own `disabled`. */
		disabled?: boolean;
		/** Every button's, so that the group can't end up ragged. */
		size?: ButtonSize;
		/** Every button's. A joined group is a strong shape already, and solid buttons in a row read as a wall. */
		variant?: ButtonVariant;
		/** The outside corners. The ones that meet a neighbour are nearly square. */
		shape?: Shape;
	}
</script>

<script lang="ts">
	import { provideButtonGroup } from './button-group.ts';

	let { children, disabled = false, size = 'medium', variant = 'tertiary', shape = 'control', class: className, ...rest }: VerticalButtonGroupProps = $props();

	provideButtonGroup({
		get disabled() {
			return disabled;
		},
		get size() {
			return size;
		},
		get variant() {
			return variant;
		},
		get shape() {
			return shape;
		},
	});
</script>

<!--
@component
A `ButtonGroup` from top to bottom, for the side of something: a map’s zoom, a
canvas’s tools. Every button is as wide as the widest.

```svelte
<VerticalButtonGroup aria-label="Zoom">
	<ButtonGroupItem icon={IconPlus} aria-label="Zoom in" onclick={zoomIn} />
	<ButtonGroupItem icon={IconMinus} aria-label="Zoom out" onclick={zoomOut} />
</VerticalButtonGroup>
```
-->
<div role="group" {...rest} class={['k-joined', className]} data-orientation="vertical">
	{@render children()}
</div>
