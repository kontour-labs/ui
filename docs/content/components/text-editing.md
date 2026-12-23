# Text editing

<!--compose-->
Every field is built on foundation's state-based `BasicTextField`, so the caller
owns a `TextFieldState` rather than a `String` plus a callback:
<!--/compose-->

<!--svelte-->
In Svelte, every field is the browser's own `<input>`, `<textarea>` or `<select>`
underneath, and its text is a string you bind:
<!--/svelte-->

<!--sample:TextFieldBasics-->
```kotlin
val query = rememberTextFieldState()

TextField(state = query, label = "Where to?", placeholder = "Station, stop or address")
```

<!--sample:TextFieldBasics-->
```svelte
<script lang="ts">
	import { TextField } from '@kontour-labs/ui';

	let query = $state('');
</script>

<TextField bind:value={query} label="Where to?" placeholder="Station, stop or address" />
```

<!--compose-->
`TextFieldState` prevents two common bugs. The caret can't jump to the end when text
is edited programmatically. Characters aren't dropped under fast typing, as they are
when hoisted state makes a round trip through a recomposition.
<!--/compose-->

<!--svelte-->
In Svelte, `onValueChange` hears each change where binding won't do. A field given a
`name` is sent with its form, and what was typed before the page's JavaScript arrived
is kept.
<!--/svelte-->

