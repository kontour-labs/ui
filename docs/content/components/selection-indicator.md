# `SelectionIndicatorBox`

*Also on this page: `Modifier.selectionIndicatorItem`.*

The pill behind a selected destination. It slides from one nav item to the next.

<!--sample:SelectionIndicatorBasics-->
```kotlin
var selected by remember { mutableStateOf(0) }
val tabs = listOf("Departures", "Route map", "Alerts")

// The pill is the bar's, not the tab's: `key` is what it animates between,
// so it travels rather than appearing on one and vanishing from another.
TabBar(modifier = Modifier.fillMaxWidth()) {
    tabs.forEachIndexed { index, label ->
        Tab(selected = selected == index, onClick = { selected = index }, key = index) {
            +label
        }
    }
}
```

<!--sample:SelectionIndicatorBasics-->
```svelte
<script lang="ts">
	import { Tab, TabBar } from '@kontour-labs/ui';

	const tabs = ['Departures', 'Route map', 'Alerts'];
	let selected = $state('Departures');
</script>

<!-- The pill is the bar's and not the tab's: `key` is what it travels between. -->
<TabBar aria-label="Perth Underground">
	{#each tabs as label (label)}
		<Tab key={label} selected={selected === label} onclick={() => (selected = label)}>{label}</Tab>
	{/each}
</TabBar>
```

The container draws one indicator and moves it between its children. An indicator
drawn by each item could not animate between two of them, because the one leaving and
the one arriving are different elements and neither can see the other. So each item
marks itself, and the box moves the indicator between the bounds of the two.

<!--compose-->
An item marks itself with `Modifier.selectionIndicatorItem(key)`.
<!--/compose-->

<!--svelte-->
In Svelte an item of your own marks itself with attributes,
`{...selectionIndicatorItem(key, selected)}`. The server writes them, so in a
browser with CSS anchor positioning the indicator is in its place before the page's
JavaScript has loaded.
<!--/svelte-->

`NavBar`, `NavRail`, `ModalNavRail` and `TabBar` all use it, so selection looks the
same in each: see [how selection is shown](nav-scope.md#how-selection-is-shown).

---

## Accessibility

The pill is drawn by the bar, not by the tab, and has no semantics of its own. Each
tab reports selection through its `selected` state, so a screen reader hears
"selected" on the tab and nothing about the indicator.

With reduced motion the pill stops travelling and appears in place, and nothing about
what is announced changes.

At high contrast the box adds nothing of its own: it draws the `indicator` it is
given. `TabBar`, `NavBar` and `NavRail` (and so `ModalNavRail`) outline theirs in the
accent, because a selected tint sits close to the page at that tier. An indicator of
your own should do the same. `SegmentedControl`'s thumb takes no edge, for the reason
[accessibility](../accessibility.md#a-selection-indicator-and-what-identifies-it)
gives.

<!--compose-->
The bars' outline is `selectionEdge()`.
<!--/compose-->

<!--svelte-->
In Svelte the bars' outline is
`border: calc(var(--k-high-contrast) * var(--k-sizing-border-width)) solid
var(--k-colour-accent-solid)`.
<!--/svelte-->
