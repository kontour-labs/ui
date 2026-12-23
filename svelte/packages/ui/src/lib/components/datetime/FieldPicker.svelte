<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Slot } from '../../foundation/slot.ts';

	export interface FieldPickerProps extends Omit<HTMLAttributes<HTMLElement>, 'children' | 'title' | 'draggable'> {
		/** What is being picked: the field's label, usually. */
		title: Slot;
		/** The picker, which is centred. */
		children: Snippet;
		/** Bind it, or close it from `onDismissRequest`. */
		visible?: boolean;
		/** The reader is finished with it. Given, it is what sets `visible`. Left out, a bound `visible` is set for you. */
		onDismissRequest?: () => void;
		/**
		 * Whether a phone's sheet ends in Done and not a close button, for a picker
		 * that takes more than one press. Closing it would seem to throw them away.
		 * A dialog has Done either way.
		 */
		done?: boolean;
	}
</script>

<script lang="ts">
	import { useWindowSizeClass } from '../../adaptive/window-size.svelte.ts';
	import Dialog from '../../overlay/Dialog.svelte';
	import DialogConfirm from '../../overlay/DialogConfirm.svelte';
	import ModalBottomSheet from '../../sheet/ModalBottomSheet.svelte';
	import SheetHeader from '../../sheet/SheetHeader.svelte';
	import { useTheme } from '../../theme/context.svelte.ts';
	import TextButton from '../action/TextButton.svelte';

	let { title, children, visible = $bindable(false), onDismissRequest, done = false, ...rest }: FieldPickerProps = $props();

	const theme = useTheme();
	const size = useWindowSizeClass();

	const dismiss = () => {
		if (onDismissRequest) onDismissRequest();
		else visible = false;
	};
</script>

<!--
@component
Where a `DateField`, `TimeField` or `DateTimeField` opens its picker: a sheet from
the foot of a phone, and a dialog in the middle of anything wider.

```svelte
<DateField value={date} onclick={() => (picking = true)} label="Post date" />

<FieldPicker bind:visible={picking} title="Post date">
	<DatePicker bind:value={date} onValueChange={() => (picking = false)} />
</FieldPicker>
```

The picker sets the value as it is used, so there is no Cancel. The close button,
Done, a press outside and Escape all put it away with the value as it is.
-->
{#snippet finish()}<TextButton onclick={dismiss}>{theme.strings.done}</TextButton>{/snippet}

{#if size.current.width === 'compact'}
	<ModalBottomSheet {...rest} {visible} onDismissRequest={dismiss}>
		{#if done}
			<SheetHeader label={title} onClose={null} actions={finish} />
		{:else}
			<SheetHeader label={title} />
		{/if}
		<div class="picker in-sheet">{@render children()}</div>
	</ModalBottomSheet>
{:else}
	<Dialog {...rest} {visible} {title} onDismissRequest={dismiss}>
		<div class="picker">{@render children()}</div>
		{#snippet actions()}<DialogConfirm onclick={dismiss}>{theme.strings.done}</DialogConfirm>{/snippet}
	</Dialog>
{/if}

<style>
	.picker {
		display: flex;
		flex-direction: column;
		align-items: center;
		width: 100%;
	}
	.in-sheet {
		box-sizing: border-box;
		padding-bottom: var(--k-sheet-bottom);
	}
</style>
