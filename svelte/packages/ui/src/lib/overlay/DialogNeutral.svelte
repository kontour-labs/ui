<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLButtonAttributes } from 'svelte/elements';

	export interface DialogNeutralProps extends Omit<HTMLButtonAttributes, 'children' | 'disabled'> {
		/** What it does: "Don't save". */
		children: Snippet;
		/** It can't be pressed. */
		disabled?: boolean;
	}
</script>

<script lang="ts">
	import Button from '../components/action/Button.svelte';
	import { useDialog } from './dialog-parts.svelte.ts';

	useDialog('DialogNeutral');

	let { children, ...rest }: DialogNeutralProps = $props();
</script>

<!--
@component
A second answer in a `Dialog`'s `actions`, beside the confirm. Rare: a question
with three answers is usually one that hasn't been decided yet.

```svelte
<DialogNeutral onclick={discard}>Don't save</DialogNeutral>
```
-->
<Button {...rest} variant="secondary" data-k-dialog-action="neutral">{@render children()}</Button>
