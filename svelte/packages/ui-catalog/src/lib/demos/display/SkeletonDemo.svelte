<script lang="ts" module>
	import { choice } from '../../knobs.ts';

	export const knobs = [choice('Angle', ['0', '20', '90'])];
	export const also = ['SkeletonText', 'SkeletonListItem'];
</script>

<script lang="ts">
	import { Skeleton, SkeletonListItem, SkeletonText } from '@kontour-labs/ui';
	import type { KnobValues } from '../../knobs.ts';

	let { values }: { values: KnobValues } = $props();
</script>

<div role="status" aria-label="Loading">
	<Skeleton shape="medium" angle={Number(values['Angle'])} style="height: 120px" />
	<SkeletonText />
	{#each { length: 3 }}<SkeletonListItem />{/each}
</div>

<style>
	div {
		display: grid;
		gap: var(--k-spacing-md);
		width: min(320px, 100%);
	}
</style>
