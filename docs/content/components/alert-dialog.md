# `AlertDialog`

*Also on this page: `ConfirmHost`.*

A [`Dialog`](dialog.md) with the buttons already arranged: a confirm, a dismiss, and
optionally a third answer.

<!--sample:AlertDialogBasics-->
```kotlin
var open by remember { mutableStateOf(false) }

AlertDialog(
    visible = open,
    onDismissRequest = { open = false },
    confirmLabel = "Remove",
    onConfirm = { remove("Perth Underground"); open = false },
    destructive = true,
) {
    +"Remove this favourite?"
    message {
        +"Perth Underground will be taken off your home screen. You can add it back any time."
    }
}
```

<!--sample:AlertDialogBasics-->
```svelte
<script lang="ts">
	import { AlertDialog, Button } from '@kontour-labs/ui';

	let open = $state(false);
</script>

<Button onclick={() => (open = true)}>Remove favourite</Button>

<AlertDialog
	bind:visible={open}
	title="Remove this favourite?"
	message="Perth Underground will be taken off your home screen. You can add it back any time."
	confirmLabel="Remove"
	onConfirm={() => {
		remove('Perth Underground');
		open = false;
	}}
	destructive
/>
```

`destructive` colours the confirm button and does not move it, so "Save?" and "Delete?"
have the same layout.

**With three answers, the cancel takes a line of its own.** Three equal columns would
put each label in a third of a dialog, where a button starts to cut off its own verb.
See [the overlay guide](../overlays.md#alert-dialogs-with-three-answers).

**The buttons stay on screen.** They sit under the message, not at the end of it, so a
long message in a short window scrolls and the answers stay in reach. The exception is
large type: if the row would take over half the room, it scrolls with the message. The
buttons are the row a `Dialog` draws from its [`actions`](dialog.md), so use that for
the same buttons under a body of your own.

<!--compose-->
To await an answer from a coroutine instead of hoisting a `visible` flag, use
`ConfirmHostState.confirm()`.
<!--/compose-->

<!--svelte-->
In Svelte `ConfirmHostState` asks the same question and awaits the answer, with no
`visible` of yours to keep:
<!--/svelte-->

<!--sample:ConfirmHostBasics-->
```svelte
<script lang="ts">
	import { Button, ConfirmHost, ConfirmHostState } from '@kontour-labs/ui';

	const confirmations = new ConfirmHostState();

	async function ask() {
		const yes = await confirmations.confirm('Remove this favourite?', {
			message: 'You can add it back any time.',
			confirmLabel: 'Remove',
			destructive: true,
		});
		if (yes) remove('Perth Underground');
	}
</script>

<Button onclick={ask}>Remove favourite</Button>

<!-- Once, near the root. -->
<ConfirmHost state={confirmations} />
```

One asked while another is up waits its turn.

### A question that needs more than an answer

Typing an account's email before deleting it, or giving a reason for disabling it, is a
[`Dialog`](dialog.md) with `actions`, not an alert with a field in it. The buttons are
the same row, the confirm takes `destructive` and stays disabled until the input is
right, and the body is whatever the question needs:

<!--sample:TypeToConfirmBasics-->
```kotlin
var open by remember { mutableStateOf(false) }
val typed = rememberTextFieldState()

// A question with more than an answer is a `Dialog` with `actions`: the
// same row an alert draws, under whatever the question needs.
Dialog(
    visible = open,
    onDismissRequest = { open = false },
    title = { +"Delete this account?" },
    actions = {
        cancel()
        confirm("Delete account", destructive = true, enabled = typed.text.trim() == account.email) {
            deleteAccount()
            open = false
        }
    },
) {
    Text(
        "Every journey and favourite goes with it. Type ${account.email} to confirm.",
        colour = Theme.colours.contentMuted,
    )
    TextField(typed, label = "Email", keyboardType = KeyboardType.Email)
}
```

<!--sample:TypeToConfirmBasics-->
```svelte
<script lang="ts">
	import { Button, Dialog, DialogCancel, DialogConfirm, Text, TextField } from '@kontour-labs/ui';

	let open = $state(false);
	let typed = $state('');
</script>

<Button variant="destructive" onclick={() => (open = true)}>Delete account</Button>

<!-- A question with more than an answer is a `Dialog` with `actions`: the
     same row an alert draws, under whatever the question needs. -->
<Dialog bind:visible={open} title="Delete this account?">
	<Text colour="contentMuted">Every journey and favourite goes with it. Type {account.email} to confirm.</Text>
	<TextField bind:value={typed} label="Email" type="email" />
	{#snippet actions()}
		<DialogCancel />
		<DialogConfirm
			destructive
			disabled={typed.trim() !== account.email}
			onclick={() => {
				deleteAccount();
				open = false;
			}}>Delete account</DialogConfirm
		>
	{/snippet}
</Dialog>
```

An `AlertDialog` keeps its fixed shape of a title, a message and the answers, so that
every alert in an app reads the same way. For a text field, use the dialog above.

---

## Accessibility

Everything on [`Dialog`](dialog.md) applies. This section is about the buttons.

The component fixes the order, not the caller. The confirm is at the trailing end of the
row. When there are three answers, the cancel is on a line of its own beneath the other
two. A user who has learned that the trailing button is the one that acts does not have
to relearn it on each screen. `destructive` colours the confirm button and does not
change the order, so that nobody presses a destructive action out of habit because it
has moved.

The message is the accessible description. Write one that says what will happen, not
"Are you sure?", which tells a screen reader user nothing about the subject.

At [high contrast](../accessibility.md#what-high-actually-changes) the panel takes the
edge a `Dialog`'s does. The cancel button, a ghost, gains an edge in its label's colour,
so every answer is drawn as a button. The neutral button's outline and every focus ring
are thicker.

Under [reduced motion](../tokens.md#motion) the dialog fades in where it will rest, as a
`Dialog` does. A pressed button keeps its tonal wash and does not shrink.
