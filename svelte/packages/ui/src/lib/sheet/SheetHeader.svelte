<!-- Stands in until the real one is merged. -->
<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	export interface SheetHeaderProps extends Omit<HTMLAttributes<HTMLDivElement>, 'title'> { title: string; supporting?: string; actions?: Snippet }
</script>
<script lang="ts">
	let { title, supporting, actions, ...rest }: SheetHeaderProps = $props();
</script>

<div data-k-sheet-header {...rest} style="display:flex;justify-content:space-between;align-items:center;padding:0 16px 12px">
	<div><h2 class="k-type-title-large">{title}</h2><div class="k-type-body-small">{supporting}</div></div>
	{@render actions?.()}
</div>
