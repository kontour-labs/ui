<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';

	export interface SkeletonListItemProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** Whether the row will start with an icon or a picture. */
		showLeading?: boolean;
		/** Whether it will have a second line. */
		showSupportingLine?: boolean;
	}
</script>

<script lang="ts">
	import Skeleton from './Skeleton.svelte';

	let { showLeading = true, showSupportingLine = true, class: className, ...rest }: SkeletonListItemProps = $props();
</script>

<!--
@component
A `ListItem` that hasn't arrived.

```svelte
{#each { length: 5 }}<SkeletonListItem />{/each}
```
-->
<div {...rest} aria-hidden="true" class={['row', className]}>
	{#if showLeading}<Skeleton shape="pill" style="width: 40px; height: 40px" />{/if}
	<div class="lines">
		<Skeleton shape="capsule" style="width: 55%; height: 14px" />
		{#if showSupportingLine}<Skeleton shape="capsule" style="width: 80%; height: 12px" />{/if}
	</div>
</div>

<style>
	.row {
		display: flex;
		align-items: center;
		gap: var(--k-spacing-sm);
	}

	.lines {
		flex: 1;
		display: flex;
		flex-direction: column;
		gap: 6px;
	}
</style>
