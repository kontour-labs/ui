<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { OverlayAlignment, OverlaySide } from './anchoring.ts';
	import type { ScrimStyle } from './overlay-entry.ts';

	export interface DropdownMenuProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** The rows: `MenuItem`, `MenuDivider`, `MenuSectionHeader`, `MenuActionRow` and `SubMenu`. */
		children: Snippet;
		/** Bind it, or close it from `onDismissRequest`. */
		visible?: boolean;
		/** The reader wants it gone, or has pressed a row. Given, it is what sets `visible`. Left out, a bound `visible` is set for you. */
		onDismissRequest?: () => void;
		/** Which side of its anchor it opens on. Another, where there is no room. */
		side?: OverlaySide;
		/** Which edge of its anchor it lines up with along that side. */
		alignment?: OverlayAlignment;
		/** Whether it is at least as wide as what it belongs to, as a list of choices under a field is. */
		matchAnchorWidth?: boolean;
		/** What is behind it: nothing seen but a press outside closes it, a dimmed page, or a page that can still be used. */
		scrim?: ScrimStyle;
	}
</script>

<script lang="ts">
	import MenuOverlay from './MenuOverlay.svelte';
	import { boundsOf, writtenIn } from './written-in.ts';

	let {
		children,
		visible = $bindable(false),
		onDismissRequest,
		side = 'bottom',
		alignment = 'start',
		matchAnchorWidth = false,
		scrim = 'transparent',
		...rest
	}: DropdownMenuProps = $props();

	let marker = $state<HTMLElement>();
	const dismiss = () => {
		if (onDismissRequest) onDismissRequest();
		else visible = false;
	};
</script>

<!--
@component
A list of things to do, beside the control that opened it. Written inside what
it belongs to:

```svelte
<span>
	<IconButton icon={IconDots} aria-label="More" aria-haspopup="menu" aria-expanded={open} onclick={() => (open = true)} />
	<DropdownMenu bind:visible={open} aria-label="More">
		<MenuItem label="Share" leadingIcon={IconShare} onclick={share} />
		<MenuItem label="Copy stop ID" leadingIcon={IconCopy} onclick={copy} />
		<MenuDivider />
		<MenuItem label="Remove favourite" destructive onclick={remove} />
	</DropdownMenu>
</span>
```

The arrow keys go from row to row, and typing goes to the row that begins with
what is typed. To choose a value for a field use `Select`.
-->
<span bind:this={marker} hidden></span>
<MenuOverlay {...rest} {visible} anchor={() => boundsOf(writtenIn(marker))} ondismiss={dismiss} {side} {alignment} {matchAnchorWidth} {scrim} {children} />
