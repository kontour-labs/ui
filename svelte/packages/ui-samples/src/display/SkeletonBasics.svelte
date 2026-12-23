<script lang="ts">
	import { shimmer, Skeleton } from '@kontour-labs/ui';
</script>

<!-- Shaped like the content it stands in for, so nothing moves when the real
	thing arrives. A spinner in the same place would move everything. -->
<div style="display: grid; gap: var(--k-spacing-xs)">
	<Skeleton style="width: 180px; height: 20px" />
	<Skeleton style="width: 120px; height: 16px" />
	<!-- A shape no skeleton comes in, a map tile, with the same sweep, so it
		loads in step with the lines above it. -->
	<div class="tile" style={shimmer()}></div>
</div>

<style>
	.tile {
		width: 96px;
		height: 96px;
		border-radius: var(--k-shape-medium);
	}
</style>