| | For | Instead of |
|---|---|---|
| [`TextField`](text-field.md) | One line of anything | `TextArea`, when it can run long |
| [`TextArea`](text-area.md) | Several lines | `TextField`, for a name or a code |
| [`SearchField`](search-field.md) | A query that filters as you type | `TextField`, when submission is explicit |
| [`PasswordField`](specialised-fields.md) | A secret, with a reveal toggle | — |
| [`SecretField`](specialised-fields.md#a-key-is-not-a-password) | An API key or a token: masked, but not a password to autofill | `PasswordField`, for the reader's own login |
| [`FileField`](file-field.md) | Files the reader chooses, from the platform's own picker | A button beside a text area that echoes the name |
| [`NumberField`](specialised-fields.md) | Digits or decimals | `Slider`, for "about this much" |
| [`PhoneField`](specialised-fields.md) | A number with a live mask | — |
| [`EmailField`](specialised-fields.md) | An address | — |
| [`Select`](select.md) | One of a fixed set | `RadioGroup`, at three or four options |
| [`WheelSelect`](wheel-select.md) | One of an ordered run, nudged a step or two | `Select`, when the options are unrelated names |
| [`MultiSelect`](multi-select.md) | Any number of a fixed set | `ChipGroup` of `FilterChip`, when they fit on screen |
| [`Combobox`](combobox.md) | One of a *long* fixed set | `SearchField`, for free text |
| [`rememberImeChain`](ime-chain.md), `ImeChain` in Svelte | Wiring a form's Next and Done | — |

---

## Keyboard action chaining
<!--sample:ImeChainForm-->
```kotlin
val from = rememberTextFieldState()
val to = rememberTextFieldState()
val note = rememberTextFieldState()

val chain = rememberImeChain("from", "to", "note", onSubmit = { plan() })

TextField(state = from, label = "From", imeChain = chain["from"])
TextField(state = to, label = "To", imeChain = chain["to"])
TextField(state = note, label = "Note", imeChain = chain["note"])
```

<!--sample:ImeChainForm-->
```svelte
<script lang="ts">
	import { ImeChain, TextField } from '@kontour-labs/ui';

	let from = $state('');
	let to = $state('');
	let note = $state('');

	const chain = new ImeChain(['from', 'to', 'note'], { onSubmit: () => plan() });
</script>

<TextField bind:value={from} label="From" {...chain.get('from')} />
<TextField bind:value={to} label="To" {...chain.get('to')} />
<TextField bind:value={note} label="Note" {...chain.get('note')} />
```

<!--compose-->
Every field but the last shows **Next** and moves to the one after. The last shows
**Done** and submits. Without a chain a soft keyboard's action key does nothing, so
filling a three-field form means dismissing the keyboard and tapping the next field
between every entry, with the keyboard covering the field being tapped.

The order lives in one place, at the `rememberImeChain` call. With a separate
`imeAction` on each field, the order goes wrong the first time someone reorders the
form. A chain overrides both `imeAction` and a specialised field's own default:
`PasswordField` defaults to Done, which is wrong for a password halfway down a form.
<!--/compose-->

<!--svelte-->
In Svelte, every field but the last shows **Next** and moves to the one after. The
last shows **Done** and calls `onSubmit`. Enter does the same on a full keyboard. The
order lives in one place, where the chain is made, and not in an `enterkeyhint` on
each field. Spread a field's step last, so that it wins over the field's own. Without
a chain, Enter in any field of a `<form>` sends the form, which is often all you want.
<!--/svelte-->

---

## Text selection toolbar
<!--compose-->
Every platform keeps its own, and the library draws none. On a phone the toolbar is a
system surface with "Look Up", "Translate", "Share", the user's keyboard extensions
and their configured text replacements. On desktop and the web it is Compose's own. A
right click or a secondary press in a field opens the library's context menu through
the `OverlayHost`: Cut, Copy, Paste and Select all, in the theme's words.
<!--/compose-->

<!--svelte-->
In Svelte the browser keeps its own, and its own right-click menu too. The library
draws neither, because the browser's have the reader's spelling, translation and
extensions in them.
<!--/svelte-->

---

## Validation
`errorMessage` sets `error` semantics (`aria-invalid` in Svelte) and colours the
border. Always give the message: colour alone would fail WCAG 1.4.1, and the message
is how a screen-reader user learns there is a problem.

**Error outranks focus.** A focused invalid field keeps its error border, because an
accent ring would hide the thing the user needs to fix.

Helper and error text share one slot and animate in place, so a form does not
jump by a line height every time validation flips.

<!--compose-->
Every field carries its label as its accessible name. Compose has no `labelledBy`, so
a label drawn above a field is an unrelated node however close it is on screen.
`FieldScaffold` draws the label with `clearAndSetSemantics {}` and puts the name on
the control. Otherwise a user would hear "Origin", move on, and land in an unnamed
edit box.
<!--/compose-->

<!--svelte-->
In Svelte, `label` is a real `<label>` for the control, so it names it and a press on it
goes to the field. A `TextField` without one needs an `aria-label`.
<!--/svelte-->

---

## Transformations
`InputTransformation` filters keystrokes as they arrive. The rejected character never
reaches the value, so the field cannot flicker through an invalid value and there is
no error to show.

```kotlin
InputTransformation.digitsOnly()
InputTransformation.decimal(allowNegative = true)
InputTransformation.limit(10)
```

`OutputTransformation` changes what is displayed without changing what is stored:

```kotlin
phoneMask(PhoneFormat.AustralianMobile)   // stored "0412345678"  displayed "0412 345 678"
cardMask()
timeMask()
```

<!--sample:TextTransformations-->
```svelte
<script lang="ts">
	import { InputTransformation, TextField, cardMask } from '@kontour-labs/ui';

	let card = $state('');
</script>

<!-- `card` is "1234567890123456". The field shows "1234 5678 9012 3456". -->
<TextField
	bind:value={card}
	label="Card number"
	inputmode="numeric"
	autocomplete="cc-number"
	inputTransformation={[InputTransformation.digitsOnly(), InputTransformation.limit(16)]}
	outputTransformation={cardMask()}
/>
```

The caller reads clean digits and never has to strip formatting back out.

`InputTransformation.decimal` lets intermediate states through: `-`, `1.` and `-0.`
all pass, because a user typing `-0.5` passes through states like them. If it rejected
them, the number could not be typed.
