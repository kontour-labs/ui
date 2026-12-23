# `AlertDialog`

*Also on this page: `ConfirmHost`.*

A [`Dialog`](dialog.md) with the buttons already arranged: a confirm, a dismiss,
and optionally a third answer.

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

`destructive` colours the confirm button rather than moving it, so the shape of
the dialog does not change between "Save?" and "Delete?" — only the weight of the
answer does.

**Three answers do not fit in three thirds.** Three equal columns put each label
in a third of a dialog, which is where a button starts ellipsising its own verb.
The cancel answer takes a line of its own instead — see
[the overlay guide](../overlays.md#alert-dialogs-with-three-answers).

**The buttons stay on screen.** They sit under the message rather than at the
end of it, so a long message on a short window scrolls and the answers stay in
reach, unless at large type the row would take over half the room, when it
scrolls with the message. They are the row a `Dialog` draws from its
[`actions`](dialog.md), which is where to go for the same buttons under a body
of your own.

<!--compose-->
Awaiting an answer from a coroutine rather than hoisting a `visible` flag is what
`ConfirmHostState.confirm()` is for.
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

### A question that needs more than an answer

Typing an account's email before deleting it, or giving a reason for disabling
it, is a [`Dialog`](dialog.md) with `actions`, not an alert with a field in it.
The buttons are the same row, the confirm takes `destructive` and stays disabled
until the input is right, and the body is whatever the question needs:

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

An `AlertDialog` stays the fixed shape it is — a title, a message, the answers —
so that every alert in an app reads the same way. A text field in it would be a
second way to build the dialog above, and the dialog above already exists.

---

## Accessibility

Everything on [`Dialog`](dialog.md) applies, and the buttons are the addition.

The order is fixed by the component rather than by the caller — confirm at the
trailing end of the row and, when there are three answers, cancel on a line of
its own beneath the other two — so every alert in the app reads the same way,
and a user who has learned that the trailing button is the one that acts does
not have to relearn it per screen. `destructive` colours the confirm
button and does not change the order: a destructive action that moved position
would be a destructive action pressed by muscle memory.

The message is the accessible description. Give it one that
says what will happen, not "Are you sure?" — which is the sentence a screen
reader user hears with no title on screen to give it a subject.

At [high contrast](../accessibility.md#what-high-actually-changes) the panel
takes the edge a `Dialog`'s does, and the cancel button, a ghost, gains an edge
in its label's colour, so every answer is drawn as a button. The neutral
button's outline and every focus ring are thicker.

Under [reduced motion](../tokens.md#motion) the dialog fades in where it will
rest, as a `Dialog` does, and a pressed button does not shrink; the tonal wash
remains.
