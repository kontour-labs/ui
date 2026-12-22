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
	import { useTheme } from '../theme/context.svelte.ts';
	import AlertDialog from './AlertDialog.svelte';
	import { pendingQuestion } from './confirm-host-state.svelte.ts';
	import { provideQuestion } from './dialog-parts.svelte.ts';

	let { state: asks, ...rest }: ConfirmHostProps = $props();

	const theme = useTheme();
	const pending = $derived(pendingQuestion(asks));
	// Another one straight after a destructive one warns again, though the dialog never closed between them.
	provideQuestion(() => pending);

	// What was asked is still what it says as it leaves.
	let asked = $state.raw(untrack(() => pending));
	$effect.pre(() => {
		if (pending) asked = pending;
	});

	// Nobody can answer it now, and what is waiting would wait for ever.
	onDestroy(() => untrack(() => asks).dismiss());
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
<AlertDialog
	{...rest}
	visible={pending !== undefined}
	title={asked?.title ?? ''}
	message={asked?.message}
	confirmLabel={asked?.confirmLabel ?? theme.strings.confirm}
	cancelLabel={asked?.cancelLabel ?? theme.strings.cancel}
	destructive={asked?.destructive === true}
	onConfirm={() => pending?.answer(true)}
	onDismissRequest={() => pending?.answer(false)}
/>
