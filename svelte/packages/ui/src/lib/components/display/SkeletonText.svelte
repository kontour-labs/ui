<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Length } from '../../theme/css.ts';

	export interface SkeletonTextProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** How many lines the words are likely to be. The last is shorter than the rest. */
		lines?: number;
		/** How tall each bar is, which is less than the line it stands for. */
		lineHeight?: Length;
		/** How much of the width the last line has, where there is more than one. */
		lastLineFraction?: number;
	}
</script>

<script lang="ts">
	import { lengthValue, styles } from '../../theme/css.ts';
	import Skeleton from './Skeleton.svelte';

	let { lines = 3, lineHeight = 12, lastLineFraction = 0.6, class: className, ...rest }: SkeletonTextProps = $props();
</script>

<!--
@component
A paragraph that hasn't arrived. `style="gap: 12px"` is the space between its lines.

```svelte
<SkeletonText lines={2} />
```
-->
<div {...rest} aria-hidden="true" class={['lines', className]}>
	{#each { length: lines } as _, index (index)}
		<Skeleton
			shape="capsule"
			style={styles({ height: lengthValue(lineHeight), width: lines > 1 && index === lines - 1 ? `${lastLineFraction * 100}%` : '100%' })}
		/>
	{/each}
</div>

<style>
	.lines {
		display: flex;
		flex-direction: column;
		gap: 8px;
	}
</style>
