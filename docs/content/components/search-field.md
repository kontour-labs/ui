# `SearchField`

A search box with a debounced query callback and an animated clear button. Without the
debounce, a field that calls the network on every keystroke sends a request per letter
and shows the results out of order.

<!--sample:SearchFieldBasics-->
```kotlin
val query = rememberTextFieldState()

// `onQuery` is debounced and `onSearch` is not: the first is for filtering
// a list as the user types, the second for the action key. Wiring a network
// call to every keystroke is the bug this split exists to prevent.
SearchField(
    state = query,
    placeholder = "Search stops",
    onQuery = { openStop(it) },
    onSearch = { openStop(it) },
)
```

<!--sample:SearchFieldBasics-->
```svelte
<script lang="ts">
	import { SearchField } from '@kontour-labs/ui';

	let query = $state('');
</script>

<!--
	`onQuery` is debounced and `onSearch` is not: the first is for filtering
	a list as the user types, the second for the action key. Wiring a network
	call to every keystroke is the bug this split exists to prevent.
-->
<SearchField
	bind:value={query}
	placeholder="Search stops"
	onQuery={(text) => openStop(text)}
	onSearch={(text) => openStop(text)}
/>
```

**Use `SearchField`** when the answer is free text and the suggestions are a
convenience. Use `Combobox` when the value must be one of the options.

---

## Accessibility

**The field is named by its `placeholder`**, or by the theme's string `search`
("Search") without one. A search field shows no label, and a screen reader would
otherwise announce an unnamed edit box. So where there is more than one, make the
placeholder say what is searched, "Search stops and routes", and don't leave it at the
default. While it shows, the placeholder is read once, as the name, and not again as a
line of its own.

The clear button carries `clearLabel`. It needs one because it is an icon inside a
field and has no other name.

`onQuery` is debounced and `onSearch` is not. Filtering a list on every keystroke
announces the results again as fast as the user can type. The debounce lets the
announcement settle.

Where the field filters a list, have the list announce its own count when it settles.
The field cannot do it, because it does not know what is being filtered.

At high contrast the default `Filled` field gains an edge round its sunken fill,
its borders are drawn thicker, and the clear button gains the edge every ghost
button takes at this tier.

Under reduced motion the clear button still grows in from half its size, but over a
short tween without the overshoot, and it does not shrink on a press. The field's
colour changes are the same short fade at every setting.
