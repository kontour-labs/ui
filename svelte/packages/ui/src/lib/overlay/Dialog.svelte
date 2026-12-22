<script lang="ts" module>
	import type { Snippet } from 'svelte';
	import type { HTMLAttributes } from 'svelte/elements';
	import type { Slot } from '../foundation/slot.ts';

	export interface DialogProps extends Omit<HTMLAttributes<HTMLElement>, 'children' | 'title'> {
		/** The body, under the title. It is padded, spaced and scrolled for you. */
		children?: Snippet;
		/** Bind it, or close it from `onDismissRequest`. */
		visible?: boolean;
		/** The reader wants it gone. Given, it is what sets `visible`. Left out, a bound `visible` is set for you. */
		onDismissRequest?: () => void;
		/** Whether a press outside or Escape closes it. `false` for what has to be answered: then it needs a way out of its own. */
		dismissible?: boolean;
		/** What a screen reader calls the press outside. */
		dismissLabel?: string;
		/** A heading over the body, which names the dialog. One without a title needs an `aria-label`. */
		title?: Slot;
		/** The buttons along the foot: a `DialogCancel`, a `DialogConfirm` and, rarely, a `DialogNeutral`. */
		actions?: Snippet;
	}
</script>

<script lang="ts">
	import { useTheme } from '../theme/context.svelte.ts';
	import { provideDialog } from './dialog-parts.svelte.ts';
	import DialogPanel from './DialogPanel.svelte';
	import Overlay from './Overlay.svelte';

	const theme = useTheme();

	let { visible = $bindable(false), onDismissRequest, dismissible = true, dismissLabel = theme.strings.dismiss, ...rest }: DialogProps = $props();

	const dismiss = () => {
		if (onDismissRequest) onDismissRequest();
		else visible = false;
	};
	provideDialog({
		get visible() {
			return visible;
		},
		dismiss,
	});
</script>

<!--
@component
A decision that has to be made before anything else can happen, over a dimmed page.

```svelte
<Dialog bind:visible={renaming} title="Rename favourite">
	<TextField bind:value={name} label="Name" />
	{#snippet actions()}
		<DialogCancel />
		<DialogConfirm disabled={!name.trim()} onclick={save}>Save</DialogConfirm>
	{/snippet}
</Dialog>
```

For a question and its answers alone there is `AlertDialog`, and where the page
can still be used, `Popover`.
-->
<Overlay {visible} layer="dialog" {dismissible} {dismissLabel} onDismiss={dismiss}>
	<DialogPanel {...rest} />
</Overlay>
