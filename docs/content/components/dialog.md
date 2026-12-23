# `Dialog`

A decision that must be made before anything else can happen. Centred, over a
dimmed scrim, and it takes the focus with it.

<!--sample:DialogBasics-->
```kotlin
var open by remember { mutableStateOf(false) }

Button(onClick = { open = true }) { +"Rename favourite" }

val name = rememberTextFieldState("Perth Underground")
Dialog(
    visible = open,
    onDismissRequest = { open = false },
    title = { +"Rename favourite" },
    // Under the content, and kept on screen while it scrolls unless the row
    // takes over half the room. Placed by role: the confirm on the trailing
    // edge, the cancel beside it.
    actions = {
        cancel()
        confirm("Save", enabled = name.text.isNotBlank()) {
            rename(name.text.toString())
            open = false
        }
    },
) {
    Text(
        "Give it a name you will recognise on the home screen.",
        style = Theme.typography.bodySmall,
        colour = Theme.colours.contentMuted,
    )
    TextField(name, label = "Name")
}
```

<!--sample:DialogBasics-->
```svelte
<script lang="ts">
	import { Button, Dialog, DialogCancel, DialogConfirm, Text, TextField } from '@kontour-labs/ui';

	let open = $state(false);
	let name = $state('Perth Underground');
</script>

<Button onclick={() => (open = true)}>Rename favourite</Button>

<Dialog bind:visible={open} title="Rename favourite">
	<Text textStyle="bodySmall" colour="contentMuted">Give it a name you will recognise on the home screen.</Text>
	<TextField bind:value={name} label="Name" />
	<!-- Under the content, and kept on screen while it scrolls unless the row
	     takes over half the room. Placed by role: the confirm on the trailing
	     edge, the cancel beside it. -->
	{#snippet actions()}
		<DialogCancel />
		<DialogConfirm
			disabled={!name.trim()}
			onclick={() => {
				rename(name);
				open = false;
			}}>Save</DialogConfirm
		>
	{/snippet}
</Dialog>
```

Reach for a [`Popover`](popover.md) when the rest of the screen is still usable —
a dialog says *stop*, and saying it about something optional is how people learn
to dismiss dialogs without reading them. For the ordinary confirm-or-cancel
shape, [`AlertDialog`](alert-dialog.md) already lays the buttons out.

**`title` is a heading above the content**, set in the large title style as an
[`AlertDialog`](alert-dialog.md)'s is and announced as a heading. The content
under it is any column.

**`actions` is the row of buttons along the foot**: a cancel, a confirm and,
rarely, a neutral answer, each meant once. It is the row an
[`AlertDialog`](alert-dialog.md) draws, laid out the same way: the confirm on the
trailing edge and the cancel beside it as equal halves, or with a third answer,
the two answers together and the cancel on a line of its own beneath them. The
row places them by what they are; the order of the calls is the order a screen
reader and the Tab key take them in. The cancel closes the dialog, as a tap
outside or back does. The confirm can be disabled for a form that is not done
yet, `destructive` for an answer that cannot be undone, and `loading` while the
answer is being acted on.

<!--compose-->
The three are `cancel()`, `confirm(…)` and `neutral(…)`. The builder is
composable, so a label can come from `Theme.strings` or a string resource where
it is written.
<!--/compose-->

<!--svelte-->
In Svelte the three are `DialogCancel`, `DialogConfirm` and `DialogNeutral`, in
the `actions` snippet. With a form of your own in the
content, give the confirm `type="submit"` and `form` with the form's `id`, and
Enter in a field saves too.
<!--/svelte-->

Anything else written in the row — a second confirm, a button of your own — is
drawn too, leading the top row so the confirm keeps the trailing edge. Nothing
written there is dropped.

The row stays under the content while the content scrolls, as long as it takes
half the dialog's room or less. Past that, at large type in a short window with
the keyboard up, it goes at the end of the content and scrolls with it, so the
content is never left without room.

**A `destructive` confirm warns as the dialog arrives**: the platform's own
warning, as a destructive [`AlertDialog`](alert-dialog.md) gives —
it is the same question asked with a form. Once per showing, not again while it
stays up. The confirm's `hapticWarning` turns it off for a dialog that
opens often enough for the warning to become wallpaper; see
[physical feedback](../theming.md#physical-feedback).

The row sits **under** the content, not in it: a form taller than the window
scrolls, and its Save stays on screen, unless the row takes over half the room
(above). A button written into the content scrolls away with it.

**A dialog scrolls its own content**, and the edge it scrolls under fades while
there is more past it. It is centred in the window with nowhere else to go, so
content taller than the window has no other way out.

<!--compose-->
Without the scroller it did not merely spill: the content was measured unbounded and placed
in a box the window had clamped, so it **overlapped itself** — a `DatePicker` in
a dialog on a landscape phone drew the last two weeks of the month in the same
cells, "23" over "30", the rest cut through the middle of the digits.

`windowInsets` defaults to every edge including the keyboard, because a dialog is
centred rather than pinned and a confirmation with a text field in it is common.
Only the part of an inset over the overlay's container counts, so a dialog in an
app that has already made room for the keyboard is not pushed up by it again.
<!--/compose-->

See [the overlay guide](../overlays.md#the-stack) for how it stacks with menus
and sheets, and what back does.

**Laying it out**: the body is padded, spaced and scrolled for you, and the
buttons go in `actions`.
[Patterns](../patterns.md#containers-cards-dialogs-sheets) has the rest.

---

## Accessibility

<!--compose-->
The panel is marked `dialog()`, which is what tells a screen reader that the
thing that just appeared is modal and that the content behind it is no longer
the subject.
<!--/compose-->

<!--svelte-->
In Svelte the panel is a `role="dialog"` named by its `title`, and one without a
title needs an `aria-label`. The page behind it is `inert`, so nothing there can
be read, pressed or reached with Tab. The focus goes into the dialog as it opens,
to whatever has `autofocus` if anything does, and back to what opened it after.
<!--/svelte-->

Dismissal has three routes and they are meant to stay three: the scrim's
labelled button, the platform's back or Escape, and the dialog's own way out: the
cancel in its `actions`, or whatever button the content provides.
Turning `dismissible` off removes the first two — correct for a confirmation that
must be answered, and a reason to make sure the content offers its own way out.
It is read as the user tries rather than when the dialog opened, so a dialog
made undismissable once its form has changes stops answering the scrim and back
from then on.
<!--compose-->
Back still reaches the dialog then, and does nothing: the dialog does not move,
and back does not go on to pop the screen behind a question that is still open.
On Android a dialog that may be dismissed goes back by its own exit, following
the gesture; on iOS back never closes a dialog.
<!--/compose-->

<!--svelte-->
In Svelte the phone's back gesture closes a dialog where the browser tells the
page about it, as Chrome does on Android.
<!--/svelte-->

The buttons in `actions` are read, and reached with Tab, in the order they are
written, whatever places the row gives them — so write the way out and the
answer in the order a reader should meet them.

`dismissLabel` is what the scrim announces. The default is the theme's "Dismiss";
override it when "dismiss" is ambiguous about what is being dismissed.

At [high contrast](../accessibility.md#what-high-actually-changes) the panel
takes an edge in the scheme's `outline`, since a raised panel is otherwise
barely distinct from the page at this tier, and the scrim behind it is darker.

Under [reduced motion](../tokens.md#motion) the dialog fades in where it will
rest instead of settling down onto the screen from slightly larger, and it
arrives on a short tween rather than a spring.
