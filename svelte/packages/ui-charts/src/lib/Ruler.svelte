<script lang="ts">
	import type { ChartMetrics } from './metrics.svelte.ts';

	let { metrics }: { metrics: ChartMetrics } = $props();
</script>

<!-- What a chart measures by: see `ChartMetrics`. -->
<span class="ruler" aria-hidden="true" {@attach metrics.ruler}><span class="k-type-label-small">0</span><span class="k-type-label-medium">0</span></span>

<style>
	.ruler {
		position: absolute;
		visibility: hidden;
		pointer-events: none;
		margin-left: var(--k-spacing-xxs);
		padding: var(--k-shape-extra-small-round) var(--k-sizing-divider-thickness) var(--k-spacing-xs) var(--k-sizing-border-width-strong);
	}
	.ruler > span {
		position: absolute;
	}
</style>
