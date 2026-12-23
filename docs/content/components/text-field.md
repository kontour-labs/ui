# `TextField`

Label, placeholder, supporting text, error, and leading/trailing slots.

<!--sample:TextFieldSlots-->
```kotlin
val stop = rememberTextFieldState()

// `label` is a `String?` rather than a slot on purpose: a field's label is
// chrome, drawn above the frame in the field's own style, and `FieldScaffold` reads it to
// give the control its accessible name — none of which a composable can do.
TextField(
    state = stop,
    label = "Where to?",
    placeholder = "Station, stop or address",
    supporting = "We'll remember your last five",
    leadingIcon = Tabler.Outline.MapPin,
    variant = TextFieldVariant.Filled,
)

// An error message rather than a red border alone: colour by itself fails
// WCAG 1.4.1, and the message is how a screen-reader user hears about it.
TextField(
    state = stop,
    label = "Where to?",
    errorMessage = "We don't know that stop".takeIf { stop.text.isEmpty() },
)
```

<!--sample:TextFieldSlots-->
```svelte
<script lang="ts">
	import { TextField } from '@kontour-labs/ui';
	import { IconMapPin } from '@tabler/icons-svelte-runes';

	let stop = $state('');
</script>

<TextField
	bind:value={stop}
	label="Where to?"
	placeholder="Station, stop or address"
	supporting="We'll remember your last five"
	leadingIcon={IconMapPin}
	variant="filled"
/>

<!--
	An error message rather than a red border alone: colour by itself fails
	WCAG 1.4.1, and the message is how a screen-reader user hears about it.
-->
<TextField
	bind:value={stop}
	label="Where to?"
	errorMessage={stop ? undefined : "We don't know that stop"}
/>
```

<!--compose-->
`label` really is a `String?` here, not a slot — a field's label is *chrome*, not
content. It sits above the frame in the field's own style, changes colour with
focus and error, is read by `FieldScaffold` to set the control's accessible name,
and has nowhere to put a composable. That is the exception the [`+` vocabulary](../dsls.md) does not
cover, and it is deliberate.
<!--/compose-->

<!--svelte-->
In Svelte `label` is a string and not a snippet: it is the control's `<label>`, set above
the frame in the field's own style, and it changes colour with focus and error. Beside
the text there is `leadingIcon` or a `leading` snippet, and the same at the end. Any
other attribute goes on the `<input>`.
<!--/svelte-->

Three variants from `TextFieldVariant`: `Outlined`, `Filled` and `Plain`.
`Filled` gains an `outline` border at the high-contrast tier, since a filled
field on a filled surface is otherwise two tones with no boundary. `Plain` has
no ground and no edge at rest — the value and its icons alone — and is for a
select whose place already says what it is, at the end of a row or in a
sentence; focus brings back the tint and the accent edge, an error its edge,
and high contrast keeps the edge. A text field with nothing round it is hard to
find on a page, so think twice before using it on one.

`code` sets the text and the placeholder in the theme's mono face and
asks the keyboard for no autocorrect and no capitalisation: for a stop code, a
command or an identifier, which a keyboard's help would change. See
[`TextArea`](text-area.md#code) for a sample.

### The keyboard

<!--compose-->
**A field that takes focus brings itself into view whole** — label, frame and the
supporting or error line under it — and again whenever the keyboard's height
changes while it is focused. Foundation only brings the *caret* into view, which
left the bottom of the frame and its message behind the keyboard. `Select`,
`Combobox` and `MultiSelect` go through the same scaffold and do the same.

**Make room for the keyboard once.** With the content padded by the keyboard's
inset — `safeDrawing`, `imePadding()`, or a scaffold that uses either — the host
must not move the view for the keyboard as well, or the two add up to a
keyboard's height of blank space between the keyboard and the field:

- **iOS:** `ComposeUIViewController(configure = { onFocusBehavior = OnFocusBehavior.DoNothing })`.
  The default shifts the whole view up to keep the focused field above the
  keyboard.
- **Android:** `android:windowSoftInputMode="adjustResize"` on the activity, and
  `enableEdgeToEdge()`, so the window reports the keyboard as an inset instead of
  panning the window under it. A debuggable app whose window pans, or has not
  said, gets one line in its log saying so.

The catalog's hosts do both.
<!--/compose-->

<!--svelte-->
In Svelte, all of this is the browser's. It scrolls the field being typed in clear of the
keyboard, and there is no inset to make room for.
<!--/svelte-->

**In a form**, fields are the theme's `md` spacing apart, and two buttons under them
share the row. [Patterns](../patterns.md#a-form-and-the-buttons-under-it) has
the layout.

---

## Accessibility

<!--compose-->
Three things happen on the control's own node, and all three exist because
something was wrong before them.
<!--/compose-->

<!--svelte-->
In Svelte, three things are on the control itself:
<!--/svelte-->

<!--compose-->
**`label` becomes the field's `contentDescription`.** The visible label is a
sibling `Text` in the scaffold, drawn with `clearAndSetSemantics {}`, because
Compose has no `labelledBy` and nothing otherwise associates the two. Without it
a user hears "Origin", moves to the next node, and is in an unnamed edit box.
<!--/compose-->

<!--svelte-->
**`label` is the control's `<label>`**, so it is what the field is called, and a press on
it goes to the field.
<!--/svelte-->

**`errorMessage` sets `error` semantics** (`aria-invalid` in Svelte), not just a red border. Colour alone
fails WCAG 1.4.1, so the message is how a screen-reader user learns there is a
problem — and error outranks focus visually, because an accent ring would hide
the thing being fixed. The message under the field is a polite live region, so
an error that appears as the reader types, or after they move on, is read out
when they pause rather than waiting to be found.

<!--compose-->
**`enabled = false` marks the node disabled.** Foundation greys the field and
stops accepting input without marking it, so a screen reader went on offering
"double tap to edit" on a field that would not take a character.
<!--/compose-->

<!--svelte-->
**`disabled` is the browser's own**, so the field takes no focus and isn't sent with its
form.
<!--/svelte-->

Helper and error share one slot and animate in place, so a form does not jump a
line height every time validation flips.

At high contrast the border is drawn thicker — 2dp at rest and 3dp focused or in
error, against 1 and 2 — in the enhanced scheme's colours, and a `Filled` field
gains an edge round its sunken fill that it has at no other tier. A `Plain`
field gains one too, round nothing.

Under reduced motion the helper or error line takes its room at once and fades
in, rather than growing open; the border, ground and label change colour over a
150ms fade at every setting.
