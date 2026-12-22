<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';

	export interface ToolbarDividerProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {}
</script>

<script lang="ts">
	import HorizontalDivider from '../../foundation/HorizontalDivider.svelte';
	import VerticalDivider from '../../foundation/VerticalDivider.svelte';
	import { styles } from '../../theme/css.ts';
	import { toolbarOrientation } from './toolbar.ts';

	const upright = toolbarOrientation() === 'horizontal';

	let { style, ...rest }: ToolbarDividerProps = $props();
</script>

<!--
@component
Parts one cluster of a toolbar's actions from the next. It goes across the bar it
is in, whichever way that runs.

```svelte
<ToolbarDivider />
```
-->
<!-- Shorter than the bar, or it would read as two bars pushed together. -->
{#if upright}
	<VerticalDivider {...rest} style={styles({ 'align-self': 'center', height: '20px', 'margin-inline': 'var(--k-spacing-xxs)' }, style)} />
{:else}
	<HorizontalDivider {...rest} style={styles({ 'align-self': 'center', width: '20px', 'margin-block': 'var(--k-spacing-xxs)' }, style)} />
{/if}
