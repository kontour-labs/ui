<script lang="ts">
	let { live }: { live: boolean } = $props();
</script>

<!-- The state is what moves, not the colour. The two ends are the theme's, so a
     theme switch changes them at once and only a change of `live` fades. -->
<span class={['dot', { live }]}></span>

<style>
	@property --lit {
		syntax: '<number>';
		inherits: false;
		initial-value: 0;
	}
	.dot {
		--lit: 0;
		display: block;
		width: 12px;
		height: 12px;
		border-radius: 50%;
		background-color: color-mix(in srgb, var(--k-colour-accent-container) calc(var(--lit) * 100%), var(--k-colour-surface-raised));
		transition: --lit var(--k-motion-tween-fast);
	}
	.live {
		--lit: 1;
	}
</style>
