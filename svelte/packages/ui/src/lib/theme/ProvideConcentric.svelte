<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { Length, Shape } from './css.ts';

	export interface ProvideConcentricProps {
		/** What takes its corners from this one's. */
		children?: Snippet;
		/** The container's own shape. */
		shape: Shape;
		/** The gap between its edge and its content, the same on every side. */
		padding: Length;
	}
</script>

<script lang="ts">
	import { concentricContainer } from './concentric.ts';
	import { styles } from './css.ts';

	let { children, shape, padding }: ProvideConcentricProps = $props();
</script>

<!--
@component
Tells what is inside a container of your own how round the container is, so that
`concentric()` can keep to it.

```svelte
<div class="panel">
	<ProvideConcentric shape="large" padding={12}>
		<Button shape={concentric()}>Continue</Button>
	</ProvideConcentric>
</div>
```

Only for a padding that is the same all round. With an uneven one no corner is
parallel to the container's, so leave this out.
-->
<div class="container" style={styles(concentricContainer(shape, padding))}>
	{@render children?.()}
</div>

<style>
	/* No box of its own. */
	.container {
		display: contents;
	}
</style>
