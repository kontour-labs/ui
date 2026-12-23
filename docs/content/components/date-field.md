# `DateField`

*Also on this page: `DateTimeField`, `FieldPicker`.*

The tappable field that opens a [`DatePicker`](date-picker.md), as
[`TimeField`](time-field.md) does for a time. It has the same frame and label as
the other fields in a form.

<!--sample:DateFieldBasics-->
```kotlin
var date by remember { mutableStateOf<LocalDate?>(null) }
var picking by remember { mutableStateOf(false) }

// One tap target that opens the picker, as `TimeField` is for a time —
// not a text field with a calendar button beside it.
DateField(value = date, onClick = { picking = true }, label = "Post date")

// A sheet on a phone, a dialog on anything wider — as every field's picker opens.
FieldPicker(visible = picking, onDismissRequest = { picking = false }, title = "Post date") {
    DatePicker(
        value = date,
        // A date is picked at one tap, so the picker goes with it.
        onValueChange = { date = it; picking = false },
        // Marks today, and gives the header its way back to it.
        today = remember { DatePickerDefaults.currentDate() },
    )
}
```

<!--sample:DateFieldBasics-->
```svelte
<script lang="ts">
	import { currentDate, DateField, DatePicker, FieldPicker, type LocalDate } from '@kontour-labs/ui';

	let date = $state<LocalDate | null>(null);
	let picking = $state(false);
</script>

<!-- One target that opens the picker, as `TimeField` is for a time, and not a text field with a calendar button beside it. -->
<DateField value={date} onclick={() => (picking = true)} label="Post date" />

<!-- A sheet on a phone, a dialog on anything wider, as every field's picker opens. -->
<FieldPicker bind:visible={picking} title="Post date">
	<!-- A date is picked at one press, so the picker goes with it. `today` is marked, and gives the header its way back. -->
	<DatePicker bind:value={date} onValueChange={() => (picking = false)} today={currentDate()} />
</FieldPicker>
```

**A line under it, as a text field has.** `supporting` says what the date is for
or what it has to be. `errorMessage` takes its place in the error colour, with
the field's edge in it too, and is said with the field: *"Choose a date after
today"*. `DateTimeField` and [`TimeField`](time-field.md) take the same two.

**The field is the button.** A read-only text field with a calendar button
beside it is two controls that open the same thing, and the larger of them does
nothing when pressed.

**It does not open the picker itself.** Open a `DatePicker` when it is pressed. The
picker never has to know how it is presented, and the form decides what a press
does.

**`FieldPicker` is where a field's picker opens**, for all three fields. On a
compact window, under 600dp wide, it is a [modal sheet](modal-bottom-sheet.md)
with the `title` in its header and a close button. On anything wider it is a
[dialog](dialog.md) with the `title` as its heading and Done. A form with a date
and a time on it opens both the same way. The picker sets the value as it is
used, so there is no Cancel. A date, picked at one tap, can close the picker
itself, as above.

**`value` is a `LocalDate`**, as the picker's is, or `null` for no date yet. Then
the field shows `placeholder`, which is "Select" by default, from the theme's strings. It is
in the muted colour a text field's placeholder takes, so an empty field is not
mistaken for one with a date in it.

<!--compose-->
`style` is how the date is written: `DateStyle.Medium` by default, `Full` with the
weekday.
<!--/compose-->

<!--svelte-->
In Svelte `dateStyle` is how the date is written: `'medium'` by default, `'full'` with the
weekday. With a `name` the field sends the date in a form as `2026-03-14`, however the
reader sees it. A `DateTimeField` sends `2026-03-14T09:05`.
<!--/svelte-->

**`DateTimeField`** is the same field for a [`DateTimePicker`](date-time-picker.md):
a `LocalDateTime`, written as the locale writes a date and a time together.

---

## Accessibility

<!--compose-->
The label is the field's accessible name and the written date its
`stateDescription`, as on a [`TimeField`](time-field.md): "Post date, 14 Mar
2026, button". The visible label is cleared, since Compose has no `labelledBy`
and a label drawn above a control is otherwise an unrelated node. With no date
the placeholder is the state, "Post date, Select, button", so an empty field
says what to do with it.
<!--/compose-->

<!--svelte-->
In Svelte the field is a real `<button>`, named by its label and then the written date:
"Post date, 14 Mar 2026, button". With no date the placeholder is in the date's place, so
an empty field says what to do with it. It is announced as opening a dialog, and
`supporting` or `errorMessage` is its description. A field with no `label` needs an
`aria-label`.
<!--/svelte-->

It is a button, not an editable field: typing a date is how a form gets
"31/02". Pressing it opens the picker the caller chose.

At high contrast the field gains an edge round its sunken fill and its focus
ring is drawn thicker. Nothing in it moves, so reduced motion changes nothing
here.
