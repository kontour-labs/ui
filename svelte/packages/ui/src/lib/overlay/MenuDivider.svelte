<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';

	export type MenuDividerProps = Omit<HTMLAttributes<HTMLDivElement>, 'children'>;
</script>

<script lang="ts">
	import HorizontalDivider from '../foundation/HorizontalDivider.svelte';

	let { class: className, ...rest }: MenuDividerProps = $props();
</script>

<!--
@component
A rule between one group of a menu's rows and the next.

It is the menu's own ink, thinned, and not one of the theme's lines: those are
chosen for the page, and on a raised panel the faintest of them can't be seen.
-->
<div {...rest} class={['divider', className]}>
	<HorizontalDivider colour="var(--_line)" />
</div>

<style>
	.divider {
		--_line: color-mix(in srgb, var(--k-colour-outline-subtle) calc(var(--k-high-contrast) * 100%), color-mix(in srgb, currentColor 12%, transparent));
		padding: var(--k-spacing-xxs) var(--k-spacing-xs);
	}
</style>
