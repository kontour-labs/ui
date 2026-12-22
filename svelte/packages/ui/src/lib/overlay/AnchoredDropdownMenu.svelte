<script lang="ts" module>
	import type { DropdownMenuProps } from './DropdownMenu.svelte';
	import type { Rect } from './anchoring.ts';

	export interface AnchoredDropdownMenuProps extends DropdownMenuProps {
		/** Where in the window it belongs: a `DOMRect`, or what `anchorBounds` says. Without one nothing is shown. */
		anchor: Rect | undefined;
	}
</script>

<script lang="ts">
	import MenuOverlay from './MenuOverlay.svelte';

	let {
		children,
		visible = $bindable(false),
		anchor,
		onDismissRequest,
		side = 'bottom',
		alignment = 'start',
		matchAnchorWidth = false,
		scrim = 'transparent',
		...rest
	}: AnchoredDropdownMenuProps = $props();

	const dismiss = () => {
		if (onDismissRequest) onDismissRequest();
		else visible = false;
	};
</script>

<!--
@component
A `DropdownMenu` beside a rectangle you give it, rather than beside what it is
written in: a point on a map, or a part of the page the menu can't be written
inside.

```svelte
<div {@attach anchorBounds((bounds) => (field = bounds))}>…</div>
<AnchoredDropdownMenu bind:visible={open} anchor={field}>
	<MenuItem label="Share" onclick={share} />
</AnchoredDropdownMenu>
```
-->
<MenuOverlay {...rest} visible={visible && anchor !== undefined} anchor={() => anchor} ondismiss={dismiss} {side} {alignment} {matchAnchorWidth} {scrim} {children} />
