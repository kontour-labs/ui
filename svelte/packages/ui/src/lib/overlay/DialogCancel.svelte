<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLButtonAttributes } from 'svelte/elements';

	export interface DialogCancelProps extends Omit<HTMLButtonAttributes, 'children' | 'disabled'> {
		/** "Cancel", in the theme's words, where it is left out. */
		children?: Snippet;
		/** It can't be pressed. Seldom right, for the way out. */
		disabled?: boolean;
	}
</script>

<script lang="ts">
	import Button from '../components/action/Button.svelte';
	import { useTheme } from '../theme/context.svelte.ts';
	import { useDialog } from './dialog-parts.svelte.ts';

	const theme = useTheme();
	const dialog = useDialog('DialogCancel');

	let { children, onclick, ...rest }: DialogCancelProps = $props();
</script>

<!--
@component
The way out of a `Dialog`, in its `actions`: it asks the dialog to close, as a
press outside it does.

```svelte
<DialogCancel />
<DialogCancel>Not now</DialogCancel>
```
-->
<Button
	{...rest}
	variant="ghost"
	data-k-dialog-action="cancel"
	onclick={(event) => {
		onclick?.(event);
		dialog.dismiss();
	}}
>
	{#if children}{@render children()}{:else}{theme.strings.cancel}{/if}
</Button>
