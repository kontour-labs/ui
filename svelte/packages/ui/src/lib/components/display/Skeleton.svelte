<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Shape } from '../../theme/css.ts';

	export interface SkeletonProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** Its corners, which should be those of what is coming. */
		shape?: Shape;
		/** The way the light crosses it, in degrees clockwise from the way the line reads. */
		angle?: number;
	}
</script>

<script lang="ts">
	import { shimmer } from '../../motion/shimmer.ts';
	import { cornerValue, radiusValue, styles } from '../../theme/css.ts';

	let { shape = 'extraSmall', angle = 0, class: className, style, ...rest }: SkeletonProps = $props();
</script>

<!--
@component
Where something will be, while it loads. It has no size of its own: give it the
size of what it stands for.

```svelte
<Skeleton style="width: 180px; height: 20px" />
```

A screen reader passes over it, so say what is loading once, beside it.
-->
<div
	{...rest}
	aria-hidden="true"
	class={['skeleton', className]}
	style={styles(
		{ '--_radius': radiusValue(shape), 'corner-shape': cornerValue(shape), '--_angle': `${angle}deg` },
		`${shimmer()}${style ?? ''}`,
	)}
></div>

<style>
	.skeleton {
		--_way: calc(180deg - (90deg - var(--_angle)) * var(--k-direction, 1));
		flex: none;
		border-radius: var(--_radius);
	}
</style>
