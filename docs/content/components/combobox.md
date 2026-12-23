# `Combobox`

A select the user can type into to narrow a long list. Use it instead of `Select`
above roughly a dozen options.

<!--sample:ComboboxBasics-->
```kotlin
var stop by remember { mutableStateOf<String?>(null) }
val names = remember { stops.map { it.name } }

// A `Select` you can type into, for a list too long to scroll. `matches` is
// where a fuzzier rule goes — matching on a stop code as well as its name.
Combobox(
    value = stop,
    options = names,
    onValueChange = { stop = it },
    label = "From",
)
```

<!--sample:ComboboxBasics-->
```svelte
<script lang="ts">
	import { Combobox } from '@kontour-labs/ui';

	let stop: string | undefined = $state();
	const names = stops.map((it) => it.name);
</script>

<!--
	A `Select` you can type into, for a list too long to scroll. `matches` is
	where a fuzzier rule goes, such as matching on a stop code as well as its name.
-->
<Combobox bind:value={stop} options={names} label="From" />
```

**A combobox is a select with search, not an autocomplete.** The value is always one
of the options, and typing something unmatched leaves the previous value alone. For
free text with suggestions, use a [`SearchField`](search-field.md) and render the
results yourself. If one control did both, it would be unclear whether what you typed
counts as an answer.

<!--svelte-->
In Svelte, what is typed is matched whatever its case or accents, and it is forgotten as
the list closes.
<!--/svelte-->

**Open, the field is a text box like any other.** A click or a tap in what has been
typed moves the caret, a double-click or a double-tap selects a word, a drag selects a
run, and the right-click menu offers to copy and cut it. None of these closes the
list. A press on the field around the text puts the caret in it. The chevron, a pick
or a press anywhere else closes the list. A drag on the field scrolls the page, as on
any field, and the list goes with it. A drag on the list scrolls the list, and nothing
under it.

**Options can be drawn.** `optionContent` and `valueContent` draw the options and the
value as a [`Select`](select.md)'s do. What is typed is matched against `optionLabel`
whatever they draw. Open, the field shows the value as words, and keeps the height it
had closed, so it does not drop to one line as it opens.

For a command palette, a search field over actions and not values, don't use this: it
is [not yet built](../components.md#not-yet-built).

---

## Accessibility

Everything on [`Select`](select.md) applies, and it is also a field the user types
into.

**Typing is the field's.** Opened from the keyboard, the field keeps the focus, and
the Down arrow moves into the list: to the value, where the list holds it, and to the
first option otherwise. In the list the arrows, Home, End and the page keys move as in
a select's. A letter typed there goes back to the field and narrows the list, and does
not jump to an option. Escape closes the list and gives the focus back to the field.

`matches` decides what filtering does to the list while the user types. Keep it
predictable: a fuzzy match that reorders results as each character arrives is very
hard to follow without sight.

`emptyLabel` is what the menu says when nothing matches. It is announced, so make it
say what to do next, not "No matches".

At high contrast the field's border is drawn thicker in the enhanced scheme's
colours, and a `Filled` or `Plain` field gains one it has at no other tier. The menu's
border becomes the near-ink `outline`, and both it and the tick beside the
chosen option are drawn thicker.

Under reduced motion the menu fades in beside the field and does not scale out of it,
and the chevron turns without its overshoot. The field's colour changes are the same
short fade at every setting.
