<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Length } from '../../theme/css.ts';

	export interface ListGroupProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children'> {
		/** The gap between rows. A hairline, where it is left out, so that they read as one thing. */
		spacing?: Length;
		/** Its rows: `ListItem`, `SelectionRow` or any that take a `position`, which they don't need here. */
		children: Snippet;
	}
</script>

<script lang="ts">
	import { provideGroup } from '../../foundation/group-context.ts';
	import { lengthValue, styles } from '../../theme/css.ts';

	let { spacing, children, class: className, style, ...rest }: ListGroupProps = $props();

	provideGroup();
</script>

<!--
@component
Rows that read as one: the first and last have the group's corners, and those that
meet are nearly square. Each row works out where it is.

```svelte
<ListGroup>
	<ListItem label="Perth Underground" supporting="Platform 2" onclick={open} />
	<ListItem label="Elizabeth Quay" supporting="Stand C" onclick={open} />
</ListGroup>
```
-->
<div {...rest} class={['k-group', className]} style={styles({ '--_spacing': lengthValue(spacing) }, style)}>
	{@render children()}
</div>

<style>
	div {
		/* Its own, and not that of a group it is in. */
		--_spacing: initial;
		display: flex;
		flex-direction: column;
		gap: var(--_spacing, var(--k-list-item-spacing));
	}
</style>
