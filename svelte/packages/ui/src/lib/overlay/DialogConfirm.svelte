<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLButtonAttributes } from 'svelte/elements';

	export interface DialogConfirmProps extends Omit<HTMLButtonAttributes, 'children' | 'disabled'> {
		/** What it does: "Save", "Delete", "Send". */
		children: Snippet;
		/** `true` until the form can be sent, which says that it isn't done yet. */
		disabled?: boolean;
		/** In the danger tone, for an answer that can't be undone. */
		destructive?: boolean;
		/** A spinner in place of the label while the answer is acted on, and no second press meanwhile. */
		loading?: boolean;
		/**
		 * Buzzes once as the dialog arrives, where the answer is `destructive`. Off
		 * for a dialog that opens often enough for a warning to become wallpaper.
		 */
		hapticWarning?: boolean;
	}
</script>

<script lang="ts">
	import Button from '../components/action/Button.svelte';
	import { useDialog, warnOnArrival } from './dialog-parts.svelte.ts';

	const dialog = useDialog('DialogConfirm');

	let { children, destructive = false, hapticWarning = destructive, ...rest }: DialogConfirmProps = $props();

	warnOnArrival(
		() => dialog.visible,
		() => destructive && hapticWarning,
	);
</script>

<!--
@component
The answer a `Dialog` is asking for, in its `actions`. What it does closes the
dialog, or doesn't.

```svelte
<DialogConfirm destructive disabled={typed !== email} onclick={deleteAccount}>Delete account</DialogConfirm>
<DialogConfirm type="submit" form="rename">Save</DialogConfirm>
```
-->
<Button {...rest} variant={destructive ? 'destructive' : 'primary'} data-k-dialog-action="confirm">{@render children()}</Button>
