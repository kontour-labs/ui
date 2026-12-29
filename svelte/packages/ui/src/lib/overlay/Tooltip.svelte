<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { OverlayAlignment, OverlaySide } from './anchoring.ts';

	/**
	 * What a tooltip's bubble looks like.
	 *
	 * - `plain`: a word or a line about a control. Dark on a light page, with an
	 *   arrow to what it is about.
	 * - `card`: something to read off, such as a chart's values. The ground a menu
	 *   is on, standing a little off what it is about, with no arrow.
	 */
	export type TooltipStyle = 'plain' | 'card';

	/** `class`, `style` and the rest go on the bubble. */
	export interface TooltipProps extends Omit<HTMLAttributes<HTMLElement>, 'children'> {
		/** What it says: words, and an `<Icon>` before them. */
		children: Snippet;
		/** Bind it, or close it from `onDismissRequest`. */
		visible?: boolean;
		/** Which side of the control it is on. Another, where there is no room. */
		side?: OverlaySide;
		/** How it lines up with the control along that side. */
		alignment?: OverlayAlignment;
		/** The reader wants it gone. Given, it is what sets `visible`. Left out, a bound `visible` is set for you. */
		onDismissRequest?: () => void;
		/** A few words on a dark ground, or a card with room for more. */
		tooltipStyle?: TooltipStyle;
	}
</script>

<script lang="ts">
	import TooltipOverlay from './TooltipOverlay.svelte';
	import { writtenIn } from './written-in.ts';

	let { children, visible = $bindable(false), side = 'top', alignment = 'centre', onDismissRequest, tooltipStyle = 'plain', ...rest }: TooltipProps = $props();

	let marker = $state<HTMLElement>();
	const about = () => writtenIn(marker);
	const control = () => about()?.querySelector<HTMLElement>('a[href], button, input, select, textarea, [tabindex]') ?? about();
</script>

<!--
@component
A tooltip that you show and hide, about what it is written in:

```svelte
<span>
	<IconButton icon={IconRoute} aria-label="Show route" onclick={show} />
	<Tooltip bind:visible={firstRun}>Tap to see the whole route</Tooltip>
</span>
```

For one that comes when a control is pointed at, put `{@attach tooltip('Show route')}`
on the control.
-->
<span bind:this={marker} hidden></span>

<TooltipOverlay
	{...rest}
	{visible}
	content={children}
	anchor={about}
	describes={control}
	{side}
	{alignment}
	{tooltipStyle}
	onDismiss={() => {
		if (onDismissRequest) onDismissRequest();
		else visible = false;
	}}
/>
