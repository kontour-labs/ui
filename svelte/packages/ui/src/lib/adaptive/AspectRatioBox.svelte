<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';

	export interface AspectRatioBoxProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** Its width over its height: `16 / 9`. */
		ratio: number;
		/** Where content smaller than the box goes, as `place-items` has it: `'center'`, `'end start'`. */
		contentAlignment?: string;
		/** Takes its width from its height, for a box whose height is what the layout decides. */
		matchHeightConstraintsFirst?: boolean;
		/** What fills it. */
		children?: Snippet;
	}
</script>

<script lang="ts">
	import { styles } from '../theme/css.ts';

	let { ratio, contentAlignment = 'center', matchHeightConstraintsFirst = false, children, class: className, style, ...rest }: AspectRatioBoxProps = $props();
</script>

<!--
@component
Keeps its shape while the layout decides its width, so that a page doesn't move
when the picture in it arrives.

```svelte
<AspectRatioBox ratio={16 / 9}><img src={map} alt="The route" /></AspectRatioBox>
```
-->
<div
	{...rest}
	class={['box', className]}
	data-by-height={matchHeightConstraintsFirst ? '' : undefined}
	style={styles({ 'aspect-ratio': String(ratio), 'place-items': contentAlignment }, style)}
>
	{@render children?.()}
</div>

<style>
	.box {
		display: grid;
		grid-template: minmax(0, 1fr) / minmax(0, 1fr);
		/* Without it, tall content would win over the shape. */
		min-height: 0;
		min-width: 0;
		overflow: hidden;
	}
	.box[data-by-height] {
		height: 100%;
		width: auto;
		justify-self: start;
	}
</style>
