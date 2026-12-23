# `TimeField`

The tappable field that opens a `TimePicker`. It is a field like
[`Select`](select.md), with the same frame, label and error slot.

<!--sample:TimeFieldBasics-->
```kotlin
var departAt by remember { mutableStateOf(LocalTime(8, 15)) }

var picking by remember { mutableStateOf(false) }

// A read-only field that opens a picker — `onClick`, not `onValueChange`.
// Typing a time into a text field is how you get 25:61.
TimeField(value = departAt, onClick = { picking = true }, label = "Leave at")

// The wheels set the time as they turn, so there is no Cancel: the close,
// Done, a tap outside or back puts it away. A sheet on a phone, a dialog
// on anything wider.
FieldPicker(visible = picking, onDismissRequest = { picking = false }, title = "Leave at") {
    TimePicker(value = departAt, onValueChange = { departAt = it }, minuteStep = 5)
}
```

<!--sample:TimeFieldBasics-->
```svelte
<script lang="ts">
	import { FieldPicker, TimeField, TimePicker, type LocalTime } from '@kontour-labs/ui';

	let departAt = $state.raw<LocalTime>({ hour: 8, minute: 15 });
	let picking = $state(false);
</script>

<!-- A button that opens a picker. Typing a time into a text field is how you get 25:61. -->
<TimeField value={departAt} onclick={() => (picking = true)} label="Leave at" />

<!-- The wheels set the time as they turn, so there is no Cancel. A sheet on a phone, and a dialog on anything wider. -->
<FieldPicker bind:visible={picking} title="Leave at">
	<TimePicker bind:value={departAt} minuteStep={5} />
</FieldPicker>
```

It opens its `TimePicker` in a [`FieldPicker`](date-field.md), as a
[`DateField`](date-field.md) opens its date: a sheet on a phone, a dialog on
anything wider. The picker's **Now** scrolls its wheels to the time now.

<!--svelte-->
In Svelte `value` is `{ hour, minute }`, on a 24-hour clock whatever the reader sees. With
a `name` the field sends it in a form as `08:15`.
<!--/svelte-->

---

## Accessibility

<!--compose-->
The label is the field's accessible name, set on the control with
`contentDescription`. The visible label is drawn with `clearAndSetSemantics {}`.
`FieldScaffold` does the same for every text field, because Compose has no
`labelledBy`: a label drawn above a control is an unrelated node however close
it is on screen.

The formatted time is the field's `stateDescription`, so it is announced as
"Leave at, 08:15, button".
<!--/compose-->

<!--svelte-->
In Svelte the field is a real `<button>`, named by its label and then the time: "Leave at,
08:15, button". It is announced as opening a dialog, and `supporting` or `errorMessage` is
its description. A field with no `label` needs an `aria-label`.
<!--/svelte-->

It is a button, not an editable field, because typing a time into a text field
is how you get 25:61. Pressing it opens a [`TimePicker`](time-picker.md).

At high contrast the field gains an edge round its sunken fill, which otherwise
sits close to the page, and its focus ring is drawn thicker.

Nothing in the field moves, and a press is a tonal wash without a shrink at
every setting, so reduced motion changes nothing here.
