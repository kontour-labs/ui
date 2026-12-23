# `TextFieldListItem`

*Also on this page: `ListGroupScope.field`*

**A list row you type into.** It has a [`ListItem`](list-item.md)'s ground,
corners and place in a group, with a one-line text field where the words would
go. Use it for a form that lives in a list, such as a contact's details or a
stop's name and note, where a [`TextField`](text-field.md) would stand out from
the rows round it as a separate box.

<!--sample:TextFieldListItemBasics-->
```kotlin
val name = rememberTextFieldState("Perth Underground")
val note = rememberTextFieldState()

// A favourite's details, as rows of a group rather than boxes on a page:
// the label at the start and the value at the end, or with no label the
// field from the start, its placeholder saying what goes there.
ListGroup {
    field(name, label = "Name", icon = Tabler.Outline.Star)
    field(note, placeholder = "Add a note", supporting = "Only you see this")
}
```

<!--sample:TextFieldListItemBasics-->
```svelte
<script lang="ts">
	import { ListGroup, TextFieldListItem } from '@kontour-labs/ui';
	import { IconStar } from '@tabler/icons-svelte-runes';

	let name = $state('Perth Underground');
	let note = $state('');
</script>

<!-- A favourite's details, as rows of a group rather than boxes on a page: the
	label at the start and the value at the end, or with no label the field from
	the start, its placeholder saying what goes there. -->
<ListGroup>
	<TextFieldListItem label="Name" bind:value={name} leadingIcon={IconStar} />
	<TextFieldListItem placeholder="Add a note" bind:value={note} supporting="Only you see this" />
</ListGroup>
```

**With a `label`, the label is at the start and the value at the end**, as a
settings row's value is. **Without one, the field starts where a row's words
start**, and its `placeholder` says what goes in it.

**A press anywhere on the row puts the caret in the field**, the label and the
padding included, as a press on a field's frame does. When focused, read-only or
not, the row takes a field's focused edge. With an `errorMessage` it takes the
error edge, and the message shows under the row in place of `supporting`.

### In a group

<!--svelte-->
In Svelte the row works out its own corners in a [`ListGroup`](list-item.md), a
[`ListSection`](list-section.md) or an [`ExpandingListItem`](expanding-list-item.md),
as any other row does. What isn't one of its parameters goes on the `<input>`, such as
`type`, `name`, `inputmode` and `autocomplete`:

```svelte
<ListSection title="Contact">
	<TextFieldListItem label="Email" type="email" name="email" autocomplete="email" bind:value={email} />
	<TextFieldListItem label="Phone" type="tel" name="phone" autocomplete="tel" bind:value={phone} />
</ListSection>
```
<!--/svelte-->

<!--compose-->
`field` draws one and gives it its `position`, as `item` does a `ListItem`. It
works on a [`ListGroup`](list-item.md), a `listGroup` in a `LazyColumn` or an
[`ExpandingListItem`](expanding-list-item.md)'s rows. Make the `TextFieldState`
before the group. A group's builder in a `LazyColumn` runs outside composition,
and a field whose text lived there would lose it as the list scrolled.

On its own, or in a [`ListSection`](list-section.md), pass `position` yourself:
<!--/compose-->

```kotlin
ListSection(title = { +"Contact" }) {
    TextFieldListItem(state = email, label = "Email", keyboardType = KeyboardType.Email, position = GroupPosition.First)
    TextFieldListItem(state = phone, label = "Phone", keyboardType = KeyboardType.Phone, position = GroupPosition.Last)
}
```

In [`SwipeActions`](swipe-actions.md) and a `ReorderableItem` it is a row like any
other. A `trailing` slot after the field takes a unit, a clear button or a reveal
toggle. An IME chain walks the keyboard's action key down the rows, as it does down a
form of `TextField`s.

## Accessibility

The field is the only thing read, named by its `label`, or by its `placeholder` where
there is no label. The label's own words are not said a second time. An
`errorMessage` is said as the field's error.

<!--svelte-->
In Svelte it is a real `<input>` with a real `<label>`. What `supporting` says is read
after its name, and an error is read out as it appears.
<!--/svelte-->

The row is not a control of its own:
a screen reader reaches the field, and pressing the row's padding is only a
convenience for a pointer.

At high contrast the row takes the enhanced tier's edge at rest, as a `ListItem`
does. The focused and error edges are the field family's own, drawn over it.
Nothing moves when it is focused or in error, so reduced motion changes nothing
here: the edge and the message appear where they will stay.
