<!-- An icon from its paths: a plain `<svg>`, as there may be thousands of them, and no component to import for each. -->
<script lang="ts">
	import type { GlyphPath } from './icon-index.ts';

	let { paths }: { paths: readonly GlyphPath[] | undefined } = $props();
</script>

{#if paths}
	<svg viewBox="0 0 24 24" fill="none" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
		{#each paths as path, at (at)}
			<path
				d={path.d}
				fill={path.fill ? 'currentColor' : undefined}
				stroke={path.stroke ? 'currentColor' : undefined}
				fill-rule={path.evenOdd ? 'evenodd' : undefined}
				opacity={path.opacity}
			/>
		{/each}
	</svg>
{:else}
	<span></span>
{/if}

<style>
	svg,
	span {
		display: block;
		width: 100%;
		height: 100%;
	}
	/* Where it will be. Still, because a page of a hundred that shimmer is a lot of movement for a moment's wait. */
	span {
		border-radius: var(--k-shape-extra-small);
		background: var(--k-colour-surface-sunken);
	}
</style>
