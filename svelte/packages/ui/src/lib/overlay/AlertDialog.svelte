<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Slot } from '../foundation/slot.ts';

	export interface AlertDialogProps extends Omit<HTMLAttributes<HTMLElement>, 'children' | 'title'> {
		/** The question. */
		title?: Slot;
		/** What will happen, and not "Are you sure?". */
		message?: Slot;
		/** Bind it, or close it from `onDismissRequest`. */
		visible?: boolean;
		/** The reader wants it gone, by the cancel button too. Given, it is what sets `visible`. Left out, a bound `visible` is set for you. */
		onDismissRequest?: () => void;
		/** The answer it is asking for: "Delete". It is there once `onConfirm` is given too. */
		confirmLabel?: string;
		/** They answered. It closes the dialog, or doesn't. */
		onConfirm?: () => void;
		/** "Cancel", in the theme's words, where it is left out. `null` for no such button. */
		cancelLabel?: string | null;
		/** A third way out, "Don't save" beside "Save" and "Cancel". It is there once `onNeutral` is given too. */
		neutralLabel?: string;
		/** They took the third way out. Close the dialog here. */
		onNeutral?: () => void;
		/** Draws the confirm in the danger tone, for what can't be undone. */
		destructive?: boolean;
		/** Buzzes once as it opens, where it is `destructive`. */
		hapticWarning?: boolean;
		/** Whether a press outside or Escape closes it. */
		dismissible?: boolean;
	}
</script>

<script lang="ts">
	import SlotContent from '../foundation/SlotContent.svelte';
	import { useTheme } from '../theme/context.svelte.ts';
	import { warnOnArrival } from './dialog-parts.svelte.ts';
	import Dialog from './Dialog.svelte';
	import DialogCancel from './DialogCancel.svelte';
	import DialogConfirm from './DialogConfirm.svelte';
	import DialogNeutral from './DialogNeutral.svelte';

	const theme = useTheme();
	const id = $props.id();

	let {
		title,
		message,
		visible = $bindable(false),
		confirmLabel,
		onConfirm,
		cancelLabel = theme.strings.cancel,
		neutralLabel,
		onNeutral,
		destructive = false,
		hapticWarning = destructive,
		dismissible = true,
		...rest
	}: AlertDialogProps = $props();

	warnOnArrival(
		() => visible,
		() => destructive && hapticWarning,
	);

	const neutral = $derived(neutralLabel !== undefined && onNeutral !== undefined);
	const confirm = $derived(confirmLabel !== undefined && onConfirm !== undefined);
	// Read, and reached with Tab, in the order they are seen in: the way out last where it has a line of its own.
	const cancelLast = $derived(neutral && confirm);
</script>

<!--
@component
A question, and the buttons that answer it.

```svelte
<AlertDialog
	bind:visible={asking}
	title="Remove this favourite?"
	message="Perth Underground will be taken off your home screen."
	confirmLabel="Remove"
	onConfirm={() => {
		remove();
		asking = false;
	}}
	destructive
/>
```

To wait for the answer where it is needed, use a `ConfirmHost`. For a question
with a field in it, a `Dialog` with `actions` has the same buttons.
-->
{#snippet cancel()}
	{#if cancelLabel !== null}<DialogCancel>{cancelLabel}</DialogCancel>{/if}
{/snippet}

{#snippet actions()}
	{#if neutral}<DialogNeutral onclick={() => onNeutral?.()}>{neutralLabel}</DialogNeutral>{/if}
	{#if !cancelLast}{@render cancel()}{/if}
	<!-- Warned of above, once for each question, and not again by the button. -->
	{#if confirm}<DialogConfirm {destructive} hapticWarning={false} onclick={() => onConfirm?.()}>{confirmLabel}</DialogConfirm>{/if}
	{#if cancelLast}{@render cancel()}{/if}
{/snippet}

<Dialog
	role="alertdialog"
	aria-describedby={message === undefined ? undefined : `${id}-message`}
	{...rest}
	bind:visible
	{dismissible}
	{title}
	actions={neutral || confirm || cancelLabel !== null ? actions : undefined}
>
	{#if message !== undefined}
		<div id="{id}-message" class="message k-type-body-medium"><SlotContent content={message} /></div>
	{/if}
</Dialog>

<style>
	.message {
		color: var(--k-colour-content-muted);
		text-box: var(--k-text-box, trim-both text);
		overflow-wrap: break-word;
	}
</style>
