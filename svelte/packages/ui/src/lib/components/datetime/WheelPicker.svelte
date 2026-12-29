<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';

	export interface WheelPickerProps<T> extends Omit<HTMLAttributes<HTMLDivElement>, 'children' | 'role'> {
		/** What is on the wheel, top to bottom. */
		items: readonly T[];
		/** Which is chosen. `bind:selectedIndex` keeps yours in step. */
		selectedIndex?: number;
		/** Hears every row the wheel passes, which is what to show. What should happen once is `onSelectedIndexChangeFinished`'s. */
		onSelectedIndexChange?: (index: number) => void;
		/** What a row says, and what a screen reader says for it. The item itself, as text, where it is left out. */
		itemLabel?: (item: T) => string;
		/** It doesn't turn. */
		disabled?: boolean;
		/** How many rows are seen. An odd number, so that one is in the middle. */
		visibleItems?: number;
		/** How tall a row is in pixels, at the least: larger type makes it taller. */
		itemHeight?: number;
		/** Whether it goes round, with no end to reach. For what does go round, as hours and months do. */
		infinite?: boolean;
		/** It has come to rest after the reader turned it: the place for a save or a request. Your own change doesn't call it. */
		onSelectedIndexChangeFinished?: () => void;
	}
</script>

<script lang="ts" generics="T">
	import WheelDrum from './WheelDrum.svelte';

	let {
		selectedIndex = $bindable(0),
		onSelectedIndexChange,
		itemLabel = String,
		visibleItems = 5,
		itemHeight = 40,
		infinite = false,
		onSelectedIndexChangeFinished,
		...rest
	}: WheelPickerProps<T> = $props();

	function change(index: number) {
		if (index === selectedIndex) return;
		selectedIndex = index;
		onSelectedIndexChange?.(index);
	}
</script>

<!--
@component
A wheel of values that comes to rest with one in the middle: quick for changing a
value by a few steps.

```svelte
<WheelPicker items={platforms} bind:selectedIndex aria-label="Platform" />
```

A finger, a trackpad and a mouse all turn it, and so do the arrow keys and typing.
In a form, a `WheelSelect` is the same wheel in a field.
-->
<WheelDrum {...rest} {selectedIndex} {itemLabel} {visibleItems} {itemHeight} {infinite} onSelectedIndexChange={change} onSettled={onSelectedIndexChangeFinished} />
