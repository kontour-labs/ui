<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Snippet } from 'svelte';
	import type { DropTargetState } from '../../dragdrop/drop-target.svelte.ts';
	import type { Slot } from '../../foundation/slot.ts';
	import type { IconSource } from '../../icons/icon-data.ts';

	export interface DropZoneProps extends Omit<HTMLAttributes<HTMLDivElement>, 'children' | 'title'> {
		/** What may be dropped on it, and how a drag stands with it. */
		state: DropTargetState;
		/** Nothing can be dropped on it. */
		disabled?: boolean;
		/** What it says: "Drop timetables here". */
		title?: Slot;
		/** What it takes, under the title: "PDF or CSV, up to 10 MB". */
		message?: Slot;
		/** An icon over the title. */
		leading?: IconSource;
		/** Another way to do the same, for whoever can't drag: usually a `Button` that opens a `FilePicker`. */
		action?: Snippet;
	}
</script>

<script lang="ts">
	import { dropTarget } from '../../dragdrop/drop-target.svelte.ts';
	import Icon from '../../foundation/Icon.svelte';
	import SlotContent from '../../foundation/SlotContent.svelte';
	import { useTheme } from '../../theme/context.svelte.ts';

	const theme = useTheme();

	let { state: target, disabled = false, title, message, leading, action, class: className, ...rest }: DropZoneProps = $props();

	const status = $derived(disabled ? 'idle' : target.status);
	// Turned away is said by the mark as well as by the colour.
	const icon = $derived(status === 'refused' ? theme.icons.danger : leading);
</script>

<!--
@component
Somewhere to drop files, large enough to be aimed at. Give it an `action` that
does the same with a press: a drag is no use to a keyboard, or on most phones.

```svelte
<DropZone state={timetables} title="Drop timetables here" message="PDF or CSV" leading={IconFileUpload}>
	{#snippet action()}<Button onclick={() => picker.launch()}>Choose files</Button>{/snippet}
</DropZone>
```
-->
<div
	{...rest}
	class={['zone', className]}
	data-status={status}
	data-disabled={disabled ? '' : undefined}
	{@attach dropTarget(target, { disabled })}
>
	<!-- CSS leaves the length of a dash to the browser, and they don't agree. -->
	<svg class="dashes" aria-hidden="true"><rect /></svg>
	{#if icon}<span class="mark"><Icon {icon} size={40} /></span>{/if}
	{#if title}<div class="title k-type-title-medium"><SlotContent content={title} /></div>{/if}
	{#if message}<div class="message k-type-body-medium"><SlotContent content={message} /></div>{/if}
	{#if action}<div class="action">{@render action()}</div>{/if}
</div>

<style>
	.zone {
		--_edge: var(--k-colour-outline-strong);
		--_ground: transparent;
		--_text: var(--k-colour-content);
		--_quiet: var(--k-colour-content-muted);
		--_icon: var(--k-colour-content-subtle);
		--_width: calc(
			var(--k-sizing-border-width) + (var(--k-sizing-border-width-strong) - var(--k-sizing-border-width)) * var(--k-high-contrast)
		);
		position: relative;
		display: flex;
		flex-direction: column;
		align-items: center;
		gap: var(--k-spacing-xs);
		box-sizing: border-box;
		width: 100%;
		padding: var(--k-spacing-lg);
		border-radius: var(--k-shape-container);
		corner-shape: var(--k-corner-shape);
		background-color: var(--_ground);
		color: var(--_text);
		text-align: center;
		transition:
			background-color var(--k-motion-tween-fast),
			color var(--k-motion-tween-fast);
	}
	.zone[data-status='available'] {
		--_edge: var(--k-colour-accent-solid);
		--_icon: var(--k-colour-accent-solid);
	}
	.zone[data-status='over'] {
		--_edge: var(--k-colour-accent-solid);
		--_ground: var(--k-colour-accent-container);
		--_text: var(--k-colour-accent-on-container);
	}
	.zone[data-status='refused'] {
		--_edge: var(--k-colour-danger-solid);
		--_ground: var(--k-colour-danger-container);
		--_text: var(--k-colour-danger-on-container);
	}
	.zone:is([data-status='over'], [data-status='refused']) {
		--_width: var(--k-sizing-border-width-strong);
		--_quiet: var(--_text);
		--_icon: var(--_text);
	}
	.zone[data-disabled] {
		--_edge: var(--k-colour-outline-subtle);
		--_text: var(--k-colour-content-disabled);
		--_quiet: var(--_text);
		--_icon: var(--_text);
	}

	/* The whole line, for a drag that is over it. */
	.zone::after {
		content: '';
		position: absolute;
		inset: 0;
		border: var(--_width) solid var(--_edge);
		border-radius: inherit;
		corner-shape: inherit;
		opacity: 0;
		pointer-events: none;
		transition:
			opacity var(--k-motion-tween-fast),
			border-color var(--k-motion-tween-fast);
	}
	.zone:is([data-status='over'], [data-status='refused'])::after {
		opacity: 1;
	}

	.dashes {
		position: absolute;
		inset: 0;
		width: 100%;
		height: 100%;
		overflow: visible;
		pointer-events: none;
		transition: opacity var(--k-motion-tween-fast);
	}
	.zone:is([data-status='over'], [data-status='refused']) > .dashes {
		opacity: 0;
	}
	/* Inside the edge, where a stroke centred on it would be half outside. */
	rect {
		x: calc(var(--_width) / 2);
		y: calc(var(--_width) / 2);
		width: calc(100% - var(--_width));
		height: calc(100% - var(--_width));
		rx: calc(var(--k-shape-container) / var(--k-corner-scale) - var(--_width) / 2);
		fill: none;
		stroke: var(--_edge);
		stroke-width: var(--_width);
		stroke-dasharray: 8px 5px;
		transition: stroke var(--k-motion-tween-fast);
	}

	.mark {
		display: grid;
		margin-block-end: var(--k-spacing-xs);
		color: var(--_icon);
		transition: color var(--k-motion-tween-fast);
	}
	.title,
	.message {
		text-box: var(--k-text-box, trim-both text);
	}
	.message {
		/* Long lines are hard to read centred. */
		max-width: 320px;
		color: var(--_quiet);
		transition: color var(--k-motion-tween-fast);
	}
	.action {
		padding-block-start: var(--k-spacing-sm);
	}
</style>
