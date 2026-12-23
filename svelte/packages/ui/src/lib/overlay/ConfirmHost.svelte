<script lang="ts" module>
	import type { HTMLAttributes } from 'svelte/elements';
	import type { ConfirmHostState as State } from './confirm-host-state.svelte.ts';

	export interface ConfirmHostProps extends Omit<HTMLAttributes<HTMLElement>, 'children' | 'title'> {
		/** What asks. One host for each. */
		state: State;
	}
</script>

<script lang="ts">
	import { onDestroy, untrack } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import Words from '../foundation/Words.svelte';
	import { useTheme } from '../theme/context.svelte.ts';
	import AlertDialog from './AlertDialog.svelte';
	import { abandonQuestions, pendingQuestion } from './confirm-host-state.svelte.ts';
	import { provideQuestion } from './dialog-parts.svelte.ts';

	let { state: asks, ...rest }: ConfirmHostProps = $props();

	const theme = useTheme();
	const pending = $derived(pendingQuestion(asks));

	// What was asked is still what it says as it leaves, and the next waits until it
	// has: put straight in its place, a second tap on the first would answer the second.
	let asked = $state.raw(untrack(() => pending));
	let there = $state(false);
	$effect.pre(() => {
		if (pending && !there) asked = pending;
	});
	const isThere: Attachment = () => {
		there = true;
		return () => (there = false);
	};
	// Another one straight after a destructive one warns again.
	provideQuestion(() => asked);

	// Nobody can answer it now, and what is waiting would wait for ever.
	onDestroy(() => abandonQuestions(untrack(() => asks)));
</script>

<!--
@component
Draws whatever its `state` is asking. Once, near the root of the app.

```svelte
<script>
	const confirmations = new ConfirmHostState();
</script>

<ConfirmHost state={confirmations} />
```
-->
{#snippet title()}<span class="title" {@attach isThere}><Words>{asked?.title ?? ''}</Words></span>{/snippet}

<AlertDialog
	{...rest}
	visible={pending !== undefined && pending === asked}
	{title}
	message={asked?.message}
	confirmLabel={asked?.confirmLabel ?? theme.strings.confirm}
	cancelLabel={asked?.cancelLabel ?? theme.strings.cancel}
	destructive={asked?.destructive === true}
	onConfirm={() => pending?.answer(true)}
	onDismissRequest={() => pending?.answer(false)}
/>

<style>
	/* There only to say whether the dialog is. */
	.title {
		display: contents;
	}
</style>
