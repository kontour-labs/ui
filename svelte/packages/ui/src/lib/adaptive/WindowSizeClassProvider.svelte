<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';

	export interface WindowSizeClassProviderProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** What lays itself out by the size of this box and not of the window. */
		children: Snippet;
	}
</script>

<script lang="ts">
	import type { Attachment } from 'svelte/attachments';
	import { provideRegionSize } from './window-size.svelte.ts';

	let { children, ...rest }: WindowSizeClassProviderProps = $props();

	const region = provideRegionSize();
	const measured: Attachment<HTMLElement> = (element) => {
		const measure = () => region.measure(element.clientWidth, element.clientHeight);
		measure();
		const watching = new ResizeObserver(measure);
		watching.observe(element);
		return () => watching.disconnect();
	};
</script>

<!--
@component
Measures itself, and makes that the size class of everything inside, so that a
pane or a frame lays out against the room it has and not the window's:

```svelte
<WindowSizeClassProvider style="height: 100%">
	<Screen />
</WindowSizeClassProvider>
```

The window needs none. It is a size container too, called `k-window`, for CSS that
would rather ask with `@container k-window (width >= 600px)`.
-->
<div {...rest} {@attach measured} data-k-window>
	{@render children()}
</div>

<style>
	:where([data-k-window]) {
		container: k-window / inline-size;
	}
</style>
