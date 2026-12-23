<script lang="ts">
	import { fillPattern } from '@kontour-labs/ui';
</script>

<div class="event" style={fillPattern('diagonal', 'color-mix(in srgb, currentColor 25%, transparent)')}>Maybe: lunch</div>

<style>
	.event {
		padding: var(--k-spacing-xs);
		border-radius: var(--k-shape-small);
		background-color: var(--k-colour-info-container);
		color: var(--k-colour-info-on-container);
	}
</style>
