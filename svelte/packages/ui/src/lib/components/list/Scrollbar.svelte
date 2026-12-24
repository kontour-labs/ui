<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { ScrollbarOptions } from './scrollbar.ts';

	export interface ScrollbarProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'>, ScrollbarOptions {
		/** What it scrolls: `bind:this` of the element that does, or `'page'` for the page itself. */
		scroller: HTMLElement | 'page' | undefined;
	}
</script>

<script lang="ts">
	import { styles } from '../../theme/css.ts';
	import { runScrollbar, scrollbarStyles } from './scrollbar.ts';

	let {
		scroller,
		orientation = 'vertical',
		colour,
		thickness,
		hoveredThickness,
		minThumbLength = 32,
		cornerInset,
		alwaysVisible = false,
		contentPadding,
		class: className,
		style,
		...rest
	}: ScrollbarProps = $props();

	let bar: HTMLElement;
	$effect(() => {
		const scrolls = scroller === 'page' ? document.documentElement : scroller;
		if (scrolls) return runScrollbar(bar, scrolls, { orientation, minThumbLength });
	});
</script>

<!--
@component
Where a scroller is in its content, and a handle to move it by, for a bar that isn't
on the scroller's own edge. For one that is, `{@attach scrollbar()}` on the scroller
needs nothing round it.

```svelte
<div style="position: relative">
	<div bind:this={list} style="overflow-y: auto">…</div>
	<Scrollbar scroller={list} />
</div>
```

For the page itself, give it `scroller="page"`, once, in the app's layout and inside
its `OverlayHost`. It is over the page and takes no room from it, so the page doesn't
lose a strip and get it back as a dialog opens and closes.

It is at the end of whatever it is in, which has to be `position: relative`. A screen
reader isn't told of it, since the list says all that it does.
-->
<div
	{...rest}
	bind:this={bar}
	class={['k-scrollbar', className]}
	aria-hidden="true"
	hidden
	data-axis={orientation}
	data-page={scroller === 'page' ? '' : undefined}
	data-k-still={scroller === 'page' ? 'scrollbar' : undefined}
	data-always={alwaysVisible ? '' : undefined}
	style={styles(scrollbarStyles({ colour, thickness, hoveredThickness, cornerInset, contentPadding }), style)}
>
	<div class="k-scrollbar-track"><div class="k-scrollbar-thumb"></div></div>
</div>
