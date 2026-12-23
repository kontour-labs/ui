# `rememberImeChain`

*Also on this page: `ImeChain`, which is the whole of it in Svelte.*

Wires a form's fields together, so the keyboard's action key moves to the next field
and submits on the last.

<!--sample:ImeChainBasics-->
```kotlin
val from = rememberTextFieldState()
val to = rememberTextFieldState()
// Declared in order, once. The first field's action key says Next and moves
// focus; the last one says Done and runs `onSubmit`.
val chain = rememberImeChain("from", "to", onSubmit = { plan() })

TextField(state = from, label = "From", imeChain = chain["from"])
TextField(state = to, label = "To", imeChain = chain["to"])
```

<!--sample:ImeChainBasics-->
```svelte
<script lang="ts">
	import { ImeChain, TextField } from '@kontour-labs/ui';

	let from = $state('');
	let to = $state('');
	// Declared in order, once. The first field's action key says Next and moves
	// focus; the last one says Done and runs `onSubmit`.
	const chain = new ImeChain(['from', 'to'], { onSubmit: () => plan() });
</script>

<TextField bind:value={from} label="From" {...chain.get('from')} />
<TextField bind:value={to} label="To" {...chain.get('to')} />
```

<!--compose-->
```
val chain = rememberImeChain("from", "to")

TextField(state = from, label = "From", imeChain = chain["from"])
TextField(state = to, label = "To", imeChain = chain["to"])
```
<!--/compose-->

Declare the chain once, in order, and give each field its own link. A field cannot
work out on its own whether it is the last, so the chain tells it whether the action
key should say Next or Done. A form that says Next on its final field sends people
looking for a field that does not exist.

<!--svelte-->
In Svelte, a step is two attributes to spread on the field. Spread them last, so that
they win over its own. It works on any `<input>`, and Enter on a full keyboard follows
it too. `chain.focusFirst()` puts the focus in the first field.
<!--/svelte-->

The chain is the reading order, written down. If you reorder the fields on screen,
reorder the chain too.

---

## Accessibility

<!--compose-->
Without a chain a soft keyboard's action key does nothing. Filling a three-field form
then means dismissing the keyboard and tapping the next field between every entry,
with the keyboard covering the field being tapped.
<!--/compose-->

<!--svelte-->
In Svelte, a chain saves dismissing the keyboard and tapping the next field between
every entry. Without one, Enter sends the form from whichever field it is pressed in, or
does nothing where there is no form. A chain without an `onSubmit` leaves the last
field's Enter to do that.
<!--/svelte-->

Every field but the last shows **Next** and moves focus. The last shows **Done** and
runs `onSubmit`. The order lives in one place, where the chain is made. With a
separate setting on each field, it goes wrong the first time somebody reorders the
form.

<!--compose-->
A chain overrides both `imeAction` and a specialised field's own default:
`PasswordField` defaults to Done, which is wrong for a password halfway down a
form.
<!--/compose-->

The chain draws nothing, so high contrast changes nothing about it. The fields it
joins answer to the tier themselves.

Moving focus is not movement, so reduced motion changes nothing here either. When the
next field is out of view, foundation's bring-into-view scrolls to it. The library
neither shortens nor stops that scroll, so it animates under reduced motion too. In
Svelte it is the browser's.
