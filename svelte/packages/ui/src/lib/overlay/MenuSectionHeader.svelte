<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Slot } from '../foundation/slot.ts';

	export interface MenuSectionHeaderProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children' | 'title'> {
		/** What the items under it have in common. */
		title: Slot;
	}
</script>

<script lang="ts">
	import SlotContent from '../foundation/SlotContent.svelte';

	let { title, class: className, ...rest }: MenuSectionHeaderProps = $props();
</script>

<!--
@component
What the rows after it have in common. The keyboard goes past it, because there
is nothing to do with it.

```svelte
<MenuSectionHeader title="This stop" />
```
-->
<div {...rest} class={['header', 'k-type-label-small', className]}><SlotContent content={title} /></div>

<style>
	:where(.header) {
		--k-icon-size: var(--k-sizing-icon-small);
		padding: var(--k-spacing-xs) var(--k-spacing-sm) var(--k-spacing-xxs);
		color: var(--k-colour-content-muted);
		text-box: var(--k-text-box, trim-both text);
	}
</style>
